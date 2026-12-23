Java
====

Java is CookCC's default output language (``-lang java``). CookCC writes the
lexer and the parser into one class that contains everything it needs: the
generated code does not depend on any library at run time, except
``cookcc-rt`` for grammars that use the :doc:`extended grammar operators
<../parser/extended-grammar>`.

The generated file contains only ASCII characters: CookCC writes every other
character, in the code from the grammar as well, as a Java unicode escape
(``\u00e9`` for ``é``). The file therefore compiles the same whatever source
encoding ``javac`` uses.

Options
-------

.. list-table::
   :header-rows: 1
   :widths: 30 70

   * - Option
     - Description
   * - ``-d <directory>``
     - Output directory. The default is the current directory. The file is
       written to the package subdirectory, which is created if needed.
   * - ``-class <name>``
     - Fully qualified name of the generated class. The default is
       ``Lexer``. A name that Java does not allow is an error.
   * - ``-public``
     - Make the class ``public``. By default it has package scope.
   * - ``-abstract``
     - Make the class ``abstract``. This also turns off the generated
       ``main ()``. (Since 0.3.)
   * - ``-extend <class>``
     - Make the generated class extend the given class.
   * - ``-generics``
     - Use generics in the generated code.
   * - ``-nogenerated``
     - Do not mark the generated classes with a ``Generated`` annotation;
       see `Code coverage`_. (Since 1.0.0.)

``-debug`` adds tracing code to the generated lexer and parser. The options
that apply to every language are listed in :doc:`../reference/options`.

When the grammar comes from :doc:`Java annotations
<../grammars/java-annotations>`, the class name, package and scope come
from your source code, and options are passed as ``-A`` options to ``javac``;
see :doc:`../build/javac`.

.. _java-code-locations:

Code locations
--------------

Code from ``<code name="...">`` elements in XML input (and the code sections
of yacc input) is placed in the generated class as follows. Code without a
name is ``default``.

.. code-block:: java

   /* code name="fileheader" */
   package foo;

   /**
    * code name="classheader"
    */
   public class Bar
   {
       public int yyLex ()
       {
           // code name="lexerprolog"

           // ... pattern actions ...
       }

       public int yyParse ()
       {
           // code name="parserprolog"

           // ... production actions ...
       }

       // code name="default"
   }

``lexerprolog`` and ``parserprolog`` are the places for local variables used
by the lexer and parser actions. The `Java template
<https://github.com/coconut2015/cookcc/blob/master/cookcc-core/src/main/resources/templates/java/class.ftl>`__
shows the details.

.. _java-code-coverage:

Code coverage
-------------

.. versionadded:: 1.0.0

CookCC marks the generated class and each of its nested classes with a
``CLASS``-retention annotation named ``Generated``. Code coverage tools such
as JaCoCo (0.8.2 and later) skip classes and methods whose annotations have
``Generated`` in their simple name, so generated lexers and parsers do not
count against your coverage.

For grammars read from ``.xcc`` or yacc files, the generated class declares
its own nested ``Generated`` annotation, so it still needs no library:

.. code-block:: java

   @Lexer.Generated
   class Lexer
   {
       @interface Generated
       {
       }

       @Lexer.Generated
       private final static class YYLexerTables
       {
           // ...
       }
   }

For grammars written with Java annotations, the generated class uses
``@org.yuanheng.cookcc.Generated`` from the CookCC jar, which is already on
the compile class path. Because of its ``CLASS`` retention, it is not needed
at run time.

To keep generated code in coverage reports, pass ``-nogenerated`` on the
command line (``<option name="-nogenerated"/>`` in Ant and Maven), or
``-Anogenerated`` to the annotation processor.

.. _java-names:

Names in the generated class
----------------------------

.. versionchanged:: 1.0.0

Names that start with ``yy``, ``YY``, ``_yy``, ``m_yy`` or ``s_yy`` are reserved for the
generated code. Do not use them for names of your own, so that they cannot clash.
Overriding a generated method, such as ``yyWrap ()``, is fine. The prefixes are:

- ``yy``: methods, and the local variables of ``yyLex ()`` and ``yyParse ()``
- ``m_yy``: fields
- ``s_yy``: static tables
- ``YY``: nested classes

Fields that were already in 0.4.3 keep their old prefix, ``_yy``, so that existing
grammars still compile. Two of them are for the actions of ``.xcc`` files:

- ``_yyValue``: the value of the current token. A lexer action sets it before it
  returns the token.
- ``_yyLength``: the length of the current token, the same as ``yyLength ()``. Only
  read it.

The other fields are internal and can change. Use the methods where there is one,
such as ``yyClearError ()`` instead of ``_yyInError = false``.

Each token and lexer state becomes a constant of the generated class. Do not call one
``System``, ``Math``, ``Integer`` or ``Charset``: the constant hides the Java class of that
name, which the generated code can need, and then ``javac`` reports ``int cannot be
dereferenced``. The same goes for a field of your own with such a name. Java names are
case-sensitive, so ``INTEGER`` is fine.

Lexer
-----

Input
~~~~~

Call ``setInput (InputStream)`` before ``yyLex ()`` or ``yyParse ()``. The
lexer reads bytes; for 16-bit characters, see :ref:`java-unicode`.

.. _java-buffer-size:

Buffer size
~~~~~~~~~~~

The input buffer starts at 4096 characters and grows by 50% (at least one
character) whenever a single match does not fit. For inputs with very long matches, call
``setBufferSize (n)`` with the size of the input to avoid repeated growth.
For many short inputs, such as strings already in memory, a buffer of the
length of the input plus one avoids allocating 4096 characters for each one;
see :ref:`faq-in-memory`.

.. _java-eob:

End-of-buffer marker
~~~~~~~~~~~~~~~~~~~~

With ``-eob on``, the buffer array holds two elements more than the buffer
size. The lexer keeps a ``\0`` right after the last character read to mark
the end of the buffer (EOB), so the scanning loop does not test for the end of
the buffer on each character. In the DFA, ``\0`` leads to an end-of-buffer
state that accepts, so the lexer only checks when it matches that state: at
the end of the buffer it reads more input, and at a ``\0`` that is part of the
input it goes on matching. Patterns can still match ``\0`` like any other
character.

Whether this is faster depends on the table format. For the ``compressed``
table, where each transition costs more, it saves about 17% of the scanning
time on ASCII text in Java. For ``ecs`` and ``full`` it makes no measurable
difference, so the default ``-eob auto`` uses it for ``compressed`` only. Use
``-eob on`` or ``-eob off`` to choose. The trade-off may differ for lexers
generated in other languages.

.. versionadded:: 1.0.0
   The end-of-buffer marker and the ``-eob`` option.

.. _java-yywrap:

yywrap
~~~~~~

At the end of the input the lexer normally matches ``<<EOF>>``. To be told
first, set ``yywrap="true"`` on ``<lexer>`` and define:

.. code-block:: java

   protected boolean yyWrap () throws IOException
   {
       // for example: setInput (nextFile ()); return false;
       return true;
   }

Return ``true`` when there is no more input, and ``false`` after switching to
a new input to continue reading from it.

.. _java-input-stack:

Input stack
~~~~~~~~~~~

To read from another input for a while, such as a file named in an
``#include``, call ``yyPushInput (InputStream)``. ``yyPopInput ()`` returns to
the previous input, and ``yyInputStackSize ()`` tells how many inputs are
saved. With the ``position`` option, inputs can have names; see
:ref:`lexer-positions`.

Switching inputs does not change whether ``^`` matches at the next token, so
after ``#include file`` on a line of its own, ``^`` does not match at the start
of ``file``. The action that switches decides:

.. code-block:: java

   yyPushInput (new FileInputStream (name));
   setBOL (true);      // ^ matches at the start of the included file

After ``yyPopInput ()``, ``^`` depends on the last token of the included
file in the same way. To choose, call ``setBOL (false)`` after it, in
``yyWrap ()`` or in the ``<<EOF>>`` action, if the rest of the old line follows,
or ``setBOL (true)`` if the old input goes on at a new line. A call in
``yyWrap ()`` is for the first token of the old input, also when the end of the
file is reached while the lexer looks past its last token. When a token goes on
from the end of the included file into the old input, it is for the token after
that one. ``setBOL ()`` is only
generated if a pattern uses ``^`` or ``bol`` is on.

See the `push input test
<https://github.com/coconut2015/cookcc/blob/master/tests/java/lexer/pushinput/pushinput.xcc>`__.

.. _java-unicode:

Unicode
~~~~~~~

With the ``unicode`` option, CookCC generates tables for Java ``char``\ s
and the lexer reads characters instead of bytes. Deciding how the input is
encoded is left to you; :doc:`../reference/encoding-detection` lists some
approaches. Pass a ``Reader`` for the right charset to ``setInput (Reader)``.
When no input is set, the lexer reads ``System.in`` as UTF-8, and the
generated ``main`` opens the file named on its command line as UTF-8,
whatever the platform's default charset is. :ref:`lexer-unicode` describes how
patterns match characters above ``\uffff``.

A byte order mark at the start of the input is not skipped: Java's UTF-8
decoder keeps it, so the lexer sees the character ``\ufeff``. Remove it from
the input stream before decoding, for example with `BOMInputStream
<https://commons.apache.org/proper/commons-io/apidocs/org/apache/commons/io/input/BOMInputStream.html>`__
from Apache Commons IO, and decode the rest with the charset that the mark
names. This is done once, at no cost to the lexer; a rule such as ``^\ufeff``
would not do, since ``^`` matches at the start of every line, not just the
start of the input:

.. code-block:: java

   BOMInputStream in = BOMInputStream.builder ()
       .setInputStream (new FileInputStream (fileName))
       .setByteOrderMarks (ByteOrderMark.UTF_8, ByteOrderMark.UTF_16BE,
                           ByteOrderMark.UTF_16LE)
       .get ();
   String charset = in.getBOMCharsetName ();   // null without a mark
   lexer.setInput (new InputStreamReader (in,
                   charset == null ? "UTF-8" : charset));

.. _java-performance:

Performance
-----------

The generated lexer and parser are designed to start fast: the DFA tables are
stored compactly and unpacked quickly when the class loads. Word count tests
on large files (5 MB to 22 MB) showed that the ``ecs`` table is about as fast
as the ``full`` table in Java, so ``ecs`` is a good default.

The table below compares word counters on a 5 MB text file, based on flex's
``fastwc`` examples (five versions, each tuned a little more than the last).
MinGW ``wc`` and the flex scanners (full tables) are C, while the CookCC
(``ecs`` table) and JFlex (``ecs`` table) scanners are Java. Lower is better.

.. list-table::
   :header-rows: 1
   :stub-columns: 1

   * - Version
     - 1
     - 2
     - 3
     - 4
     - 5
   * - MinGW wc
     - 12.9
     - 12.9
     - 12.9
     - 12.9
     - 12.9
   * - Flex
     - 15.7
     - 15.5
     - 15.0
     - 15.0
     - 15.1
   * - CookCC
     - 51.2
     - 46.2
     - 42.9
     - 41.7
     - 46.3
   * - JFlex
     - 74.0
     - 75.9
     - 74.1
     - 77.3
     - 74.9

The file is too small to show the differences between flex's five versions,
but the CookCC times follow the expected pattern: versions 1 to 4 improve
step by step, and version 5 introduces :ref:`backing up <lexer-backup>` and
is slower.

JFlex was slower mainly because of its slow start-up: its table unpacking is
inefficient, so table size has a large effect on its performance. It also
has no place for local variables in the scanning loop, so all variables must
be instance fields, and it has no ``yyLength`` variable, only a ``yylength ()``
method.

These measurements were made years ago with older versions of each tool and
of Java.
