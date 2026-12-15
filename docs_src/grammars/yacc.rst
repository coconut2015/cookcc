Yacc (``.y``)
=============

CookCC can read traditional yacc and bison grammar files, so existing grammars
can be brought over with few changes. A yacc file only describes a parser:
the lexer has to be written separately, for example as an ``.xcc`` file or as
Java annotations, or by hand.

.. code-block:: bash

   java -jar cookcc-0.4.3.jar -class org.example.Calc -d src calc.y

To move a grammar to CookCC's own XML format, read it and write it back out
with ``-lang xml`` (see :doc:`../output/xml`).

CookCC reads ``.y`` files as UTF-8, whatever the platform's default encoding
is.

Code sections
-------------

- Code between ``%{`` and ``%}`` in the first section is placed at the top of
  the generated file, as the ``fileheader`` code.
- The code in the third section (after the second ``%%``) is placed in the
  body of the generated class, as the ``default`` code.

See :ref:`java-code-locations` for where each piece of code goes.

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

``%token`` declares non-associative tokens
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~

In yacc and bison, ``%token`` declares a token without precedence, and the
token may be listed again in ``%left``, ``%right`` or ``%nonassoc`` to give it
one. In CookCC, ``%token`` works like ``%nonassoc``, and a token declared
with ``%token`` cannot appear in another token declaration. Declare each token
exactly once, with the directive that gives it the precedence it needs.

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
  ``<ignore list="..."/>`` in :ref:`XML input <xml-ignore>`.
- ``%capture`` lists ignored tokens that are kept and attached to the next
  token that is not ignored. It is the same as the ``capture`` attribute of
  ``<ignore>``, and needs an ``%ignore`` line.

Each directive starts a line (leading spaces or tabs are allowed) and is
followed by one or more token names, like ``%token``. Each can appear at most
once. Yacc and bison do not understand these directives.
