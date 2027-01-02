Frequently Asked Questions
==========================

.. _faq-in-memory:

How do I lex or parse text that is already in memory?
-----------------------------------------------------

Wrap it in a stream and pass that to ``setInput``:

.. code-block:: java

   // Unicode lexer: a String
   lexer.setInput (new StringReader (text));

   // byte lexer: a byte array
   lexer.setInput (new ByteArrayInputStream (bytes));

For many short strings, also set the buffer size to the length of the input plus one.
Otherwise a large part of the time goes into allocating the buffer, which starts at
4096 characters, for every new lexer:

.. code-block:: java

   lexer.setBufferSize (text.length () + 1);
   lexer.setInput (new StringReader (text));

There is no ``setInput (String)`` or ``setInput (char[])``, because the gain would be
small: nearly all of the time goes into matching the characters. The last row of this
table is a Unicode lexer that was changed to match the text in the caller's array,
without a buffer of its own (``ecs`` table, JDK 8, middle of three runs):

.. list-table::
   :header-rows: 1

   * - Input
     - 64 MB of text
     - A string of 20 characters
     - A string of 100 characters
   * - ``StringReader``, default buffer
     - 226 ms
     - 1.27 µs
     - 1.60 µs
   * - ``StringReader`` with ``setBufferSize (length + 1)``
     - 252 ms
     - 0.72 µs
     - 1.02 µs
   * - The caller's ``char[]``
     - 216 ms
     - 0.65 µs
     - 0.81 µs

A ``String`` would first have to be copied into a ``char[]``, which takes up some or
all of the gain.

See also :ref:`java-buffer-size`.

Why does ``yyParse ()`` return at once the second time?
-------------------------------------------------------

Call ``reset ()`` before you use the same object for another input; see :ref:`java-reset`.

.. _faq-utf8:

Why does a Unicode lexer decode UTF-8 instead of matching its bytes?
---------------------------------------------------------------------

Decoding the input once, in blocks, is cheaper than decoding every token. A
lexer that matches UTF-8 bytes has to decode the text of each token when an
action calls ``yyText ()``, while a lexer that reads ``char``\ s gets the
text without decoding.

On 64 MB of UTF-8 text (an SQL grammar, JDK 8, decoding included), the
Unicode lexer was as fast or up to 25% faster than a byte lexer when the
actions read the text of every token. The byte lexer was faster, up to 1.5
times, only when the actions read no text at all. The classes are only slightly
larger, as the :doc:`class sizes <../performance>` show.

See :ref:`lexer-unicode` for how patterns match characters above U+FFFF.

How do I handle a byte order mark?
----------------------------------

The lexer does not skip it. Remove it from the input stream before decoding,
since a pattern cannot do that: ``^`` matches at the start of every line, not
only at the start of the input. :ref:`java-unicode` has an example.
