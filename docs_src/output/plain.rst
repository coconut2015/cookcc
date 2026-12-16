Plain Text
==========

``-lang plain`` writes the lexer and parser tables as plain text. It is meant
for debugging, and for tools that want to read CookCC's DFA tables, for
example to generate code in a language that CookCC does not support. The
output file is written in UTF-8.

When the end-of-buffer (EOB) marker is on (``-eob``, on by default for the
``compressed`` table only), ``\0`` leads from every lexer DFA state to the
end-of-buffer state, the last state, which accepts the case value given by
``eob`` and has no transitions. This lets a generated lexer use ``\0`` to mark
the end of its buffer. The real ``\0`` transition of each DFA state is in the
``# nul`` section; use it when the lexer reaches the end-of-buffer state at a
``\0`` that is part of the input. With the marker off, ``eob`` and ``# nul``
are left out and the tables are as before.

.. versionadded:: 1.0.0
   The end-of-buffer state, ``eob`` and the ``# nul`` section.

.. code-block:: bash

   java -jar cookcc-0.4.3.jar -lang plain -o tables.txt Calc.xcc

Options
-------

.. list-table::
   :header-rows: 1
   :widths: 25 75

   * - Option
     - Description
   * - ``-o <file>``
     - The output file. Without it, the output goes to the console. (Since
       0.3.)
