Yacc
====

``-lang yacc`` writes the parser grammar in `yacc
<https://en.wikipedia.org/wiki/Yacc>`__ format. Use it to share a grammar with
other tools, or to check what CookCC made of a grammar.

.. code-block:: bash

   java -jar cookcc-0.4.3.jar -lang yacc -o calc.y Calc.xcc

Options
-------

.. list-table::
   :header-rows: 1
   :widths: 25 75

   * - Option
     - Description
   * - ``-o <file>``
     - The output file. Without it, the output goes to the console. (Since
       0.3.2.)

What is exported
----------------

The output is a starting point rather than a finished yacc file. In 0.4.3:

- :doc:`Extended grammar operators <../parser/extended-grammar>` (``?``,
  ``*``, ``+``, ``|`` and grouping) are written as they are, so yacc, bison
  and CookCC's own :doc:`yacc input <../grammars/yacc>` do not accept them.
- Every ``<tokens>`` group is written as ``%left``, ``%right`` or
  ``%nonassoc``. Groups without a type become ``%nonassoc``.
- ``<type>`` declarations and ``<ignore>`` lists are not exported.
- Yacc has no lexer section, so a ``<lexer>`` is not exported.

Versions after 0.4.3 expand the extended grammar into plain rules and export the
other parts, so that the output can be read back.
