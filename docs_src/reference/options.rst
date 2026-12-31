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
     - List the options. Add ``-lang <language>`` to include the options of
       that language.
     -
     -
   * - ``-lang <language>``
     - Output language: ``java`` (default), ``yacc``, ``xcc``, ``xtx`` or
       ``plain``. 1.0 renamed ``xml`` to ``xcc``.
     -
     - ``lang``
   * - ``-quiet``
     - No warnings. Errors are still printed.
     -
     -
   * - ``-debug``
     - Generate code that traces the lexer and the parser.
     - ``debug``
     - ``debug``
   * - ``-unicode``
     - Lexer for 16-bit characters.
     -
     -
   * - ``-utf8``
     - Lexer that matches characters in UTF-8 bytes. Only for ``-lang xtx``. See
       :ref:`lexer-utf8`.
     -
     -
   * - ``-lexertable <format>``
     - Lexer table format: ``ecs`` (default), ``full`` or ``compressed``, in
       any letter case. Java code for a Unicode lexer cannot use ``full``.
       See :doc:`table-formats`.
     - ``lexerTable``
     - ``lexertable``
   * - ``-parsertable <format>``
     - Parser table format: ``ecs`` (default) or ``compressed``, in any letter
       case. See :doc:`table-formats`.
     - ``parserTable``
     - ``parsertable``
   * - ``-eob <choice>``
     - Use ``\0`` to mark the end of the lexer buffer: ``auto`` (default),
       ``on`` or ``off``. ``auto`` turns it on for the ``compressed`` lexer
       table only. Use ``off`` for :ref:`binary input <java-eob-binary>`.
       See :ref:`java-eob`. *New in 1.0.*
     -
     -
   * - ``-defaultreduce``
     - Reduce by default for smaller parser tables; see
       :ref:`parser-default-reduce`.
     - ``defaultReduce``
     - ``defaultreduce``
   * - ``-analysis``
     - Write ``cookcc_parser_analysis.txt``; see :ref:`parser-analysis`.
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
     - ``destdir``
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

Yacc, XCC, XTX and plain text output options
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
       :doc:`../output/xtx`. *New in 1.0.*

Grammar settings
----------------

Some settings are part of the grammar. If there is an option for the table
format as well, the option takes precedence.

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
   * - UTF-8 lexer
     - ``<cookcc utf8>``
     -
     - ``-utf8``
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
