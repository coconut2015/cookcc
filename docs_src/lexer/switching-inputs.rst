Switching Inputs
================

A lexer can read more than one input, such as a file and the files that it includes, or
a text that arrives in chunks. This page shows where to switch, and what to avoid. The
methods are described in :ref:`java-yywrap` and :ref:`java-input-stack`.

Where to switch
---------------

First decide whether a token can start in one input and end in the next one:

.. list-table::
   :header-rows: 1
   :widths: 34 33 33

   * - What you read
     - Where to switch
     - ``xy``, then ``cd``, with ``[a-z]+``
   * - One text in several chunks
     - ``yyWrap ()``
     - One token, ``xycd``
   * - Separate texts, such as files
     - The ``<<EOF>>`` action
     - Two tokens, ``xy`` and ``cd``
   * - A file that another one includes
     - ``yyPushInput ()`` in the action of the include line, and ``yyPopInput ()`` in the
       ``<<EOF>>`` action
     - Two tokens

.. admonition:: Coming from flex

   In flex, a token always ends with its input, and ``yywrap ()`` is called after the
   action of the last token. In CookCC, ``yyWrap ()`` is called while the last token can
   still go on, so before its action. To get the behavior of flex, switch in the
   ``<<EOF>>`` action.

One text in chunks
------------------

``yyWrap ()`` gives the lexer the next chunk. A token can go on in it:

.. code-block:: java

   protected boolean yyWrap () throws IOException
   {
       byte[] chunk = nextChunk ();
       if (chunk == null)
       {
           return true;        // no more input
       }
       setInput (new ByteArrayInputStream (chunk));
       return false;           // go on with the new input
   }

In an ``.xcc`` file, also set ``yywrap="true"`` on ``<lexer>``. An empty chunk is fine: the
lexer calls ``yyWrap ()`` again.

Often you do not need ``yyWrap ()`` for this: an ``InputStream`` or ``Reader`` whose
``read ()`` waits for the next chunk does the same, for example that of a socket. With the
``unicode`` option, use one ``Reader`` for all chunks. With a new one for each chunk, a
character whose bytes are in two chunks is not decoded correctly. One input for all chunks
also keeps the :ref:`positions <lexer-positions>` going: each ``setInput ()`` starts again
at line 1, column 1. Only ``getLineNumber ()`` goes on counting.

Separate files
--------------

Switch in the ``<<EOF>>`` action, and return ``0`` after the last file. In an ``.xcc`` file:

.. code-block:: xml

   <rule>
      <pattern><![CDATA[<<EOF>>]]></pattern>
      <action>
         if (!hasNextFile ())
         {
             return 0;
         }
         setInput (nextFile ());
         setBOL (true);
      </action>
   </rule>

The action does not return after a switch, so the lexer goes on with the new file.

``setBOL (true)`` makes ``^`` match at the start of the new file, also if the last line of
the file before has no ``\n``. Leave it out if no pattern uses ``^``.

.. _lexer-included-files:

Included files
--------------

The action of the include line pushes the file, and the ``<<EOF>>`` action goes back:

.. code-block:: xml

   <rule>
      <pattern><![CDATA[^"#include "[^\r\n]+\r?\n?]]></pattern>
      <action>
         String name = yyText ().substring (9).trim ();
         yyPushInput (new FileInputStream (name));
         setBOL (true);
      </action>
   </rule>
   <rule>
      <pattern><![CDATA[<<EOF>>]]></pattern>
      <action>
         if (yyInputStackSize () == 0)
         {
             return 0;
         }
         getInput ().close ();
         yyPopInput ();
         setBOL (true);
      </action>
   </rule>

The pattern takes the end of the line too, so the old file goes on at the start of a line.
If your pattern leaves the rest of the line, call ``setBOL (false)`` after
``yyPopInput ()``.

If a state other than ``INITIAL`` can be active at the end of a file, such as one for
comments, its ``<<EOF>>`` rule has to deal with that too; see :ref:`lexer-states`.
``yyPushInput ()`` and ``yyPopInput ()`` do not change the state. If the old file has to go
on in the state that it was in, call ``yyPushLexerState (INITIAL)`` with ``yyPushInput ()``,
and ``yyPopLexerState ()`` with ``yyPopInput ()``. Each other ``yyPushLexerState ()`` in the
included file then needs its own ``yyPopLexerState ()``. Otherwise the wrong state comes back at
the end of the file.

With annotations
~~~~~~~~~~~~~~~~

Two things are different in a grammar written with annotations:

- The generated ``yyWrap ()`` calls ``yyPopInput ()`` itself if there is a saved input. A
  token can then go on in the old file. Override it, so that the ``<<EOF>>`` method is
  called.
- A method that returns an ``int`` always returns from ``yyLex ()``. To go on after a
  switch, return the next token with ``yyLex ()``.

.. code-block:: java

   @Lex (pattern = "^\"#include \"[^\\r\\n]+\\r?\\n?")
   protected void include () throws IOException
   {
       String name = yyText ().substring (9).trim ();
       yyPushInput (new FileInputStream (name));
       setBOL (true);
   }

   @Lex (pattern = "<<EOF>>")
   protected int endOfFile () throws IOException
   {
       if (yyInputStackSize () == 0)
       {
           return 0;
       }
       getInput ().close ();
       yyPopInput ();
       setBOL (true);
       return yyLex ();
   }

   @Override
   protected boolean yyWrap ()
   {
       return true;
   }

.. _lexer-yywrap-rules:

What ``yyWrap ()`` can do
-------------------------

The lexer can call ``yyWrap ()`` in the middle of a token, before the action of that token
has run. This is what lets a token go on in the next chunk, but it also means that a call
in ``yyWrap ()`` can affect a token that is only half matched. So keep it simple.

Supported in one call of ``yyWrap ()``:

- Switch the input once, with ``setInput ()`` or ``yyPopInput ()``, and return ``false``.
- After the switch, call ``begin ()`` or ``setBOL ()`` if the first token of the new input
  needs it. A token that has already started keeps its state. If its action calls
  ``begin ()`` too, that call comes later and wins. The rest of the old text can also be
  matched in the new state, if the lexer looked past the end of the token.
- Return ``true`` without a switch if there is no more input.

Not supported in ``yyWrap ()``, although some of it may work:

- ``yyPushInput ()``. Call it in an action.
- ``yyResetBuffer ()`` and ``reset ()``. They drop the text of a token whose action has not
  run yet.
- More than one switch in the same call.
- Returning ``true`` after a switch.
- Depending on what the action of the last token does, such as a variable that it sets.

If you need any of these, switch in the ``<<EOF>>`` action. No token is half matched there,
and the actions of all tokens before it have run. The exception is ``reset ()`` in a lexer
with a parser: it also clears the stack of the parser, so do not call it before
``yyParse ()`` has returned.

Lexers with a parser
--------------------

Switch inputs in lexer actions, not in parser actions. The parser often has to read the
next token before it runs the action of a rule. That token then still comes from the old
input. After ``setInput ()``, more tokens can come from it, since the lexer first matches
the text that it has already read into its buffer.

Check your lexer
----------------

Most mistakes only show at the end of an input. Test these cases:

- A file that ends without ``\n``, in the middle of a word, and one that ends with ``\n``
- An empty file
- An include line that is the last line of its file, with and without ``\n``
- A file that ends inside a comment or a string
- For chunks, a token that is split between two of them

The examples on this page come from these tests: `chunks and separate files
<https://github.com/coconut2015/cookcc/tree/master/tests/java/lexer/yywrap>`__, `included
files <https://github.com/coconut2015/cookcc/tree/master/tests/java/lexer/pushinput>`__ and
`included files with annotations
<https://github.com/coconut2015/cookcc/tree/master/tests/javaap/include>`__.
