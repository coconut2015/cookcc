Yacc
====

The output from this language is the parser grammar in
`yacc <http://en.wikipedia.org/wiki/Yacc>`__ format.

Yacc output can be selected using the ``-lang yacc`` command line
option.

Command Line Options
--------------------

+---------------+-----------+--------------------------------------------------+
| Option        | Version   | Description                                      |
+===============+===========+==================================================+
| ``-o <file>`` | 0.3.2+    | Specify the complete path for the output file.   |
|               |           | If this option is not specified, the default     |
|               |           | output is the console.                           |
+---------------+-----------+--------------------------------------------------+

What Is Exported
----------------

Extended grammar
~~~~~~~~~~~~~~~~

CookCC's extended grammar operators (``?``, ``*``, ``+``, ``|``, and
``(...)`` grouping) are expanded into plain yacc rules so the output can
be read back by CookCC's yacc input reader. Generated helper rules are
named ``cc_ebnf_1``, ``cc_ebnf_2``, and so on (with ``_`` appended if a
name collides with an existing rule or token). Each generated rule gets a
Java action using ``org.yuanheng.cookcc.ASTNode`` or
``org.yuanheng.cookcc.ASTListNode`` matching the runtime behavior of
CookCC's Java parser template.

Tokens
~~~~~~

The first untyped ``<tokens>`` group is written as ``%token``. An untyped
``<tokens>`` group after another group is written as ``%nonassoc`` so its
precedence level is preserved. Typed token groups keep ``%left``,
``%right``, or ``%nonassoc``.

Types
~~~~~

``<type>`` declarations whose format is ``((X){0})`` (where ``X`` does
not contain ``)``) are written as ``%type <X> sym1 sym2 ...`` directives
using the same renamed rule names as the grammar. Any other format cannot
be expressed in yacc and is written as a comment:

::

    /* type format "FORMAT": sym1 sym2 */

Ignore and capture lists
~~~~~~~~~~~~~~~~~~~~~~~~

If the parser has an ``<ignore>`` list, it is written in section 1 (after
token and type directives and before ``%start``) using ``%ignore`` and,
when a capture list is present, ``%capture``:

::

    %ignore COMMENT SPACE
    %capture COMMENT

``%ignore`` and ``%capture`` are CookCC extensions accepted by CookCC's
yacc reader; Bison and traditional yacc reject them.

Lexer
~~~~~

Yacc has no lexer section, so any ``<lexer>`` definition in the input is
not exported.
