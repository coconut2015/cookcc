Yacc (``.y``)
=============

CookCC can read traditional yacc and bison grammar files. This input is mainly
there to compare CookCC's parser tables with those of yacc for the same
grammar, and to give existing grammars a starting point. It covers the common
directives, not every yacc or bison feature: features that only bison has,
such as ``%define`` or GLR parsing, are not supported, and full compatibility
is not a goal. For new grammars, use the :doc:`XML format <xml>` or
:doc:`Java annotations <java-annotations>`.

A yacc file only describes a parser: the lexer has to be written separately,
for example as an ``.xcc`` file or as Java annotations, or by hand.

.. code-block:: bash

   java -jar cookcc-1.0.0.jar -class org.example.Calc -d src calc.y

To move a grammar to CookCC's own XML format, read it and write it back out
with ``-lang xcc`` (see :doc:`../output/xcc`).

CookCC reads ``.y`` files as UTF-8, whatever the platform's default encoding
is. A UTF-8 byte order mark at the start of the file, which some Windows
editors add, is skipped. A file that is not valid UTF-8, such as one saved in
Windows-1252, is an error that names the line of the first bad byte; save the
file as UTF-8 to fix it.

Directives such as ``%token`` and ``%start`` can be indented, and several can be on
one line. An unknown directive at the beginning of a line is ignored with a
warning, together with its arguments, up to the next directive or ``%%`` outside braces. Anywhere
else, it is an error.

``%start`` can be given only once. A second ``%start``, even for the same
symbol, is an error.

Code sections
-------------

- Code between ``%{`` and ``%}`` in the first section is placed at the top of
  the generated file, as the ``fileheader`` code.
- The code in the third section (after the second ``%%``) is placed in the
  body of the generated class, as the ``default`` code.

See :ref:`java-code-locations` for where each piece of code goes.

Value types and actions
-----------------------

The type tag in ``%token <Type>``, ``%left <Type>`` (and the other precedence
directives) and ``%type <Type>`` is a Java type, and it may be generic:

.. code-block:: text

   %token <String> WORD
   %type <java.util.Map<String, java.util.List<Integer>>> table

Values reach an action as ``$1``, ``$2`` and so on, cast to the declared type;
``$$`` is an ``Object``.

A name in ``%type`` must be a token, a character such as ``'+'``, or a rule;
any other name is an error. A symbol can be given the same type more than
once, but two different types, for example ``%token <Integer> NUM`` and then
``%type <String> NUM``, are an error.

An action ends at the ``}`` that matches its opening ``{``. Braces inside
Java comments, string literals, text blocks and character literals are not
counted, so an action such as ``{ s = "}"; c = '{'; }`` is read whole.

A form feed or a vertical tab, which older files often have between their parts, is a
space. Any other character that the yacc reader does not understand, outside of code and
actions, is an error.

Token names
-----------

A string after a token in ``%token``, ``%left``, ``%right`` or ``%nonassoc`` is its
:ref:`readable name <parser-token-names>`, which syntax error messages show instead
of the token:

.. code-block:: text

   %token INTEGER "number" VARIABLE "variable name" WHILE
   %left LE "'<='" GE "'>='"

In the string, write ``\"`` for a double quote and ``\\`` for a backslash.

.. versionadded:: 1.0

.. _yacc-differences:

Differences from yacc and bison
-------------------------------

Non-terminal names
~~~~~~~~~~~~~~~~~~

Non-terminal names must match ``[_a-zA-Z][_a-zA-Z0-9]*``. Bison also allows
dots and dashes; rename such symbols.

Embedded actions are not supported
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~

An action in the middle of a production is a syntax error:

.. code-block:: c

   A : B { /* embedded action */ } C
         { /* regular action */ }
     ;

Move the embedded action into an empty rule of its own, which is what yacc
does internally:

.. code-block:: c

   A : B T C
         { /* regular action */ }
     ;
   T :   { /* embedded action */ }
     ;

Strings are only names
~~~~~~~~~~~~~~~~~~~~~~

In bison, the string of a token can stand for it in the rules, and two tokens
cannot have the same string. In CookCC, the rules use the token itself, and
tokens can share a name.

Bison only allows the string of a token in ``%token``. In ``%left``, ``%right`` and
``%nonassoc``, bison reads it as another token.

Each token is declared once
~~~~~~~~~~~~~~~~~~~~~~~~~~~

As in yacc and bison, ``%token`` declares tokens without a precedence. There,
such a token may be listed again in ``%left``, ``%right`` or ``%nonassoc`` to
give it one. In CookCC, that is an error (``Duplicate token``). Declare each
token exactly once: with ``%token`` if it needs no precedence, and otherwise
with the directive that gives it the right one.

CookCC extensions
-----------------

``%ignore`` and ``%capture``
~~~~~~~~~~~~~~~~~~~~~~~~~~~~

CookCC accepts two extra directives in the first section, for tokens that
the parser should skip:

.. code-block:: text

   %ignore SPACE COMMENT
   %capture COMMENT

- ``%ignore`` lists tokens that the parser skips. It is the same as
  ``<ignore list="..."/>`` in :ref:`XML input <xml-ignore>`, and its tokens
  cannot be used in a rule.
- ``%capture`` lists ignored tokens that are kept and attached to the next
  token that is not ignored. It is the same as the ``capture`` attribute of
  ``<ignore>``, and needs an ``%ignore`` line.

Each directive is followed by one or more token names, like ``%token``, and can
appear at most once. Yacc and bison do not understand these directives.
