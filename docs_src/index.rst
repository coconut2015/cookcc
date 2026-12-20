CookCC
======

CookCC is a combined lexer and parser generator for Java. From a single
grammar it generates a fast lexical analyzer (a DFA-based scanner in the style
of `flex <https://github.com/westes/flex>`__) and an
`LALR(1) <https://en.wikipedia.org/wiki/LALR_parser>`__ parser (in the style
of yacc and bison), both packed into one self-contained Java class.

What makes CookCC different
---------------------------

**Lexers and parsers written as Java annotations.**
   Lexer patterns and grammar rules can be written as annotations on ordinary
   Java methods, so the grammar lives in your source code. Your IDE's syntax
   highlighting, code completion, refactoring and error checking all work on
   it, and there are no ``$1``/``$$`` placeholders to keep track of. See
   :doc:`grammars/java-annotations`.

**Fast generated code.**
   CookCC stores and loads its DFA tables in a way that keeps the start-up
   cost of the generated Java code low, and the generated lexer and parser
   loops have been tuned case by case for speed. See
   :ref:`java-performance`.

**Small tables.**
   The lexer DFA is minimized (flex does not minimize its DFA), and both the
   lexer and the parser tables can be compressed with an algorithm similar to
   the one flex uses. See :doc:`reference/table-formats`.

**No runtime dependencies.**
   The generated Java code needs no library at run time. The only exception
   is the tiny ``cookcc-rt`` library, which is needed only when a grammar uses
   the :doc:`extended grammar operators <parser/extended-grammar>`.

Other input formats are supported too: an XML grammar format (``.xcc``) and
traditional yacc / bison files. Besides Java, CookCC can export a grammar as
yacc, as XML, or as plain-text tables.

.. _cpp-csharp:

C++ and C#
----------

Two sister projects bring the same approach to other languages: patterns and
grammar rules are written in your own code, on the methods that act on them.

.. list-table::
   :header-rows: 1
   :widths: 25 15 60

   * - Language
     - Project
     - How the grammar is written
   * - C++17 or later
     - `cookcc-cpp <https://github.com/coconut2015/cookcc-cpp>`__
     - Attributes such as ``[[cookcc::lex (...)]]`` and
       ``[[cookcc::rule (...)]]`` on member functions. See its
       `user guide <https://coconut2015.github.io/cookcc-cpp/>`__.
   * - C# (.NET SDK 8 or later)
     - `cookcc-cs <https://github.com/coconut2015/cookcc-cs>`__
     - Attributes such as ``[Lex (...)]`` and ``[Rule (...)]`` on the methods
       of a partial class.

Both run CookCC during the build to compute the tables, which they read as
:doc:`XTX <output/xtx>`, and then write the lexer and parser in their own
language. The build needs Java, but the finished program does not. Both are in
development and have no release yet.

Requirements
------------

- CookCC runs on Java 8 or later.
- The generated Java code compiles and runs on Java 8, and it does not need
  Java 8 features, so it can also be compiled for older Java versions.
- The :doc:`Maven plugin <build/maven>` supports Maven 3.6.3 through 3.10.
  An :doc:`Ant task <build/ant>` and a :doc:`command line <build/command-line>`
  interface are available as well.

The current release is |version|.

License
-------

CookCC is licensed under the `Apache License 2.0
<https://www.apache.org/licenses/LICENSE-2.0>`__. Versions before 0.4 were
released under the new BSD license. The license only applies to CookCC itself:
the code that CookCC generates belongs to you.

.. toctree::
   :maxdepth: 2
   :caption: Getting Started
   :hidden:

   getting-started/installation
   getting-started/quick-start
   Tutorial slides (PDF) <https://github.com/coconut2015/cookcc/blob/master/docs_src/CookCC.pdf>

.. toctree::
   :maxdepth: 2
   :caption: Writing Grammars
   :hidden:

   grammars/choosing
   grammars/java-annotations
   grammars/xml
   grammars/yacc

.. toctree::
   :maxdepth: 2
   :caption: Lexer Guide
   :hidden:

   lexer/overview
   lexer/patterns
   lexer/warnings

.. toctree::
   :maxdepth: 2
   :caption: Parser Guide
   :hidden:

   parser/overview
   parser/extended-grammar
   parser/ast-nodes
   parser/error-recovery

.. toctree::
   :maxdepth: 2
   :caption: Generated Output
   :hidden:

   output/java
   output/yacc
   output/xcc
   output/xtx
   output/plain

.. toctree::
   :maxdepth: 2
   :caption: Build Integration
   :hidden:

   build/command-line
   build/maven
   build/ant
   build/javac

.. toctree::
   :maxdepth: 2
   :caption: Reference
   :hidden:

   reference/upgrading
   reference/options
   reference/table-formats
   reference/encoding-detection
   reference/faq
   reference/troubleshooting
   reference/legacy
   reference/building

.. toctree::
   :maxdepth: 1
   :caption: Project
   :hidden:

   GitHub repository <https://github.com/coconut2015/cookcc>
   Discussions <https://github.com/coconut2015/cookcc/discussions>
   JavaDoc <https://javadoc.io/doc/org.yuanheng.cookcc/cookcc>
   Test cases <https://github.com/coconut2015/cookcc/tree/master/tests>
   License <https://www.apache.org/licenses/LICENSE-2.0>

Where to go next
----------------

- New to CookCC? Start with :doc:`getting-started/installation` and the
  :doc:`getting-started/quick-start`.
- Not sure which grammar format to use? Read :doc:`grammars/choosing`.
- Working in another language? See :ref:`cpp-csharp`.
- Adding CookCC to a build? See :doc:`build/maven`, :doc:`build/ant` or
  :doc:`build/command-line`.
- Upgrading from 0.4.3? See :doc:`reference/upgrading`.
- Something not working? See :doc:`reference/troubleshooting`, or ask in
  `Discussions <https://github.com/coconut2015/cookcc/discussions>`__.
