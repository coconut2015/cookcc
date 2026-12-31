Parser Overview
===============

CookCC generates `LALR(1) <https://en.wikipedia.org/wiki/LALR_parser>`__
parsers, the same class of parsers as yacc and bison. A grammar written for
those tools usually needs few changes (see :doc:`../grammars/yacc`).

Grammar rules
-------------

A grammar is a list of productions. Each production has a non-terminal on
the left-hand side and a sequence of terminals (tokens) and non-terminals on
the right-hand side. For example, in XML:

.. code-block:: xml

   <grammar rule="stmt">
       <rhs>VARIABLE '=' expr ';'</rhs>
       <action>$$ = new AssignNode ($1, $3);</action>
   </grammar>

and the same rule with Java annotations:

.. code-block:: java

   @Rule (lhs = "stmt", rhs = "VARIABLE '=' expr ';'", args = "1 3")
   protected Node parseAssign (String var, Node expr)
   {
       return new AssignNode (var, expr);
   }

- Tokens are declared names (``VARIABLE``) or single characters in quotes
  (``'='``). The lexer returns a single-character token as the character's
  code.
- Any name that is not a declared token is a non-terminal.
- An empty right-hand side is an empty production.
- The start symbol is the left-hand side of the first rule, unless it is set
  with ``start``.
- The special token ``$`` is the end of the input, and ``error`` is used for
  :doc:`error recovery <error-recovery>`.

Right-hand sides can also use the :doc:`extended grammar operators
<extended-grammar>` ``?``, ``*``, ``+``, ``|`` and parentheses.

A grammar can have at most 32766 productions, including those that the operators
add, and its parser at most 32768 states, since the tables store these numbers in
16 bits. Real grammars are far smaller.

Values
------

Every symbol can carry a value (a Java object). A token's value is set by the
lexer action that returns the token. A non-terminal's value is set by the
action of the production that produced it: with ``$$`` in XML and yacc input,
or with the method's return value for Java annotations. The values of the
right-hand side symbols are ``$1``, ``$2``, ... or the method parameters
listed in ``args``. In string literals, text blocks, character literals and
comments, ``$$`` and ``$1`` are plain text, so write ``"value " + $1``, not
``"value $1"``.

.. _parser-positions:

Positions
---------

.. versionadded:: 1.0

With the :ref:`position option <lexer-positions>` of the lexer, the parser
keeps the position of every symbol. An action can read where the symbols of its
rule start and end, where ``1`` is the first symbol of the right-hand side and
``0`` is the whole rule:

.. list-table::
   :header-rows: 1
   :widths: 50 50

   * - Method
     - Description
   * - ``yyGetLine (n)``, ``yyGetColumn (n)``, ``yyGetOffset (n)``
     - The position of the first character.
   * - ``yyGetEndLine (n)``, ``yyGetEndColumn (n)``, ``yyGetEndOffset (n)``
     - The position right after the last character.
   * - ``yyGetInputName (n)``
     - The name of the input that the symbol starts in, or ``null``.

For example, an error message with the position of the operator:

.. code-block:: xml

   <rhs>expr '/' expr</rhs>
   <action>
       int divisor = (Integer)$3;
       if (divisor == 0)
       {
           throw new ArithmeticException ("line " + yyGetLine (2) + ", column " +
                                          yyGetColumn (2) + ": division by zero");
       }
       $$ = (Integer)$1 / divisor;
   </action>

- A symbol that matched nothing is an empty spot right after the symbol before
  it. A rule starts at its first symbol that is not empty.
- The :ref:`error token <parser-error-token>` covers the text that the parser
  gave up on: the symbols it removed and the tokens it skipped. If they have no
  text, it is an empty spot at the start of the unexpected token.
- If a symbol starts in one input and ends in another, its end is a position in
  the second one.
- Use these methods instead of ``yyLine ()`` and the others of the lexer, which
  are for the last token read. That is often the one after the rule.

The default :ref:`error message <parser-error-messages>` starts with the
position, and the :doc:`nodes <ast-nodes>` of the extended grammar keep theirs.

.. _parser-precedence:

Precedence and associativity
----------------------------

Grammars for expressions are usually ambiguous (``1 - 2 - 3`` could be read
two ways), and the parser generator then reports shift/reduce conflicts.
As in yacc, these conflicts are resolved with token precedence and
associativity:

- Tokens are declared in groups (``<tokens>`` in XML, ``@TokenGroup`` in
  Java, ``%left``, ``%right`` and ``%nonassoc`` in yacc). Each later group
  has a higher precedence. The first group has no precedence unless it is
  ``left`` or ``right``: like yacc's ``%token``, it holds plain tokens.
- A production has the precedence of its last token, or that of the token
  named in ``precedence`` (``%prec`` in yacc).
- The conflict is between reducing a production and shifting the next
  (lookahead) token. When the token has a higher precedence than the
  production, the parser shifts; when it is lower, the parser reduces. When
  the two are equal, ``left`` associativity reduces, ``right`` shifts, and
  ``nonassoc`` makes it a syntax error.
- If the parser could reduce one of several productions, the token is compared with
  each of them, the first one in the grammar first. Productions that lose are out.
  If more than one is left, it is a reduce/reduce conflict.
- When the token or the production has no precedence, the conflict is not
  resolved. As in yacc, the parser shifts, and CookCC warns about it; see
  :ref:`parser-conflicts`.

The classic dangling ``else`` is handled this way, by giving the ``if``
production without ``else`` a lower precedence than the ``ELSE`` token. The first
group holds the plain tokens, since a ``nonassoc`` group in its place would have
no precedence:

.. code-block:: xml

   <tokens>IF NUMBER</tokens>
   <tokens type="nonassoc">IFX</tokens>
   <tokens type="nonassoc">ELSE</tokens>
   ...
   <rhs precedence="IFX">IF '(' expr ')' stmt</rhs>
   <rhs>IF '(' expr ')' stmt ELSE stmt</rhs>

.. _parser-conflicts:

Conflict warnings
-----------------

CookCC warns about the conflicts that precedence does not resolve. The first
line has the number of conflicts, and the lines after it describe them. For
the dangling ``else`` without precedence:

.. code-block:: text

   warning: shift/reduce conflicts: 1, reduce/reduce conflicts: 0
   warning: shift/reduce conflict on ELSE, resolved as a shift
   warning:     shift:  stmt : IF X THEN stmt . ELSE stmt  (line 56)
   warning:     reduce: stmt : IF X THEN stmt .  (line 54)
   warning:     example with two meanings: IF X THEN IF X THEN stmt . ELSE stmt
   warning:         shift:  IF X THEN [stmt: IF X THEN stmt . ELSE stmt]
   warning:         reduce: IF X THEN [stmt: IF X THEN stmt .] ELSE stmt
   warning:     hint: to shift without this warning, give ELSE a higher precedence than the rule to reduce

The dot shows how much of a rule the parser has read when it sees the token.
Here, the parser has read ``IF X THEN stmt``, and the next token is ``ELSE``.
It can either continue with the rule on line 56, or finish the rule on line
54. It continues, so the ``ELSE`` belongs to the nearest ``IF``.

The example is an input that the grammar can read in two ways, so the grammar
is ambiguous. The lines below it show both ways: ``[stmt: ...]`` is the part
that is read as a ``stmt``. In the first one, the ``ELSE`` belongs to the
second ``IF``; in the other one, to the first.

The hint is shown when a precedence solves the problem; see
:ref:`parser-precedence`.

In a reduce/reduce conflict, the parser has read the end of two or more
rules. It uses the one that comes first in the grammar, also if the rules for
one symbol are in several places:

.. code-block:: text

   warning: shift/reduce conflicts: 0, reduce/reduce conflicts: 1
   warning: reduce/reduce conflict on ',', resolved with the earlier rule
   warning:     used:   type : ID .  (line 15)
   warning:     unused: name : ID .  (line 17)
   warning:     no example with two meanings found; an example for each choice:
   warning:         used:   [type: ID .] ',' INT
   warning:         unused: [name: ID .] ',' STRING

Here, CookCC did not find an input with two meanings, so it shows an input for
each rule. Often the grammar is not ambiguous, but the parser needs more than
one token to decide. A precedence does not help in this case: change the
grammar so that the parser can decide later. CookCC limits the time it spends
on the search, so it can also miss an input with two meanings.

Conflicts between the same rules are described together, so there can be fewer
descriptions than conflicts. When there are many, only the first ones are
shown; the :ref:`analysis file <parser-analysis>` has all of them.

.. versionchanged:: 1.0
   Earlier versions show only the number of conflicts.

For a grammar written with annotations, ``javac`` reports each conflict as a
warning on the ``@Rule`` that is not used.

.. _parser-unfinished-rules:

Rules that can never be finished
--------------------------------

A non-terminal can be finished if one of its productions has only tokens and
non-terminals that can be finished; an empty production can always be finished.
A non-terminal whose every production needs itself again, directly or through
other rules, matches no input at all. The usual cause is a missing base case:

.. code-block:: text

   list : list ',' ID ;          (needs "| ID")

For the start symbol this is an error, since the parser could not accept any
input. For any other non-terminal, CookCC warns at its first production and
names the non-terminals that its productions need:

.. code-block:: text

   warning: list can never be finished: each of its rules needs list  (line 8)

The productions that use such a non-terminal can never be used either, so the
parser rejects every input that would need them. In the
:doc:`extended grammar <extended-grammar>`, ``x*`` and ``x?`` can always be
finished, while ``x+`` and a group need what they contain. With annotations,
``javac`` shows the warning on the ``@Rule``.

Tokens that are not used
------------------------

CookCC warns about tokens that are declared but that no rule uses:

.. code-block:: text

   warning: Following terminals are specified but not used:
   warning:     COMMENT

If the lexer returns such a token, it is a syntax error. Remove the token, use it
in a rule, or, for tokens such as comments, let the parser skip it: with
``@Ignore`` in :doc:`annotations <../grammars/java-annotations>`, :ref:`\<ignore\>
<xml-ignore>` in XML, or ``%ignore`` in :doc:`yacc files <../grammars/yacc>`.

Table formats
-------------

The parser tables can be generated in the ``ecs`` or the ``compressed``
format. See :doc:`../reference/table-formats`.

.. _parser-default-reduce:

Default reduce
--------------

With ``-defaultreduce`` (or ``defaultreduce="true"`` on ``<parser>``), the
error entries of every state that can reduce are turned into that reduction.
This makes the ``compressed`` table smaller, but errors are detected a few
steps later, which makes error recovery slightly harder. The rules of the start
symbol are left out, unless they contain ``error``, since their actions can end the
parse with ``return``.

Do not use it with a grammar that allows any number of empty symbols in a row,
such as ``s : p s`` where ``p`` can be empty. On a syntax error, the parser could
add empty symbols until it runs out of memory. CookCC reports conflicts for such
a grammar.

.. _parser-analysis:

Analysis output
---------------

With the ``-analysis`` option, CookCC writes a description of the parser's
symbols, states and items, with a description of all the
shift/reduce and reduce/reduce conflicts, to `cookcc_parser_analysis.txt
<https://github.com/coconut2015/cookcc/blob/master/tests/java/parser/calc/cookcc_parser_analysis.txt>`__
in the current directory. It helps to track down conflicts in a grammar.
Similarly, ``-lexeranalysis`` writes an analysis of the lexer to
``cookcc_lexer_analysis.txt``.
