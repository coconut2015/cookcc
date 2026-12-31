XML (``.xcc``)
==============

An ``.xcc`` file is an XML document that contains a lexer, a parser, or both,
along with the token declarations and any extra code for the generated class.
The format is described by a DTD, `cookcc.dtd
<https://github.com/coconut2015/cookcc/blob/master/cookcc-core/src/main/resources/cookcc.dtd>`__.
CookCC does not validate files against it, but XML editors that understand DTDs
(such as the one in IntelliJ IDEA) can check the file and suggest tags and
attributes as you type.

Generate Java code from an ``.xcc`` file on the :doc:`command line
<../build/command-line>`, or with the :doc:`Maven plugin <../build/maven>`
or the :doc:`Ant task <../build/ant>`:

.. code-block:: bash

   java -jar cookcc-1.0.0.jar -class org.example.Calc -d src Calc.xcc

The `test cases <https://github.com/coconut2015/cookcc/tree/master/tests/java>`__
contain many examples.

Character encoding
------------------

CookCC reads an ``.xcc`` file in the encoding that its XML declaration
(``<?xml version="1.0" encoding="..."?>``) or its byte order mark names, and
in UTF-8 if it has neither, as the XML standard says. The platform's default
encoding plays no part, so a file gives the same result on every machine.
Characters that the file's encoding cannot hold can be written as character
references, such as ``&#x3b1;``.

Comments and entities
---------------------

XML comments can be anywhere between and inside the tags, and are left out. To comment
out a part of an action, you can use them or the comments of Java. In a ``CDATA`` section,
``<!-- -->`` is not a comment but part of the text.

Entities that the file declares are replaced by their text:

.. code-block:: xml

   <!DOCTYPE cookcc [
       <!ENTITY digits "[0-9]+">
   ]>
   <cookcc>
       <lexer>
           <rule>
               <pattern>&digits;\.&digits;</pattern>
               <action>// a number</action>
           </rule>
       </lexer>
   </cookcc>

For patterns, a ``<shortcut>`` is usually better. An entity whose text is
in another file (``SYSTEM`` or ``PUBLIC``) is an error.

File structure
--------------

.. code-block:: xml

   <?xml version="1.0" encoding="UTF-8"?>
   <!DOCTYPE cookcc PUBLIC "-//CookCC//1.0"
       "https://raw.githubusercontent.com/coconut2015/cookcc/master/cookcc-core/src/main/resources/cookcc.dtd">
   <cookcc unicode="false">
       <tokens>VARIABLE INTEGER WHILE IF PRINT</tokens>
       <tokens type="nonassoc">IFX</tokens>
       <tokens type="nonassoc">ELSE</tokens>
       <tokens type="left"><![CDATA[GE LE EQ NE '>' '<']]></tokens>
       <tokens type="left">'+' '-'</tokens>
       <tokens type="left">'*' '/'</tokens>
       <tokens type="nonassoc">UMINUS</tokens>

       <lexer>
           <!-- lexer section -->
       </lexer>

       <parser start="program">
           <!-- parser section -->
       </parser>

       <code name="default"><![CDATA[
           // Extra members of the generated class.
       ]]></code>
   </cookcc>

Either ``<lexer>`` or ``<parser>`` can be left out, to generate only a parser
or only a lexer. Code that contains ``<``, ``>`` or ``&`` is easiest to write
inside ``<![CDATA[ ... ]]>``.

Top-level elements
------------------

``<cookcc>``
~~~~~~~~~~~~

The document root.

.. list-table::
   :header-rows: 1
   :widths: 20 15 65

   * - Attribute
     - Default
     - Description
   * - ``unicode``
     - ``false``
     - Generate a lexer for 16-bit characters instead of bytes.
   * - ``utf8``
     - ``false``
     - Match characters in the bytes of UTF-8 text. Only for ``-lang xtx``. See
       :ref:`lexer-utf8`. (Since 1.0.)
   * - ``main``
     - ``true``
     - Generate a small ``main ()`` method that runs the lexer or parser on
       the file named by the first argument. The ``-abstract`` option always
       turns it off.

``<tokens>``
~~~~~~~~~~~~

A list of token names separated by white space. Single-character tokens are
written in quotes, such as ``'+'``. The character can be an escape, such as
``'\n'``, ``'\''``, ``'\\'``, ``'\x41'`` or ``'\u0041'``.

Tokens in one ``<tokens>`` element share a precedence level, and each later
``<tokens>`` element has a higher precedence than the ones before it. The
``type`` attribute sets the associativity: ``left``, ``right`` or
``nonassoc`` (the default). The first ``<tokens>`` element has no precedence
unless its type is ``left`` or ``right``, so it is the place for plain tokens.

A string after a token is its :ref:`readable name <parser-token-names>`, which
syntax error messages show instead of the token:

.. code-block:: xml

   <tokens>INTEGER "number" VARIABLE "variable name" WHILE</tokens>
   <tokens type="left"><![CDATA[LE "'<='" GE "'>='"]]></tokens>

In the string, write ``\"`` for a double quote and ``\\`` for a backslash.

.. versionadded:: 1.0
   Readable names. Earlier versions reject them.

``<code>``
~~~~~~~~~~

A piece of code copied into the generated class. There can be several, each
with a unique ``name`` (``default`` if not given), anywhere directly under
``<cookcc>``. Where each name is placed depends on the output language; for
Java see :ref:`java-code-locations`.

Lexer
-----

.. code-block:: xml

   <lexer table="ecs">
       <shortcut name="nonws">[^ \t\r\n]</shortcut>
       <shortcut name="word">{nonws}+</shortcut>

       <rule>
           <pattern>{word}</pattern>
           <action>++wordCount;</action>
       </rule>

       <state name="INITIAL,COMMENT">
           <rule>
               <pattern>.|\n</pattern>
               <action>// ignore</action>
           </rule>
           <rule>
               <pattern><![CDATA[<<EOF>>]]></pattern>
               <action>return 0;  // exit the lexer</action>
           </rule>
       </state>
   </lexer>

``<lexer>``
~~~~~~~~~~~

Contains the shortcuts and rules of the lexer. All attributes are optional.

.. list-table::
   :header-rows: 1
   :widths: 20 15 65

   * - Attribute
     - Default
     - Description
   * - ``table``
     - ``ecs``
     - Table format: ``full``, ``ecs`` or ``compressed``. The
       ``-lexertable`` option overrides it. Java code for a Unicode lexer
       cannot use ``full``. See :doc:`../reference/table-formats`.
   * - ``linemode``
     - ``false``
     - Match one line at a time; see :ref:`lexer-line-mode`.
   * - ``position``
     - ``false``
     - Track the line, column and offset of each token and grammar symbol; see
       :ref:`lexer-positions` and :ref:`parser-positions`.
   * - ``bol``
     - ``false``
     - Track the beginning-of-line state even when no pattern uses ``^``.
   * - ``warnbackup``
     - ``false``
     - Warn about states that need backing up; see :doc:`../lexer/warnings`.
   * - ``yywrap``
     - ``false``
     - Call ``yyWrap ()`` at the end of each input; see :ref:`java-yywrap`.

``<shortcut>``
~~~~~~~~~~~~~~

Names a pattern that other patterns can use as ``{name}``. In the example
above, ``{word}`` expands to ``({nonws})+``, which expands to
``([^ \t\r\n])+``. Shortcuts must come first, directly inside ``<lexer>``.

``<state>``
~~~~~~~~~~~

Groups rules that belong to the lexer states listed in ``name``, separated by
commas. Rules outside any ``<state>`` belong to ``INITIAL``, the state that
the lexer starts in. In generated Java code, each state is a constant, so its
name must be a valid Java name that is not also the name of a token. See
:ref:`lexer-states`.

``<rule>``
~~~~~~~~~~

One or more ``<pattern>`` elements, optionally followed by an ``<action>``.
Without an action, the matched text is skipped and the lexer goes on, which
suits white space and comments. *New in 1.0:* earlier versions required the
action. The optional ``state`` attribute adds the rule to more states, separated by
commas, on top of those of an enclosing ``<state>``.

When a rule has several patterns, the action code is copied for each of them
in the generated code (because some patterns may need beginning-of-line
handling and others not). To avoid the copies, combine the patterns into one
with ``|``.

``<pattern>``
~~~~~~~~~~~~~

A regular expression; see :doc:`../lexer/patterns`.

For backward compatibility, all white space in the element is part of the pattern, also at
the start and at the end: ``<pattern> a </pattern>`` matches a space, an ``a`` and another
space. Existing grammars may depend on this, but new ones should not. To make spaces easy to
see, and to keep an XML editor from changing them, write them in quotes, such as ``"  "``,
or as ``[ ]{2}``. Do not put a pattern on a line of its own, since it then only matches
together with the new lines and the indentation around it.

.. list-table::
   :header-rows: 1
   :widths: 20 15 65

   * - Attribute
     - Default
     - Description
   * - ``bol``
     - ``false``
     - Match only at the beginning of a line, like a leading ``^``.
   * - ``nocase``
     - ``false``
     - Match case-insensitively. Case folding follows Unicode: a letter matches every
       character with the same upper and lower case forms, as in Java's
       ``Pattern.UNICODE_CASE``. For example, ``k`` also matches the Kelvin
       sign U+212A, and ``[é]`` also matches ``É``. ``ß`` does not match ``ss``; see
       :ref:`lexer-unicode-support`.

``<action>``
~~~~~~~~~~~~

The code to run when a pattern matches. ``return`` a token to send it to the
parser. Use ``yyText ()`` and ``yyLength ()`` for the matched text, and
``begin (STATE)`` to switch states (see :ref:`lexer-states`).

In a large lexer, CookCC puts the actions into several methods; see :ref:`java-large-lexers`.

.. _xcc-ids:

Ids
~~~

*New in 1.0.* ``<tokens>``, ``<shortcut>``, ``<rule>``, ``<pattern>``,
``<type>``, ``<grammar>`` and ``<rhs>`` take an optional ``id`` attribute.
CookCC does not use it for Java; it is for tools that write a ``.xcc`` file
and read the tables back with :doc:`-lang xtx <../output/xtx>`, to find their
own code for each case and rule. A pattern without an id gets its rule's id,
and an ``<rhs>`` without one gets its ``<grammar>``'s id. Ids need not be
unique.

Parser
------

.. code-block:: xml

   <parser start="program">
       <type format="((Node){0})">stmt expr stmt_list</type>
       <type format="((String){0})">VARIABLE</type>
       <type format="((Integer){0})">INTEGER</type>

       <grammar rule="program">
           <rhs>function</rhs>
           <action>return 0;</action>
       </grammar>
       <grammar rule="function">
           <rhs>function stmt</rhs>
           <action>interpret ($2);</action>
           <rhs></rhs>
       </grammar>
       <grammar rule="stmt">
           <rhs>';'</rhs>
           <action>$$ = new SemiColonNode ();</action>

           <rhs>expr ';'</rhs>
           <action>$$ = $1;</action>

           <rhs>VARIABLE '=' expr ';'</rhs>
           <action>$$ = new AssignNode ($1, $3);</action>

           <rhs precedence="IFX">IF '(' expr ')' stmt</rhs>
           <action>$$ = new IfNode ($3, $5, null);</action>

           <rhs>IF '(' expr ')' stmt ELSE stmt</rhs>
           <action>$$ = new IfNode ($3, $5, $7);</action>
       </grammar>
   </parser>

``<parser>``
~~~~~~~~~~~~

Contains the grammar. All attributes are optional.

.. list-table::
   :header-rows: 1
   :widths: 20 15 65

   * - Attribute
     - Default
     - Description
   * - ``start``
     - First rule
     - The start symbol.
   * - ``table``
     - ``ecs``
     - Table format: ``ecs`` or ``compressed``. The ``-parsertable`` option
       overrides it.
   * - ``defaultreduce``
     - ``false``
     - Same as the ``-defaultreduce`` option; see :ref:`parser-default-reduce`.
   * - ``recovery``
     - ``true``
     - Generate error recovery code. With ``false``, the parser stops at the
       first syntax error. See :doc:`../parser/error-recovery`.
   * - ``parseerror``
     - ``true``
     - Generate the default ``yyParseError ()`` method, which prints an error
       message. Set it to ``false`` when you write your own. See
       :doc:`../parser/error-recovery`.

.. _xml-ignore:

``<ignore>``
~~~~~~~~~~~~

Optional, and must come first inside ``<parser>``. ``list`` names tokens that
the parser skips, such as white space and comments. Tokens also named in
``capture`` are skipped but kept with the next token that is not ignored, where
an action can read them with ``getCapturedTerminals (n)`` for the symbol at
position ``n`` of the rule. A token in the list cannot be used in a rule.

.. code-block:: xml

   <ignore list="SPACE COMMENT" capture="COMMENT"/>

``<type>``
~~~~~~~~~~

Says how to cast the values of the listed symbols when they are used as
``$1``, ``$2``, and so on. ``{0}`` in ``format`` stands for the value. In the
example above, ``$1`` becomes ``((Node)$1)`` when symbol 1 is a ``stmt``,
``expr`` or ``stmt_list``. The format is not applied to ``$$``.

Each listed symbol must be a token, a character such as ``'+'``, or a rule;
any other name is an error. A symbol can be listed in several ``<type>``
elements with the same ``format``, but two different formats for one symbol
are an error.

``<grammar>``
~~~~~~~~~~~~~

All productions of the non-terminal named in ``rule``, as ``<rhs>``
elements, each optionally followed by an ``<action>``.

``<rhs>``
~~~~~~~~~

The symbols of one production, separated by spaces; an empty ``<rhs>`` is an
empty production. The :doc:`extended grammar operators
<../parser/extended-grammar>` can be used here. The ``precedence`` attribute
gives the production the precedence of a token, like yacc's ``%prec``.

``<action>``
~~~~~~~~~~~~

The code to run when the production before it is reduced. ``$$`` is the value
of the left-hand side, and ``$1``, ``$2``, ... are the values of the
right-hand side symbols, counting from 1. Returning an ``int`` ends the parse with that value.

In a large grammar, CookCC puts the actions into several methods; see :ref:`java-large-parsers`.
