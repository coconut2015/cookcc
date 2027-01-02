Upgrading from 0.4.3 to 1.0
===========================

This page lists the changes in 1.0 that can make an existing grammar or build
behave differently, and what to do about each of them. New features that change
nothing for an existing grammar are at the end.

Before you upgrade
------------------

1. Generate your lexers and parsers with 0.4.3 and 1.0, and compare what CookCC
   prints. Some of the changes show up as errors or as conflict warnings.
2. Search your patterns for ``\s``, ``\d``, ``\w``, ``\a``, ``\v``, ``[:^`` and for a ``-`` inside
   ``[]``. Most of these change their meaning without an error.
3. Look for groups of tokens without a type or with ``nonassoc``, and read
   `Grammars`_ below.
4. Look for parentheses without an operator in your rules, such as ``C (A B)``, and
   read `Grammars`_ below. The numbers of the symbols can change.
5. Generate the code again and run your tests. Code that 0.4.3 generated keeps
   working as it is until you do.

Patterns
--------

.. list-table::
   :header-rows: 1
   :widths: 18 26 26 30

   * - Pattern
     - 0.4.3
     - 1.0
     - What to do
   * - ``\s``
     - A space.
     - Any white space, ``\r`` and ``\n`` included.
     - Write a space, or ``[ \t]`` for white space within a line.
   * - ``\d``, ``\w``, ``\D``, ``\S``, ``\W``
     - The letter, or a space for ``\S``.
     - A character class, such as ``[0-9]`` for ``\d``.
     - Leave out the backslash if you want the letter.
   * - ``"\d"``
     - The letter.
     - An error. Character classes cannot be in quotes.
     - Move it out of the quotes.
   * - ``\p``, ``\h``, ``\N`` and other letters without a meaning
     - The letter.
     - An error.
     - Leave out the backslash. See :ref:`lexer-escape-differences`.
   * - ``\a``, ``\v``
     - The letters ``a`` and ``v``.
     - Bell and vertical tab.
     - Leave out the backslash if you want the letter.
   * - ``[+-]``
     - Only ``+``.
     - ``+`` or ``-``.
     - Nothing, if you meant a literal ``-``.
   * - ``[-+]``
     - Every character from ``\0`` to ``+``.
     - ``-`` or ``+``.
     - Nothing, if you meant a literal ``-``.
   * - ``[a-z-9]``, ``[[:alpha:]-9]``
     - Accepted, but matched the wrong characters.
     - An error.
     - Write ``\-``, or move the ``-`` to the start or the end.
   * - ``[:^alpha:]`` and other negated classes
     - Never matched ``\n``.
     - Match ``\n``, unless the class has it.
     - Write ``[^[:alpha:]\n]`` to stay within a line.
   * - ``[:print:]``
     - Without the space.
     - With the space.
     - Use ``[:graph:]`` to leave out the space.
   * - ``[:cntrl:]``, ``[:ascii:]``
     - Only a few of their characters.
     - All of their characters.
     - Check that the rule does not match too much now.
   * - ``nocase`` with letters that are not ASCII
     - A character class such as ``[é]`` did not match ``É``.
     - Matches both cases.
     - Nothing.
   * - ``nocase`` with ``[^a]`` and other negated classes
     - Also matched the letters of the class, so ``[^a]`` matched ``a`` and ``A``.
     - Matches neither case.
     - Nothing, unless a rule relied on it.

In a Unicode lexer, a character above U+FFFF, such as an emoji, is now one
character. ``.`` and ``[^a]`` match all of it, where they matched one half of it
before. They no longer match a half that is on its own; see
:ref:`lexer-unicode`.

Line mode
---------

In :ref:`line mode <lexer-line-mode>`, a token that ends in ``\n`` now counts as a
line even if its action returns a token. ``^`` also matches after it. Before,
the line number did not increase and ``^`` did not match.

If your actions made up for this, for example by adding to the line number, take
that code out. A call of ``setBOL (true)`` before the ``return`` does no harm.

The :ref:`warning about patterns that span lines <lexer-warnings-multiline>`
now lists exactly the patterns that can match more text after a ``\n``.
Before, it also listed some that only end with a ``\n``, such as ``.|\n``, and
missed some that span lines, depending on the other patterns. A grammar may
get the warning for a pattern that it did not warn about before, or lose it
for one that it did: the new list is the one to go by.

Actions
-------

- ``yyLength ()`` and ``_yyLength`` change with ``yyLess (n)``. Before, they kept
  the length of the whole match, while ``yyText ()`` was already shorter. Read the
  length before the call if you need the old one.
- The local variables of the generated ``yyLex ()`` and ``yyParse ()`` have new names
  that start with ``yy``, so that they cannot clash with yours. They were never
  documented, but an action that used one no longer compiles, or uses a field of
  yours with that name. Use ``yyLength ()`` for ``matchedLength``. With captured
  tokens, the private method ``getInteger`` is now ``yyGetInteger``; use
  ``Integer.valueOf`` in its place. Fields such as ``_yyValue`` and ``_yyLength`` keep
  their names.

  If your actions have variables of their own that start with ``yy``, rename them.
  See :ref:`java-names`.
- For a rule with one symbol whose action is just ``$$ = $1;``, where ``$1`` has no
  type, the parser keeps the value on the stack instead of copying it with
  ``yyGetValue (1)``. The value of the rule is the same. If a subclass overrides
  ``yyGetValue`` to change values, write the change into the action. The same is true for the rules that
  CookCC adds for ``?`` and ``|`` with one symbol; change the value in the action that
  uses it. See :ref:`java-passed-values`.
- A parser without a lexer has the method ``reset ()`` too, so that it can parse another input.
  Before, only a class with a lexer had it. If the code of such a grammar has a ``reset ()`` of
  its own, ``javac`` reports that it is already defined. Use the generated one, or rename yours.
  The same name in a subclass overrides it, so it has to be ``protected`` or ``public`` and call
  ``super.reset ()``. If the class inherits a ``reset ()`` from the parent class of ``-extend``,
  the generated one replaces it without calling it, or does not compile, such as if the inherited
  one is ``public``. Rename the one in the parent class, and call both.
- A carriage return, such as ``&#13;`` in an ``.xcc`` file, ends a ``//`` comment in an
  action, as in Java. Before, ``$1`` in the code after it was not replaced.
- The parser actions of a large grammar are in methods of their own, not in
  ``yyParse ()``, unless they use a local variable or class of ``parserprolog``. An
  action there that used another local variable of ``yyParse ()`` or ``continue`` no
  longer compiles. ``return`` still ends the parse. If such an action moves too, since
  ``yyParse ()`` is still too large, cast a ``char``, ``short`` or ``byte`` value to
  ``int``. See :ref:`java-large-parsers`.
- The lexer actions of a large grammar are in methods of their own too, not in
  ``yyLex ()``, unless they use a local variable or class of ``lexerprolog``. An action
  there that used another local variable or a label of ``yyLex ()`` no longer compiles.
  ``return``, ``break`` and ``continue`` work as before. See :ref:`java-large-lexers`.
- **The parser keeps its stack in arrays**, which makes it faster. The private fields
  ``_yyStateStack`` and ``_yyLookaheadStack`` are gone, so an action that uses one no
  longer compiles. They were never documented. Use ``yyGetStateString ()`` for
  ``getStateString (_yyStateStack)``, ``yyGetValue (n)`` for a value of the rule, and
  ``yyPeekLookahead ()`` and ``yyPopLookahead ()`` for the next token. A parser with
  ``recovery="false"`` does not have the last two.
- ``^`` still matches after ``yyLess (0)`` at the beginning of a line. Before, this
  depended on what was in the buffer.
- ``^`` also matches at the beginning of a line if reading the input threw an
  exception there, such as a timeout, and ``yyLex ()`` was called again. Before, it
  did not match.
- Captured tokens are kept if reading the input threw an exception after them and
  ``yyParse ()`` was called again. Before, they were lost, and
  ``getCapturedTerminals (n)`` did not return them.
- An empty match, such as ``<<EOF>>`` or ``a*/b`` before a ``b``, does not change
  whether ``^`` matches at the next token. Before, ``^`` did not match after most of
  them. If your ``<<EOF>>`` action calls ``yyPopInput ()``, ``^`` now matches after an
  included file that ends in ``\n``; call ``setBOL (false)`` after ``yyPopInput ()`` if
  you do not want that.
- ``setBOL (false)`` also works in the action of a token that ends in ``\n``. Before,
  it did nothing there.
- ``echo ()`` prints nothing if the token is empty, such as in an ``<<EOF>>``
  action. Before, it printed ``null``.
- In a lexer that reads bytes, ``echo ()`` and the default rule, which prints what no
  pattern matches, write the bytes as they were read. Before, they decoded them
  with the platform's encoding first, so that a UTF-8 character that was matched
  byte by byte came out as several ``?`` or replacement characters.
- With ``yywrap``, the lexer goes back through :ref:`pushed inputs
  <java-input-stack>` one at a time. Before, it could leave several at once and call
  ``yyWrap ()`` before it matched the rest of an input, so that
  ``yyInputStackSize ()`` and ``getInput ()`` were wrong.
- ``setBOL ()`` called in ``yyWrap ()``, such as after ``yyPopInput ()``, decides
  whether ``^`` matches at the first token after the switch. Before, it could do
  nothing, so that the last token of the included file decided, or be used for text
  that was still left in that file. If your ``yyWrap ()``
  calls ``setBOL ()``, check that it gives the value you want there.
- ``begin ()`` called in ``yyWrap ()`` is for the first token of the new input, or for
  ``<<EOF>>`` if there is none. Before, if the lexer found the end of the old input
  only at the start of that token, such as with an empty file, the token was still
  matched in the old state. If your ``yyWrap ()`` calls ``begin ()``, check that the new
  state has the patterns for that token. See :ref:`java-yywrap`.
- If ``yyWrap ()`` calls ``yyPushInput ()`` or ``yyResetBuffer ()`` while a token is being
  matched, the lexer starts again with the new text. Before, it went on in the middle of
  the pattern, so that a token could have a text that its pattern does not match. If
  your ``yyWrap ()`` calls one of these, it is better to switch in an action; see
  :doc:`../lexer/switching-inputs`.
- If ``yyWrap ()`` brings back text with ``yyPopInput ()`` and returns ``true``, the text is
  matched before ``<<EOF>>``, and ``yyWrap ()`` is called again after it. Before, the lexer
  could match ``<<EOF>>`` first.

Grammars
--------

Conflicts are now resolved as in yacc and bison. A grammar whose conflicts CookCC
0.4.3 reported can be parsed differently. 1.0 describes each conflict that it has
to guess at, with an example.

- **A shift/reduce conflict without precedence is now a shift.** Before, the
  parser reduced. With ``e : e '+' e`` and no precedence for ``'+'``, ``n+n+n`` was
  ``(n+n)+n`` and is now ``n+(n+n)``. An ``else`` without precedence now belongs to the
  nearest ``if``; before, such an ``else`` could be a syntax error. To choose the
  result yourself, :ref:`declare the precedence <parser-precedence>`.
- **Precedence comes from the next token and the rule.** With ``'['`` declared
  after ``'+'``, the input ``a+b[1]`` was read as ``(a+b)[1]`` if ``']'`` had no precedence,
  and is now ``a+(b[1])``.
- **If only the token or only the rule has a precedence, the conflict is not
  resolved.** It is reported, and the parser shifts. Before, the side with a
  precedence won. Declare the missing one.
- **Precedence is compared with every rule.** If the parser could shift a token or
  reduce one of several rules, only the first of the rules was compared with the
  token. Now each one is, as in yacc: a later rule with a higher precedence than the
  token is used, and rules that lose against the token are not reported as a
  reduce/reduce conflict.
- **A reduce/reduce conflict uses the rule that comes first in the file**, as in yacc.
  Before, all rules for one symbol counted as if they were next to its first one.
  With ``s : x``, then ``x : A``, then ``s : A``, the input ``A`` was read with the last rule,
  and is now read with ``x : A``. This matters only for a symbol whose rules are not
  next to each other, such as ``@Rule`` methods in different places. If you need the
  old result, put the rules for the symbol together.
- **Operators that are not associative cannot be chained.** ``a=b=c`` is now a
  syntax error if ``'='`` is ``nonassoc``; before, it was ``(a=b)=c``. This also applies to
  every ``<tokens>`` or ``@TokenGroup`` without a type after the first one, since
  ``nonassoc`` is the default. Declare ``left`` or ``right`` to allow chains.
- **The first group of tokens has a precedence if it is** ``left`` **or** ``right``. Before,
  it had none, so ``right`` on the first group had no effect.
- **A** ``nonassoc`` **group that comes first has no precedence** in ``.xcc`` files and
  annotations. Since a missing precedence no longer counts as the lowest one, its
  conflicts are now reported, and the parser shifts. Put a group with the other
  tokens before it. ``%nonassoc`` in a ``.y`` file has a precedence in any place.
- **Parentheses without an operator are flattened**, since they have no effect.
  In ``C (A B)``, ``$2`` was an ``ASTNode`` with the values of ``A`` and ``B``.
  Now the rule is the same as ``C A B``, with ``$1`` to ``$3``, as ``(A B) C``
  already was. In ``A (B) C``, the numbers stay the same, but ``$2`` is the
  value of ``B``, without an ``ASTNode`` around it. This also applies to the
  ``args`` and the parameters of a ``@Rule`` method, and to parentheses inside
  other groups: ``(C (A B))*`` gives a list with three values each time, not
  two. Change the numbers, or give ``A B`` a rule of its own whose action
  returns one value. Groups with ``?``, ``*``, ``+`` or ``|`` work as before.
- ``$1`` **and** ``$$`` **in string literals, text blocks, character literals and
  comments are not replaced**, as in bison. ``System.out.println ("cost $1")`` printed
  ``cost yyGetValue (1)``. Write ``"cost " + $1`` for the value.
- **A** ``<type>`` **applies to all of its symbols.** Those after a character, such as
  ``list`` in ``<type format="((Integer){0})">'c' list</type>``, were left out, so their
  values had no cast in the actions.
- **A list of tokens to capture keeps all of them.** With several tokens in
  ``capture``, 0.4.3 captured only one kind and dropped the others, so
  ``getCapturedTerminals`` can now return more tokens.

Some grammars that were right gave a parser that rejected valid input, such as
those with rules after one that uses ``*``, ``+`` or ``?``, or with symbols that can be
empty only through other symbols. They work now. Since CookCC sees more of the
grammar, it can report conflicts that it missed before.

In a yacc file, the arguments of an unknown directive at the beginning of a line are
ignored together with the directive. Before, they were added to the ``%token`` or other directive above it, and
arguments that are not tokens, such as in ``%expect 3``, were errors. If your grammar uses the tokens after such a
directive, move them to the directive above it, such as from ``%bogus B`` to
``%left A B``, to keep their precedence.

Syntax errors at run time
-------------------------

- **The parser prints a message.** The default ``yyParseError`` now writes a message
  such as ``syntax error: unexpected '=', expecting end of input`` to ``System.err``;
  before, it printed nothing. Override ``yyParseError`` to change or silence it. If
  you already do, nothing changes. See :ref:`parser-error-messages`.
- **Unknown token values are syntax errors.** A value that the grammar does not
  know was an ``ArrayIndexOutOfBoundsException`` if it was too large or negative.
- **So are the values 1 to 4**, which the parser uses itself. If the lexer returns
  each character, as with ``return yyText ().charAt (0)``, a control character such as
  ``\x01`` in the input was the ``error`` token, which could match a rule with ``error``
  without a message, and ``\x03`` or ``\x04`` was skipped if the grammar has ignored
  tokens. If your lexer returns 1 to start the error recovery, ``yyParseError`` is now
  called first, and the parser recovers as before.
- **Error recovery always ends.** With a rule such as ``stmt : error``, a token
  that still cannot continue the input after the recovery made the parser repeat
  the same steps forever. Now the parser skips the token. The same happened at the
  end of the input if the action or ``yyParseError`` called ``yyPopLookahead ()``. That
  call no longer removes the end of the input, so ``yyParse ()`` returns ``1`` if the
  input is not complete. To go on with another input there, use ``yyWrap ()``. See
  :doc:`../parser/error-recovery`.
- **The error token is not an error itself.** If the parser could reduce a rule before
  the ``error`` token, but then not shift it, it also called ``yyParseError (1)``, where
  1 is the ``error`` token. Now ``yyParseError`` is called only for tokens of the input.
- **Parsers made with** ``-defaultreduce`` **no longer accept input that is not
  complete**, such as ``n+`` in a calculator. They also no longer accept wrong text
  after the input if the action of the start rule has a ``return``.

Errors in grammars
------------------

These mistakes were ignored or only gave a warning, and now stop CookCC.

In ``.xcc`` files
~~~~~~~~~~~~~~~~~

- An unknown tag or attribute.
- A tag in the wrong place, such as a ``<rule>`` that is not in the
  ``<lexer>``. Move it, or delete it: CookCC did not use it before.
- More than one ``<lexer>``, ``<parser>`` or ``<ignore>``, two shortcuts with the same
  name, and more than one ``<action>`` for a ``<rule>`` or ``<rhs>``. Only one of them was
  used. Put the parts together.
- An ``<action>`` before the first ``<rhs>``, a ``<shortcut>`` or ``<state>`` without a name,
  a ``<grammar>`` without a ``rule``, a ``<tokens>`` or ``<type>`` that is empty, a
  ``<type>`` without a ``format``, and an ``<ignore>`` without a list.
- An XML entity whose text is in another file. Before, CookCC read its own DTD instead of
  the file, which gave another error.

XML comments inside a tag, and entities, also change the grammar now, without an error:

- **A comment inside a tag is left out**, such as in ``<pattern>a<!-- x -->b</pattern>`` or in
  an ``<action>``. Before, the text of the comment was part of the pattern or the code.
  Code that you commented out this way ran. If it has to run, remove the ``<!--`` and ``-->``.
- **An entity is replaced by its text**. Before, it was left out without a message.

In yacc files
~~~~~~~~~~~~~

- A character that is not allowed in the declarations or rules. Before, it was ignored with a
  warning. Form feeds and vertical tabs are allowed now, without a warning.
- A file that is not UTF-8. Save it as UTF-8.
- An unknown directive in a rule, such as ``%precPLUS``, which was read as ``%prec PLUS``.
  Add the space.
- ``%start`` given more than once. The last one was used, without a
  message. Keep only the ``%start`` you want.

In Java annotations
~~~~~~~~~~~~~~~~~~~

- A ``@Lex`` token that is not in the token enum, a position in
  ``args`` that the rule does not have, and a ``tokenClass`` that does not exist.
- A parser whose ``tokenClass`` is an enum that is already compiled, or that has no
  ``@CookCCToken``. CookCC does not know its tokens and their precedence, so the parser
  only worked if its rules did not use them. Add ``@CookCCToken`` to the enum and
  compile it together with the grammar, or remove a ``tokenClass`` that is not used.
- A ``@CookCCOption`` class that does not extend another class. CookCC wrote a file
  ``java/lang/Object.java``.
- A constant in the token enum that cannot be a token name, such as ``PLUS$``.
- A method with ``@Lex`` that has parameters, if the output is Java. The lexer calls it
  without arguments, so the generated class did not compile, or it called another method
  with the same name. A method with only a ``String...`` parameter could work before. Remove
  the parameters, or move the ``@Lex`` to the method without them.

In patterns
~~~~~~~~~~~

- A repeat count with its minimum above its maximum, such as ``a{3,2}``.
- A range in the wrong order, such as ``[z-a]``, which only matched ``z``.

In tokens and rules
~~~~~~~~~~~~~~~~~~~

- A character that is declared as a token twice, such as ``'a' '\x61'``.
- ``'\0'`` in a rule, which is the end of the input, and the characters ``'\1'`` to ``'\4'``,
  which the parser uses itself. ``'\2'`` matched every unknown token, for example.
  Return the value of a named token instead.
- An octal escape with an ``8`` or ``9`` in a rule, such as ``'\8'`` or ``'\18'``.
- A token in ``<ignore>``, ``@Ignore`` or ``%ignore`` that a rule also uses, such as
  ``SPACE`` in ``A SPACE B``. The parser then skipped that token nowhere, not even
  outside the rule, so the entry had no effect. Take the token out of the list, or
  out of the rule.
- A name in ``<type>`` or ``%type`` that is not a token or a rule, such as a
  misspelled rule name. It was skipped, so the rule's values had no cast and
  ``javac`` failed on the generated code, or the value stayed an ``Object``.
  Correct the name, or remove it if the rule no longer exists.
- One symbol with two different types, from two ``<type>`` elements or from
  ``%token <T>``, ``%left <T>`` and the like together with ``%type``. The last
  type was used, without a message. Keep only the right one. The same type
  given twice is still allowed.
- A start symbol that can never be finished, such as ``list : list A`` without
  ``| A``. The parser rejected every input. Add the missing base case. Other
  rules that can never be finished give a
  :ref:`warning <parser-unfinished-rules>`.

An error in a list of tokens, such as an unknown escape, is reported as well;
before, the tokens of the list were lost without a message.

Size limits
~~~~~~~~~~~

- A lexer with more than 65536 states. Its tables were wrong. Use simpler patterns;
  the error names the pattern. See :ref:`lexer-state-limit`.
- A parser with more than 32768 states, or a grammar with more than 32766 rules. With
  too many states, the tables were wrong; with too many rules, CookCC stopped with an
  internal error.
- A ``compressed`` parser table with more than 32767 entries. Before, the numbers in
  such a table overflowed. The tables are also stored in another way now, which makes
  most of them smaller, but one that was just below the limit can be above it. Use the
  ``ecs`` table instead; see :doc:`table-formats`.
- Patterns that need more than a million NFA states together, such as
  ``a{1000}{1000}{1000}``. CookCC ran until it was out of memory. The lexer would
  have had too many states anyway.
- The ``full`` lexer table for a Unicode lexer in Java code, from ``-unicode`` with
  ``-lexertable full``, from ``<lexer table="full">`` in a Unicode grammar, or from
  ``@CookCCOption (unicode = true, lexerTable = "full")``. 0.4.3 wrote megabytes of
  code that ``javac`` rejected even for small grammars (``constant string too long``).
  Use ``ecs``, which is about as fast in Java, or ``compressed``.
  See :doc:`table-formats`.

Annotation grammars
-------------------

- **A blank** ``state`` **of a** ``@Lex``, such as ``state = ""``, now means ``INITIAL``, as in
  an ``.xcc`` file. Before, the pattern was ignored without a message.
- **Errors make** ``javac`` **fail.** Before, CookCC printed the error, but ``javac``
  succeeded and left the old generated class in place. A build that seemed to
  work can now fail because of an error that was always there.
- **Two classes with** ``@CookCCOption`` **cannot extend the same class.** Before, the
  second generated class replaced the first one without a message, and the first
  grammar failed with a ``ClassCastException``. Give each grammar a parent class of
  its own.
- **Conflicts are** ``javac`` **warnings**, so a grammar with conflicts fails with
  ``-Werror``. Resolve the conflicts, or turn off the warnings with ``-Aquiet``.
- **Annotations in a wrong place are an error**, such as a ``@Lex`` in a class without
  ``@CookCCOption``, or a ``@Shortcut`` on a field. Before, they were ignored without a
  message. Move them to a method of the grammar class, or delete them. To turn a grammar off,
  delete all its annotations, not only ``@CookCCOption``.
- **A grammar cannot extend a class that has annotations of CookCC**, such as ``@Lex``,
  ``@CookCCToken`` or ``@CookCCOption``, also in a nested class. This is an error now. Before,
  CookCC replaced the file of that class with the generated class without a message, and the
  code in it was lost. Move the methods to the grammar class, and let it extend a class that
  has no code of yours.
- **The generated class cannot be nested in another class.** Before, CookCC wrote
  it to the wrong package, and it did not compile. Move it to a file of its own.
- **A** ``@Rule`` **method whose** ``int`` **result has an annotation stops the parser**, as
  any other ``int`` method does. This is about annotations for types, such as a
  ``@Nullable`` with the target ``TYPE_USE``. Before, the parser went on and
  used the result as the value of the rule. If that is what you need, return ``Integer``.
- **An array of a type variable with several bounds is an error** as a parameter of a
  ``@Rule`` method, unless the first bound has the other ones too, or the method is not
  ``static`` and the grammar class, or a class that it is an inner class of, has type
  parameters. Before, the generated
  class did not compile, or it called another method with the same name, or ``T...`` got
  the array as its only element. Use an array of one of the bounds, such as ``Number[]``.
- **The** ``@TreeRule`` **annotation is gone**. It never did anything. Delete it from your
  code. The ``<treerule>`` tag of ``.xcc`` files, which was ignored, is an error like any
  other unknown tag.

Encodings
---------

0.4.3 used the default encoding of the computer. The result no longer depends on
it, which can matter for characters that are not ASCII:

- An ``.xcc`` file is read in the encoding that its XML declaration gives, or UTF-8
  if it gives none. Before, the declaration was ignored.
- A ``.y`` file is read as UTF-8.
- A generated Unicode lexer reads ``System.in`` and the files given to ``open ()`` as
  UTF-8. For another encoding, pass a ``Reader`` to ``setInput``.

Command line and builds
-----------------------

- Line numbers above 999 in error messages have no separator: ``Error on line 1503``. Before,
  it was ``1,503`` or ``1.503``, depending on the language of the system. A build or tool that
  reads the line number no longer needs to remove the separator.
- The output does not depend on the language of the system. Before, numbers had other digits
  with some languages, such as Arabic, Persian and Hindi, depending on the country and the
  Java version, and the generated code did not compile.
- Arguments after the input file are an error. Before, they were ignored, so in
  ``cookcc Calc.xcc -public`` the option had no effect. Put the options first.
- A ``-class`` name that Java does not allow, such as ``1x`` or ``a..b``, is an error.
  Before, CookCC wrote a file that did not compile.
- ``-lang`` after an option of another output language is an error. Before, ``-public
  -lang plain`` still wrote Java. Put ``-lang`` first.
- ``-lang plain``, ``-lang xcc`` and ``-lang yacc`` write UTF-8 to the console too, and not
  only to a file. Before, they used the encoding of the system.
- Generated output that cannot be written to the console, for example because the disk is full or
  the program that reads it has ended, is an error with the exit code 1. Before, CookCC
  ended with the exit code 0, and the output was incomplete.
- ``-lang yacc`` keeps the order of the rules if the grammar has a reduce/reduce
  conflict. Before, the rules for ``?``, ``*``, ``+`` and ``|`` were always at the end, so the
  exported grammar could use another rule in the conflict than CookCC.
- ``-lang xcc`` writes the settings that it left out before, such as ``precedence`` and
  ``<ignore>``.
- ``-lang xcc`` writes a form feed or a vertical tab in code as a space, and gives an error for
  other control characters in code. Before, it wrote a file that CookCC could not read. In
  a pattern, control characters become escapes. A token in quotes with a control character,
  such as a form feed or a carriage return, is an error; write it as an escape, such as
  ``'\x0c'``.
- ``-lang xcc`` keeps a carriage return in a pattern that has the character itself, such as
  ``"&#13;"``. Before, the exported pattern matched a new line instead. Export the
  grammar again from the original.
- **Java 8 or later is required** to run CookCC. 0.4.3 also runs on older
  versions.
- ``-lang xml`` is now ``-lang xcc``. The old name is an error.
- ``-quiet`` hides only warnings. Before, it hid errors too.
- **A state without an** ``<<EOF>>`` **rule has a warning of its own**, ``The following
  states have no <<EOF>> rule``, with the type ``no-eof-rule`` in :doc:`XTX
  <../output/xtx>`. Before, such a state was listed in ``The following states do not
  have patterns that cover all character sets``, even when its patterns matched every
  character. That warning now lists only states that miss characters. If a build or
  a tool looks for the old text, look for both. See :ref:`lexer-warnings-eof`.
- The :ref:`backup warning <lexer-backup>` of a rule in several states lists only the
  states that back up. Before, it listed all of them if one did. If a build or a tool
  compares the warnings, update what it expects.
- **Ant:** ``destdir`` is now used for ``.xcc`` and ``.y`` files as well, and relative paths
  in ``src`` start at the base directory of the project. See :doc:`../build/ant`.
- **For binary input, use** ``-eob off`` **with a** ``compressed`` **lexer table.** Such a lexer
  uses an end-of-buffer marker now. It makes the lexer faster for text, but slower for input
  with many ``\0``, and can be much slower for tokens of about 1 MB from an input that returns
  small pieces, such as a gzip stream. See :ref:`java-eob`.
- ``-lang plain`` **writes different compressed lexer tables**, with an end-of-buffer
  state that ``-eob off`` leaves out. The ``ecs`` and ``full`` tables are the same. See :doc:`../output/plain`.
- ``-lang plain`` **writes different compressed parser tables.** The states after a
  reduction are stored by symbol instead of by state, and ``goto default`` has the
  most frequent state of each non-terminal. A tool that reads these arrays needs
  the new lookup, which is described for :doc:`XTX <../output/xtx>`.
- The comments at the start of a :doc:`Java annotation grammar's
  <../grammars/java-annotations>` superclass are copied to the generated class from
  files with Windows line ends too. Before, a file that started with an empty line lost
  them, and so did every comment after a block comment. The lines of the comment now
  end like the others in the generated file.
- Those comments are also copied if a line before them has only spaces, or if they are
  indented. Before, the first such line ended the search, so the comments from there on
  were lost. Generate the class again to get them.
- The size of a ``compressed`` lexer table in the comment of the generated class and in
  ``-lang plain`` now includes the ``base`` array.
- **Maven:** the plugin has its own version. See :doc:`../build/maven`.
- **Coverage tools skip the generated code**, because it has a ``@Generated``
  annotation now. ``-nogenerated`` leaves it out; see :ref:`java-code-coverage`.

New in 1.0
----------

None of these change an existing grammar:

- Patterns: :ref:`named groups <lexer-named-groups>`, :ref:`trailing context
  <lexer-trailing-context>` where neither part has a fixed length, and
  ``(?i:r)``, ``(?s:r)``, ``(?:r)``, ``(?#...)`` and ``\u{1f600}`` (:doc:`../lexer/patterns`)
- :ref:`Positions <lexer-positions>` of tokens and symbols, with line and column
- :ref:`Readable token names <parser-token-names>` in syntax error messages
- Several ``@Lex`` or ``@Rule`` annotations on one method
  (:doc:`../grammars/java-annotations`)
- Examples and hints for :ref:`conflicts <parser-conflicts>`
- A warning for :ref:`rules that can never be finished <parser-unfinished-rules>`
- A faster lexer, with an :ref:`end-of-buffer marker <java-eob>` for compressed
  tables
- Smaller classes for Unicode lexers (:doc:`table-formats`)
- :doc:`../output/xtx`, the tables as XML for code generators of other languages
- Lexers that match :ref:`characters in UTF-8 bytes <lexer-utf8>`, for the same code
  generators
