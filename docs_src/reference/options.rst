Option Reference
================

All CookCC options in one place, with the equivalent setting in each build
tool. On the command line they are written as shown. For the annotation
processor, drop the leading ``-`` and add ``-A`` (``-Alexertable=ecs``); see
:doc:`../build/javac`. Options without a Maven or Ant attribute can be passed
there with a nested ``<option>`` element.

General options
---------------

.. list-table::
   :header-rows: 1
   :widths: 24 40 18 18

   * - Option
     - Description
     - Maven ``<task>``
     - Ant ``<cookcc>``
   * - ``-help``
     - List the options.
     -
     -
   * - ``-lang <language>``
     - ``java`` (default), ``yacc``, ``xcc``, ``xtx`` or ``plain``.
     -
     - ``lang``
   * - ``-quiet``
     - No warnings. Errors are still printed.
     -
     -
   * - ``-debug``
     - Generate debugging code.
     - ``debug``
     - ``debug``
   * - ``-unicode``
     - Lexer for 16-bit characters.
     -
     -
   * - ``-lexertable <format>``
     - ``ecs`` (default), ``full`` or ``compressed``, in any letter case.
     - ``lexerTable``
     - ``lexertable``
   * - ``-parsertable <format>``
     - ``ecs`` (default) or ``compressed``, in any letter case.
     - ``parserTable``
     - ``parsertable``
   * - ``-eob <choice>``
     - Use ``\\0`` to mark the end of the lexer buffer: ``auto`` (default),
       ``on`` or ``off``. ``auto`` turns it on for the ``compressed`` lexer
       table only. See :ref:`java-eob`. *New in 1.0.0.*
     -
     -
   * - ``-defaultreduce``
     - Reduce by default for smaller parser tables.
     - ``defaultReduce``
     - ``defaultreduce``
   * - ``-analysis``
     - Write ``cookcc_parser_analysis.txt``.
     - ``analysis``
     - ``analysis``
   * - ``-lexeranalysis``
     - Write ``cookcc_lexer_analysis.txt``.
     - ``lexerAnalysis``
     -
   * - ``-analysisdir <directory>``
     - Directory of the analysis files. Default: the working directory.
     -
     -

Java output options
-------------------

.. list-table::
   :header-rows: 1
   :widths: 24 40 18 18

   * - Option
     - Description
     - Maven ``<task>``
     - Ant ``<cookcc>``
   * - ``-d <directory>``
     - Output directory.
     -
     - ``destdir`` (annotation grammars)
   * - ``-class <name>``
     - Fully qualified class name. Default ``Lexer``.
     -
     -
   * - ``-public``
     - Make the class ``public``.
     - ``public``
     -
   * - ``-abstract``
     - Make the class ``abstract``, without ``main ()``.
     - ``abstract``
     -
   * - ``-extend <class>``
     - Parent class of the generated class.
     - ``extend``
     -
   * - ``-generics``
     - Use generics in the generated code.
     -
     -
   * - ``-nogenerated``
     - Do not add the ``Generated`` annotation.
     -
     -

See :doc:`../output/java`.

Yacc, XML, XTX and plain text output options
--------------------------------------------

.. list-table::
   :header-rows: 1
   :widths: 24 76

   * - Option
     - Description
   * - ``-o <file>``
     - Output file. Without it, the output goes to the console.
   * - ``-doctype``
     - XTX only: write a ``DOCTYPE`` line that names the DTD. See
       :doc:`../output/xtx`. *New in 1.0.0.*

Grammar settings
----------------

Some settings are part of the grammar rather than options. The command line
options above override the table formats.

.. list-table::
   :header-rows: 1
   :widths: 25 25 25 25

   * - Setting
     - XML
     - Java annotations
     - Option
   * - Unicode lexer
     - ``<cookcc unicode>``
     - ``@CookCCOption (unicode)``
     - ``-unicode``
   * - Lexer table format
     - ``<lexer table>``
     - ``@CookCCOption (lexerTable)``
     - ``-lexertable``
   * - Parser table format
     - ``<parser table>``
     - ``@CookCCOption (parserTable)``
     - ``-parsertable``
   * - Line mode
     - ``<lexer linemode>``
     - ``@CookCCOption (lineMode)``
     -
   * - Token and symbol positions
     - ``<lexer position>``
     - ``@CookCCOption (position)``
     -
   * - Backup warnings
     - ``<lexer warnbackup>``
     - ``@CookCCOption (warnBackup)``
     -
   * - Start symbol
     - ``<parser start>``
     - ``@CookCCOption (start)``
     -
   * - Default reduce
     - ``<parser defaultreduce>``
     -
     - ``-defaultreduce``
   * - Error recovery
     - ``<parser recovery>``
     -
     -
