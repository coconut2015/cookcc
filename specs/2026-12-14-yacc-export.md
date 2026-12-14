# Yacc export (`-lang yacc`) that CookCC can read back

## Goal

`-lang yacc` writes a `.y` file that CookCC's own yacc reader turns back into the same parser, for
every test grammar that has a parser. Today three things break that:

1. EBNF in right-hand sides (`B?`, `x+`, `x*`, `( a b )`, `( a | b )`) is written as is, which no
   yacc reader accepts.
2. `<ignore list=... capture=...>` is dropped.
3. Untyped `<tokens>` groups are written as `%nonassoc`.

`<type format="((X){0})">` lists are also dropped, so the re-read parser would lose its casts; this
spec fixes that too.

## Rules

### R1. Expand EBNF into plain rules

- `YaccCodeGen.generateOutput` calls `Parser.getParser (doc, getOptions ())` before running the
  template. That expands the EBNF: each user `RhsDoc` that used EBNF gets `getTranslatedTerms ()`,
  and `ParserDoc` gets extra internal `GrammarDoc`s named `@1`, `@2`, ... with
  `getType ()` = `'g'` (group), `'?'`, `'*'`, `'+'` or `'|'`. User grammars have type `'n'`.
- Internal names are not valid yacc names. Rename each `@N` to `cc_ebnf_N`. If that name is already
  a grammar rule or token name, append `_` until it is unique. Use the same mapping everywhere the
  name appears (rule names, right-hand sides, `%type` lists).
- A user right-hand side prints `getTranslatedTerms ()` (renamed) when it is not null, otherwise
  `getTerms ()`. User actions are unchanged: their `$n` already count the translated symbols.
- An internal rule gets a generated action with the same run-time result as the Java template
  (`templates/java/class.ftl`, the `i.type == 'g' / '?' / '*' / '+' / '|'` cases). Here `SYM` is
  the grammar's `getSymbol ()` number, `RULE` its original name (for example `@1`, kept as is
  inside the string), `CASE` the rhs `getCaseValue ()`, and `n` the rhs `getTermCount ()`. Spell
  the classes out in full: `org.yuanheng.cookcc.ASTNode`, `org.yuanheng.cookcc.ASTListNode`.
  - `g` (group): `org.yuanheng.cookcc.ASTNode ast = new org.yuanheng.cookcc.ASTNode (SYM, "RULE", CASE); ast.add ($1); ... ast.add ($n); $$ = ast;`
  - `?`: the empty rhs (index 0): `$$ = null;`. The other rhs: if `n == 1`, `$$ = $1;`; otherwise
    the same as `g`.
  - `*`: the empty rhs (index 0): `$$ = new org.yuanheng.cookcc.ASTListNode (SYM, "RULE", CASE);`.
    The other rhs: `org.yuanheng.cookcc.ASTListNode ast = (org.yuanheng.cookcc.ASTListNode)$1; ast.add ($2); ... ast.add ($n); $$ = ast;`
  - `+`: rhs index 0: `org.yuanheng.cookcc.ASTListNode ast = new org.yuanheng.cookcc.ASTListNode (SYM, "RULE", CASE); ast.add ($1); ... ast.add ($n); $$ = ast;`.
    Rhs index 1: the same as the second `*` rhs.
  - `|`: if `n == 1`, `$$ = $1;`; otherwise the same as `g`.
- Build these strings in Java (a small view model passed to the template is fine); keep
  `yacc.ftl` simple.

### R2. Ignore lists: `%ignore` and `%capture`

- Export: if the parser has an ignore list, write `%ignore A B C` and, when it has a capture list,
  `%capture B` on their own lines in section 1, after the token and type lines and before
  `%start`. These are CookCC extensions; say so in `docs_src/Output-Yacc.rst` (bison rejects them).
- Import (`input/yacc/YaccParser.java`, the annotated grammar): add lexer patterns
  `^{OPTWS}%ignore` and `^{OPTWS}%capture` in the INITIAL state, each followed by a token list on
  the same line, like `%token`. Collect them and, when section 1 ends, add one `IgnoreDoc` to the
  parser: `setList` with the `%ignore` tokens, `setCapture` with the `%capture` tokens. `%capture`
  without `%ignore` is an error: `"%capture needs an %ignore list"`. A second `%ignore` or
  `%capture` line is an error too (`"multiple %ignore lines"` / `"multiple %capture lines"`).
- The architect regenerates `YaccLexer.java` with `ant -f cookcc-core/build.xml YaccLexer.java`;
  do not edit `YaccLexer.java` by hand.
- Document both directives in `docs_src/Input-Yacc.rst`.

### R3. Untyped token groups

- CookCC gives every `<tokens>` group its own precedence level, in order, and an untyped group is
  non-associative at its level. Level 0 (the first group) is the same as no precedence, which is
  what yacc's `%token` means; CookCC's yacc reader also puts `%token` at level 0.
- So: the first tokens group, when untyped, is written as `%token`. An untyped group after another
  group keeps `%nonassoc`, because it does have a precedence in CookCC. Typed groups keep
  `%left` / `%right` / `%nonassoc`.

### R4. Types

- For each `TypeDoc` of the parser whose format is exactly `((X){0})` (X any text without `)`),
  write `%type <X> sym1 sym2 ...` (symbols renamed as in R1). Any other format can't be expressed:
  write it as a comment, `/* type format "FORMAT": sym1 sym2 */`.

## Files to touch

- `cookcc-core/src/main/java/org/yuanheng/cookcc/codegen/yacc/YaccCodeGen.java`
- `cookcc-core/src/main/resources/templates/yacc/yacc.ftl`
- `cookcc-core/src/main/java/org/yuanheng/cookcc/input/yacc/YaccParser.java` (grammar
  annotations and actions only; `YaccLexer.java` is regenerated)
- `docs_src/Output-Yacc.rst`, `docs_src/Input-Yacc.rst`
- New unit tests and `tests/yacc/output/` (see Acceptance)

## Out of scope

- The lexer section (yacc has none), and any other output language.
- `templates/java/class.ftl`. (Note for later: its `'+'` case with `p.termCount == 1` on the second
  rhs adds to `_yyValue`, which is null there; template coverage shows no test reaches it.)

## Acceptance

- Unit tests (JUnit 5) in `cookcc-core/src/test/java/org/yuanheng/cookcc/codegen/yacc/YaccCodeGenTest.java`:
  export small grammars written as `.xcc` resources under
  `cookcc-core/src/test/resources/org/yuanheng/cookcc/grammars/yacc/` and check the text for each
  rule above: renamed EBNF rules with their actions for `g ? * + |`, `%token` for a first untyped
  group, `%nonassoc` for a later one, `%type <X>`, the comment for another format, `%ignore` and
  `%capture`. Plus a test that `YaccParser` reads `%ignore` / `%capture` into the parser's
  `IgnoreDoc`, and the three error cases.
- Integration test `tests/yacc/output/` (`test.sh`, `README.txt`, a `grammars.txt` list): for every
  test grammar with a parser (paths relative to `tests/`, the 27 files `grep -l "<parser" -r
  tests --include=*.xcc` finds), run `cookcc -lang yacc -o NAME.y GRAMMAR`, then `cookcc -analysis`
  on the original and on `NAME.y` in two scratch directories, and require the two
  `cookcc_parser_analysis.txt` files to be equal after mapping `cc_ebnf_N` back to `@N`. For four
  grammars (`java/parser/calc/calc.xcc`, `java/parser/ext/or4.xcc`,
  `java/parser/ext/optionallist2.xcc`, `java/parser/ignore/calc3.xcc`) also compare `NAME.y` with
  a checked-in `NAME.y.expected`. Call java like `tests/yacc/simple/test.sh` does
  (`"$java" $COOKCC_JVM_OPTS -jar "${COOKCC}" ...`) and clean up the scratch files.

## Doc updates

- `docs_src/Output-Yacc.rst`: what the export does with EBNF (expanded into `cc_ebnf_N` rules with
  generated actions), ignore lists (`%ignore` / `%capture`, CookCC only), types, and the lexer
  (not exported).
- `docs_src/Input-Yacc.rst`: the `%ignore` and `%capture` directives.
