Extended Grammar
================

CookCC adds a few operators to the right-hand side of productions, in the
style of EBNF, to save writing helper rules by hand:

.. list-table::
   :header-rows: 1
   :widths: 20 80

   * - Operator
     - Meaning
   * - ``X?``
     - ``X`` is optional.
   * - ``X+``
     - One or more ``X``.
   * - ``X*``
     - Zero or more ``X``.
   * - ``(X Y)``
     - Groups symbols, usually so that another operator applies to all of
       them.
   * - ``(X | Y)``
     - Either ``X`` or ``Y``.

CookCC turns each use of an operator into helper rules, shown below with
names like ``@1``. The values of lists and groups are collected in
``ASTNode`` and ``ASTListNode`` objects from the small ``cookcc-rt`` runtime
library, which then has to be on the class path of the generated parser (see
:doc:`../getting-started/installation`).

The `extended grammar tests
<https://github.com/coconut2015/cookcc/tree/master/tests/java/parser/ext>`__
have more examples. The examples here are in XML; the same operators work in
the ``rhs`` of ``@Rule`` and in yacc input.

With the :ref:`position option <parser-positions>`, these objects also know
where their text is in the input: ``getLine ()``, ``getColumn ()``,
``getOffset ()``, ``getEndLine ()``, ``getEndColumn ()``, ``getEndOffset ()``
and ``getInputName ()``. The line is ``0`` in an object that the parser did not
create. To give it a position, call ``setPosition``.

Optional: ``?``
---------------

.. code-block:: xml

   <grammar rule="G">
       <rhs>A B?</rhs>
   </grammar>

is the same as

.. code-block:: xml

   <grammar rule="G">
       <rhs>A @1</rhs>
   </grammar>
   <grammar rule="@1">
       <rhs>B</rhs>
       <action>$$ = $1;</action>
       <rhs></rhs>
       <action>$$ = null;</action>
   </grammar>

The value of an optional symbol is ``null`` when it is absent. With
parentheses, several symbols can be optional together, and their values are
collected in an ``org.yuanheng.cookcc.ASTNode``:

.. code-block:: xml

   <grammar rule="G">
       <rhs>A (B C)?</rhs>
   </grammar>

is the same as

.. code-block:: xml

   <grammar rule="G">
       <rhs>A @1</rhs>
   </grammar>
   <grammar rule="@1">
       <rhs>B C</rhs>
       <action>$$ = new ASTNode (); $$.add ($1); $$.add ($2);</action>
       <rhs></rhs>
       <action>$$ = null;</action>
   </grammar>

Lists: ``+`` and ``*``
----------------------

``+`` repeats a symbol one or more times, and collects the values in an
``org.yuanheng.cookcc.ASTListNode``:

.. code-block:: xml

   <grammar rule="G">
       <rhs>A B+</rhs>
   </grammar>

is the same as

.. code-block:: xml

   <grammar rule="G">
       <rhs>A @1</rhs>
   </grammar>
   <grammar rule="@1">
       <rhs>B</rhs>
       <action>$$ = new ASTListNode (); $$.add ($1);</action>
       <rhs>@1 B</rhs>
       <action>$$.add ($2);</action>
   </grammar>

A group of symbols can be repeated too. All the values go into a single
``ASTListNode``:

.. code-block:: xml

   <grammar rule="G">
       <rhs>A (B C)+</rhs>
   </grammar>

is the same as

.. code-block:: xml

   <grammar rule="G">
       <rhs>A @1</rhs>
   </grammar>
   <grammar rule="@1">
       <rhs>B C</rhs>
       <action>$$ = new ASTListNode (); $$.add ($1); $$.add ($2);</action>
       <rhs>@1 B C</rhs>
       <action>$$.add ($2); $$.add ($3);</action>
   </grammar>

``B+`` and ``(B)+`` are the same; no extra ``ASTNode`` is created for the
single symbol in parentheses.

``*`` works like ``+``, but also allows zero repetitions.

Grouping: ``( )``
-----------------

Parentheses group symbols:

- They must contain at least one symbol; ``()`` is not allowed.
- They are mostly used with the other operators, as shown above.
- On their own, as in ``A (B) C``, they collect the values of the enclosed
  symbols in an ``ASTNode``.
- They can be nested, as in ``((A))``, although that is rarely useful.

Alternatives: ``|``
-------------------

.. code-block:: xml

   <grammar rule="G">
       <rhs>A (B | C)</rhs>
   </grammar>

is the same as

.. code-block:: xml

   <grammar rule="G">
       <rhs>A @1</rhs>
   </grammar>
   <grammar rule="@1">
       <rhs>B</rhs>
       <action>$$ = $1;</action>
       <rhs>C</rhs>
       <action>$$ = $1;</action>
   </grammar>

An alternative cannot be empty. To make the choice optional, combine it with
``?``. Here ``A`` can be followed by ``B D``, ``C D`` or just ``D``:

.. code-block:: xml

   <grammar rule="G">
       <rhs>A (B | C)? D</rhs>
   </grammar>

Exporting to yacc
-----------------

When a grammar with these operators is exported with ``-lang yacc``, the
helper rules are written out as ordinary yacc rules; see
:doc:`../output/yacc`.
