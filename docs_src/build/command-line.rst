Command Line
============

The CookCC jar can be run directly to generate code from ``.xcc`` and yacc
files:

.. code-block:: bash

   java -jar cookcc-0.4.3.jar [options] file

For example, to generate ``src/org/example/Calc.java`` from ``Calc.xcc``:

.. code-block:: bash

   java -jar cookcc-0.4.3.jar -class org.example.Calc -d src Calc.xcc

Grammars written as Java annotations are processed by ``javac`` instead; see
:doc:`javac`.

Options
-------

These options apply to every output language:

.. list-table::
   :header-rows: 1
   :widths: 30 70

   * - Option
     - Description
   * - ``-help``
     - List the options. Add ``-lang <language>`` to include that language's
       options.
   * - ``-lang <language>``
     - Output language: ``java`` (default), ``yacc``, ``xcc``, ``xtx`` or
       ``plain``. See the Generated Output pages. ``xcc`` replaces ``xml``,
       which 1.0.0 removed.
   * - ``-quiet``
     - Do not print warnings. Errors are still printed.
   * - ``-debug``
     - Generate debugging code. What it does depends on the output language.
   * - ``-unicode``
     - Generate a lexer for 16-bit characters.
   * - ``-lexertable <format>``
     - Lexer table format: ``ecs`` (default), ``full`` or ``compressed``, in
       any letter case.
       Overrides the format set in the grammar. Java code for a
       ``-unicode`` lexer cannot use ``full``. See
       :doc:`../reference/table-formats`.
   * - ``-parsertable <format>``
     - Parser table format: ``ecs`` (default) or ``compressed``, in any
       letter case. Overrides
       the format set in the grammar.
   * - ``-defaultreduce``
     - Make the parser table smaller by reducing by default; see
       :ref:`parser-default-reduce`.
   * - ``-analysis``
     - Write ``cookcc_parser_analysis.txt``; see :ref:`parser-analysis`.
   * - ``-lexeranalysis``
     - Write ``cookcc_lexer_analysis.txt``.
   * - ``-analysisdir <directory>``
     - Write the analysis files to this directory instead of the working
       directory.

Each output language has options of its own, such as ``-class`` and ``-d``
for Java; see :doc:`../output/java`, :doc:`../output/yacc`,
:doc:`../output/xcc`, :doc:`../output/xtx` and :doc:`../output/plain`. An
option that the language does not have is an error.
:doc:`../reference/options` lists all options in one table.
