Choosing an Input Format
========================

CookCC reads grammars in three formats. All three describe the same things
(tokens, lexer patterns, grammar rules and actions), and they all produce the
same kind of generated code.

.. list-table::
   :header-rows: 1
   :widths: 18 27 27 28

   * -
     - Java annotations
     - XML (``.xcc``)
     - Yacc (``.y``)
   * - Lexer
     - Yes
     - Yes
     - No
   * - Parser
     - Yes
     - Yes
     - Yes
   * - Where actions live
     - Ordinary Java methods
     - Code inside ``<action>`` tags
     - Code inside ``{ }`` blocks
   * - Symbol values
     - Method parameters (``args``)
     - ``$$``, ``$1``, ``$2``, ...
     - ``$$``, ``$1``, ``$2``, ...
   * - How CookCC runs
     - As a ``javac`` annotation processor
     - ``java -jar``, Maven or Ant
     - ``java -jar``, Maven or Ant
   * - Best for
     - New Java projects
     - Lexers and parsers kept apart from Java code, and generated grammars
     - Comparing parser tables with yacc, and porting existing grammars

Java annotations
----------------

The grammar is written in your own Java class. Lexer patterns and grammar
rules are annotations on the methods that act on them, so the IDE checks,
completes and refactors the actions like any other code, and symbol values
arrive as typed method parameters instead of ``$1`` placeholders. This is the
recommended format for new projects. The main drawback is that backslashes
in patterns must be doubled, because Java string escapes apply first.

See :doc:`java-annotations`.

For the same approach in other languages, see :ref:`cpp-csharp`.

XML
---

An ``.xcc`` file holds the tokens, the lexer, the parser and any extra code
in one XML document, described by a DTD (CookCC does not validate files
against it). Actions are snippets of
Java code. This format exposes every lexer and parser option, and it is easy
for other tools to generate or read.

See :doc:`xml`.

Yacc
----

CookCC can read traditional yacc / bison grammar files, with a few
:ref:`differences <yacc-differences>`. Yacc files have no lexer section, so
the lexer has to come from somewhere else. This format is mainly there to
compare CookCC's parser tables with yacc's, and to bring an existing grammar
to CookCC; :doc:`../output/xcc` can then convert it to ``.xcc``. Full yacc or
bison compatibility is not a goal.

See :doc:`yacc`.
