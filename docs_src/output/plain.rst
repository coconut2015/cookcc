Plain Text
==========

``-lang plain`` writes the lexer and parser tables as plain text. It is meant
for debugging, and for tools that want to read CookCC's DFA tables, for
example to generate code in a language that CookCC does not support. The
output file is written in UTF-8.

The ``\0`` column of the lexer DFA always jams, so that a generated lexer can
use ``\0`` as its end-of-buffer sentinel. The real ``\0`` transition of each
DFA state is in the ``# nul`` section; use it when the lexer stops at a ``\0``
that is part of the input.

.. versionadded:: 1.0.0
   The ``# nul`` section.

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
