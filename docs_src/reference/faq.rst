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

The lexer copies the text into its own buffer in blocks. For large text, this is a
small part of the work.

For many short strings, a large part of the time goes into allocating the buffer, which
starts at 4096 characters, for every new lexer. Set the buffer size to the length
of the input plus one before calling ``setInput``:

.. code-block:: java

   lexer.setBufferSize (text.length () + 1);
   lexer.setInput (new StringReader (text));

These are the times of a Unicode lexer (``ecs`` table, JDK 8, middle of three runs):

.. list-table::
   :header-rows: 1

   * - Buffer
     - 64 MB of text
     - A string of 20 characters
     - A string of 100 characters
   * - Default
     - 227 ms
     - 1.4 µs
     - 1.8 µs
   * - ``setBufferSize (length + 1)``
     - 257 ms
     - 0.8 µs
     - 1.1 µs

See also :ref:`java-buffer-size`.

.. _faq-direct-input:

Why is there no ``setInput (String)`` or ``setInput (char[])``?
---------------------------------------------------------------

The generated lexer is written for streams: it reads the input in blocks, and
moves the text that it still needs when it reads more. A text that is already in
memory is complete, so it needs none of this: a lexer could match it where it is,
without a buffer. CookCC does not generate such a lexer, so the text has to be
passed as a stream, as shown above.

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
times, only when the actions read no text at all. The Unicode tables are
larger, though: 109 KB instead of 81 KB with ``ecs``, and 61 KB instead of
12 KB with ``compressed``.

See :ref:`lexer-unicode` for how patterns match characters above ``￿``.

How do I handle a byte order mark?
----------------------------------

The lexer does not skip it: Java's UTF-8 decoder keeps it, so a Unicode lexer
sees the character ``\ufeff``. Remove it from the input stream before
decoding, for example with `BOMInputStream
<https://commons.apache.org/proper/commons-io/apidocs/org/apache/commons/io/input/BOMInputStream.html>`__
from Apache Commons IO, and decode the rest with the charset that the mark
names:

.. code-block:: java

   BOMInputStream in = BOMInputStream.builder ()
       .setInputStream (new FileInputStream (fileName))
       .setByteOrderMarks (ByteOrderMark.UTF_8, ByteOrderMark.UTF_16BE,
                           ByteOrderMark.UTF_16LE)
       .get ();
   String charset = in.getBOMCharsetName ();   // null without a mark
   lexer.setInput (new InputStreamReader (in,
                   charset == null ? "UTF-8" : charset));

This is done once, at no cost to the lexer. A rule such as ``^\ufeff`` would
not do, since ``^`` matches at the start of every line. See also
:ref:`java-unicode`.
