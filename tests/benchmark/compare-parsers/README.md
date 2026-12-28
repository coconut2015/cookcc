# Comparison with other parser generators

Measures the same SQL parser made with CookCC, CUP, Bison, BYACC/J, ANTLR 4 and
JavaCC, and one written by hand.  It is not part of the build or the test suite,
and CookCC does not depend on the other tools.  For the lexers alone, see
[compare](../compare/README.md).

```
export JAVA_HOME=<JDK 8 or later>
export JAVA11_HOME=<JDK 11 or later>
./build.sh ../../../dist/cookcc-1.0.0-SNAPSHOT.jar /tmp/compare-parsers
./run.sh /tmp/compare-parsers jdk8
```

`build.sh` needs Python 3, Maven (it downloads the versions in `pom.xml`), Bison
3.8 or later and BYACC/J 1.15 (the package `byacc-j` in Debian and Ubuntu).
`run.sh` measures with the JDK in `JAVA_HOME`, takes about 35 minutes, and
prints the results as Markdown tables.  Leave the computer alone while it runs.

## What is compared

The language is a part of SQL: queries with joins, subqueries and expressions,
`insert`, `update`, `delete` and `create table`.  `grammar.py` has the grammar for
the LALR(1) tools, with 140 rules, and `gen.py` writes it in the format of each
one.  ANTLR, JavaCC and the handwritten parser need another form of it.

CookCC is measured with this grammar as an XML file (`cookcc-ecs` and
`cookcc-compressed`) and as Java annotations (`cookcc-annotations-ecs` and
`cookcc-annotations-compressed`).

`run.sh` first checks that all of the parsers build the same trees for the whole
input, and that they reject the same invalid statements.  It stops if they do
not.

- `Syntax only`: the parser alone, without actions.  The tokens come from an
  array.
- `With the tree`: the same with actions that build a tree.  All of the tools
  call the same functions for it.
- `Text to tree`: also with a lexer.  CookCC, ANTLR and JavaCC have their own,
  and CUP, Bison and BYACC/J use JFlex.
- `Short statement`: from text to tree for one statement of about 100
  characters, with a new parser.
- `First statement in a new JVM`: also loads the classes and tables.  It leaves
  out the start of the JVM itself, which uses its default options here.
- Memory is what is allocated, not what is kept.  1 KB is 1024 bytes.

The input is 8 MB of SQL in 128 scripts, which `Inputs.java` writes in the same
way each time.  A new parser reads each script.

## What to keep in mind

- The SQL is generated, not collected from real programs.
- With an array, CUP, ANTLR and JavaCC still get a new object for each token,
  since their lexers create one too.
- The JVM does not compile a method with more than 8000 bytes of bytecode, and
  so runs it many times slower.  With this grammar, the method with the actions of
  CUP is larger than that when they build the tree.  The last line of the results
  has the times of CUP without this limit (`-XX:-DontCompileHugeMethods`).  The
  other tools stay below it here.
- With annotations, CookCC calls a method for each rule.  The rules that only pass
  a value share one, and for `Syntax only`, all rules share an empty method.  With
  the XML file, such rules need no code at all.
- CookCC divides the actions into several methods if there are too many for
  `yyParse ()`, as in this grammar.  Thus, larger grammars do not exceed the
  limit either: 80 more rules do not change the time to build the tree.
- ANTLR does not build its own parse tree here, since the actions build one.  As
  usual, it keeps all tokens of the input, and its lexer counts lines and columns.
- ANTLR and JavaCC choose between rules by looking ahead, and the LALR(1) tools
  with their tables.  The grammar was written so that neither has to look far.
- CUP was used with `-nopositions` and BYACC/J with `-Jnodebug` and
  `-Jsemantic=Object`, which make them faster.  JavaCC does not track lines and
  columns.  The other options are the defaults, such as the error recovery of
  CookCC.
