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

Values
------

Every symbol can carry a value (a Java object). A token's value is set by the
lexer action that returns the token. A non-terminal's value is set by the
action of the production that produced it: with ``$$`` in XML and yacc input,
or with the method's return value for Java annotations. The values of the
right-hand side symbols are ``$1``, ``$2``, ... or the method parameters
listed in ``args``.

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
- When the token or the production has no precedence, the conflict is not
  resolved. As in yacc, the parser shifts, and CookCC warns about it; see
  :ref:`parser-conflicts`.

The classic dangling ``else`` is handled this way, by giving the ``if``
production without ``else`` a lower precedence than the ``ELSE`` token:

.. code-block:: xml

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

The dot shows how much of a rule the parser has read when it sees the token.
Here, the parser has read ``IF X THEN stmt``, and the next token is ``ELSE``.
It can either continue with the rule on line 56, or finish the rule on line
54. It continues, so the ``ELSE`` belongs to the nearest ``IF``.

In a reduce/reduce conflict, the parser has read the end of two or more
rules. It uses the one that comes first in the grammar:

.. code-block:: text

   warning: shift/reduce conflicts: 0, reduce/reduce conflicts: 1
   warning: reduce/reduce conflict on ',', resolved with the earlier rule
   warning:     used:   type : ID .  (line 15)
   warning:     unused: name : ID .  (line 17)

Conflicts between the same rules are described together, so there can be fewer
descriptions than conflicts. When there are many, only the first ones are
shown; the :ref:`analysis file <parser-analysis>` has all of them.

.. versionchanged:: 1.0
   Earlier versions show only the number of conflicts.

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
steps later, which makes error recovery slightly harder.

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
