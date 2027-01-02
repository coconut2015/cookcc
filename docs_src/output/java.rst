Java
====

Java is CookCC's default output language (``-lang java``). CookCC writes the
lexer and the parser into one class that contains everything it needs: the
generated code does not depend on any library at run time, except
``cookcc-rt`` for grammars that use the :doc:`extended grammar operators
<../parser/extended-grammar>`.

See :doc:`../performance` for how fast the generated lexers are.

The generated file contains only ASCII characters: CookCC writes every other
character, in the code from the grammar as well, as a Java Unicode escape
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
       see `Code coverage`_. (Since 1.0.)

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

.. _java-method-size:

The size of methods
~~~~~~~~~~~~~~~~~~~

By default, the HotSpot Java VM does not compile a method with more than 8000 bytes of
bytecode and only interprets it, which is several times slower. JDK 8, 17, 21 and 25 all
have this limit. See :ref:`performance-method-size` for measurements. ``javac`` also
rejects a method with more than 64 KB.

``javap -c -p`` shows the bytecode of each method: the number in front of its last
instruction is about its size. The option ``-XX:-DontCompileHugeMethods`` of ``java``
turns the limit of 8000 bytes off for the whole program, which also shows whether it
makes a difference.

.. _java-large-parsers:

Large parsers
^^^^^^^^^^^^^

The actions of a small grammar are in ``yyParse ()``. If they are too large for it, CookCC
puts them into private methods, ``yyActions1 ()``, ``yyActions2 ()`` and so on, each with
the actions of many rules. Those that return a value, which ends the parse, stay in
``yyParse ()`` unless there are too many of them. This works for grammars in Java
annotations, ``.xcc`` and yacc files.

.. versionchanged:: 1.0
   Before, all actions were in ``yyParse ()``.

CookCC cannot do this in two cases:

- An action that uses a local variable or class of ``parserprolog`` stays in
  ``yyParse ()``. CookCC looks for the names, and keeps an action if it is not sure. If many
  actions stay, use a field, declared in the ``default`` code, instead of the variable, or
  put the code of long actions into methods of your own.
- One long action is not divided. Put its code into methods of your own.

.. _java-large-lexers:

Large lexers
^^^^^^^^^^^^

CookCC does the same for the actions of a lexer. If they are too large for ``yyLex ()``,
they are in ``yyLexActions1 ()``, ``yyLexActions2 ()`` and so on. The number of patterns
counts, since each one has its own copy of the action, even if several patterns share it
in the grammar. With actions that call a method and return a token, which is also what the
lexer does for Java annotations, this starts at about 170 to 190 patterns. ``return``,
``break`` and ``continue`` work as before.

Again, there are exceptions:

- Actions that use a local variable or class of ``lexerprolog`` stay in ``yyLex ()``. If
  the lexer has many of them, use fields of the class instead. If ``lexerprolog`` has a
  Unicode escape, such as ``\u0061``, all actions stay there, since it can hide a name.
- One long action is not divided. Put its code into methods of your own.
- CookCC only estimates the sizes. ``javac`` writes much more bytecode than usual for a
  ``try`` with resources, so put that into methods of your own too if many actions have it.

.. _java-passed-values:

Rules that pass a value
~~~~~~~~~~~~~~~~~~~~~~~

.. versionadded:: 1.0

Many grammars have rules such as ``expr : term { $$ = $1; }``. The parser does not need to
copy the value for such a rule, since it is already in the right place on the stack. The
generated class therefore has no code for the action, only an entry in the ``s_yyPass``
table, which is faster. This is the case for each rule with one symbol

- whose action is ``$$ = $1;`` and nothing else but comments, if ``$1`` has no type
- that has no action, so its value is ``null``.

If ``$1`` has a type, or the action has a cast of its own, such as ``$$ = (Node)$1;``, the
generated class keeps the code of the action, since the cast can fail. Leave the cast out
if you do not need it. The code also stays if all rules of the grammar are like this.

The rules that CookCC adds for ``?`` and ``|`` with one symbol are handled in the same way.

In a grammar with Java annotations, the parser always calls the method of a rule, since the
method can change without generating the parser again.

.. _java-code-coverage:

Code coverage
-------------

.. versionadded:: 1.0

CookCC marks the generated class and its nested classes with an annotation named
``Generated``, so that code coverage tools such as JaCoCo (0.8.2 and later) skip
them. Generated lexers and parsers then do not count against your coverage.

The annotation is not needed at run time. For ``.xcc`` and yacc grammars, it is
declared inside the generated class, so the class still needs no library. (If the class
itself is called ``Generated``, the annotation is ``YYGenerated``.) For
grammars written with Java annotations, it is ``@org.yuanheng.cookcc.Generated`` from
the CookCC jar, which is already on the compile class path.

To keep generated code in coverage reports, pass ``-nogenerated`` on the
command line (``<option name="-nogenerated"/>`` in Ant and Maven), or
``-Anogenerated`` to the annotation processor.

.. _java-names:

Names in the generated class
----------------------------

.. versionchanged:: 1.0

Names that start with ``yy``, ``YY``, ``_yy``, ``m_yy`` or ``s_yy`` are reserved for the
generated code. Do not use them for names of your own, so that they cannot clash.
Overriding a generated method, such as ``yyWrap ()``, is fine. The prefixes are:

- ``yy``: methods, and the local variables of ``yyLex ()`` and ``yyParse ()``
- ``m_yy``: fields
- ``s_yy``: static tables
- ``YY``: nested classes

Most fields that were already in 0.4.3 keep their old prefix, ``_yy``, so that existing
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

.. _java-reset:

Several inputs, one after the other
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~

To use the same object for another input, call ``reset ()`` before the next ``yyLex ()`` or
``yyParse ()``:

.. code-block:: java

   MyParser parser = new MyParser ();
   for (File file : files)
   {
       try (InputStream in = new FileInputStream (file))
       {
           parser.reset ();
           parser.setInput (in);
           if (parser.yyParse () != 0)
           {
               System.err.println (file + " has errors");
           }
       }
   }

``reset ()`` is ``protected``. In a grammar written with annotations, call it in your class, or
override it there as ``public``:

.. code-block:: java

   @Override
   public void reset ()
   {
       super.reset ();
       m_variables.clear ();       // your own fields
   }

The code in an ``.xcc`` or ``.y`` file is in the generated class itself, which already has
``reset ()``. Add a ``public`` method with another name there that calls it, or override it in a
subclass.

**Without** ``reset ()``, the next ``yyParse ()`` goes on where the last one ended. After a
complete parse, that is at the end of the old input, so it returns at once, without reading
the new input. If the action of the start rule returns the result, it runs again. After an error
that stopped the parser, ``yyParse ()`` usually finds the same error again.

A lexer without a parser does read the new input, but some things stay as they were at the
end of the old one: the state, whether ``^`` matches, and the line that ``getLineNumber ()``
returns.

.. versionchanged:: 1.0
   A parser without a lexer has ``reset ()`` too.

``reset ()`` also works after an error or an exception. It drops the text that is in the buffer
and the saved inputs, and goes back to the state ``INITIAL``, the beginning of a line, and line 1.
It keeps the buffer size. It also keeps the current stream, which has no text for the part that
was already read, so set the new input too, before or after ``reset ()``.

Each object can be used by one thread at a time. Threads that parse at the same time need an
object each. These are small, since all objects share the tables.

To read several inputs as if they were one, such as a file and the files that it includes, see
:doc:`../lexer/switching-inputs`.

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

.. _java-eob-binary:

**For binary input, turn the marker off** with ``-eob off``. The marker is made for text:

- Binary input often has many ``\0``. When the lexer finds one while it matches a token, even
  right after the token, it matches the token a second time, more slowly.
- Binary input can have very long tokens. Each time the lexer reads more input, it matches the
  token from its start again, unless it has already found a ``\0`` in it. If the input
  returns small pieces, as a gzip stream does, the time then grows with the square of the
  length of the token: one of 1 MB took about 3 seconds with the marker and 0.02 seconds
  without it. This is also true for text with such tokens.

The tokens are the same with and without the marker.

.. versionadded:: 1.0
   The end-of-buffer marker and the ``-eob`` option.

.. _java-yywrap:

``yyWrap ()``
~~~~~~~~~~~~~

At the end of the input the lexer normally matches ``<<EOF>>``. It can call
``yyWrap ()`` first, so that you can go on with another input. In an ``.xcc``
file, set ``yywrap="true"`` on ``<lexer>`` and define the method in ``<code>``. In
a grammar written with annotations, the lexer always calls it, so override it. If you do
not, it calls ``yyPopInput ()`` as long as there is a saved input:

.. code-block:: java

   protected boolean yyWrap () throws IOException
   {
       // for example: setInput (nextFile ()); return false;
       return true;
   }

Return ``true`` when there is no more input, and ``false`` after switching to
a new input to continue reading from it. :doc:`../lexer/switching-inputs` shows when to
use it, and :ref:`what it can do <lexer-yywrap-rules>`.

If ``yyWrap ()`` calls ``begin ()``, the first token of the new input is matched in the
new state, or ``<<EOF>>`` if there is no new input. A token that began in the old
input keeps its state, also if it goes on in the new input. The lexer may have to look past a token
to see where it ends, so ``yyWrap ()`` can be called before the action of the last
token in the old input.

``setInput ()`` leaves the text of such a token in the buffer. Do not take it out of there in
``yyWrap ()``. If you do, the lexer starts again with the new text:

- With ``yyPushInput ()``, the token is matched after ``yyPopInput ()`` brings its text back,
  so the pushed input comes before it.
- With ``yyResetBuffer ()``, the text is dropped.

.. _java-input-stack:

Input stack
~~~~~~~~~~~

To read from another input for a while, such as a file named in an
``#include``, call ``yyPushInput (InputStream)``. ``yyPopInput ()`` returns to
the previous input, and ``yyInputStackSize ()`` tells how many inputs are
saved. :ref:`lexer-included-files` has a complete example. With the ``position`` option,
inputs can have names; see :ref:`lexer-positions`.

In an action, call ``yyText ()`` and ``echo ()`` before ``yyPushInput ()`` or
``yyPopInput ()``. After the switch, the text of the token is no longer there. If the
action returns a token whose text is needed later, keep it as the value of the token,
for example in an ``.xcc`` file:

.. code-block:: java

   _yyValue = yyText ();
   yyPushInput (new FileInputStream (name));
   return INCLUDE;

The parser gets it as the value of ``INCLUDE``, and without a parser, ``yyValue ()``
returns it. With annotations, the ``@Lex`` method returns the text instead.

Switching inputs does not change whether ``^`` matches at the next token, so
after ``#include file`` on a line of its own, ``^`` does not match at the start
of ``file``. The action that switches decides:

.. code-block:: java

   yyPushInput (new FileInputStream (name));
   setBOL (true);      // ^ matches at the start of the included file

In the same way, ``^`` depends on the last token of the included file after
``yyPopInput ()``. To choose, call ``setBOL ()`` after ``yyPopInput ()``, in
``yyWrap ()`` or in the ``<<EOF>>`` action:

- ``setBOL (false)`` if the rest of the old line follows
- ``setBOL (true)`` if the old input goes on at a new line

A call in ``yyWrap ()`` applies to the first token of the old input. If a token
starts in the included file and ends in the old input, it applies to the token
after that one.

``setBOL ()`` is only generated if a pattern uses ``^`` or ``bol`` is on.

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
patterns match characters above U+FFFF.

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
