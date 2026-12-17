Input Encoding Detection
========================

A :ref:`Unicode lexer <java-unicode>` reads characters, so the bytes of the
input have to be decoded first, and CookCC does not detect the input encoding
for you. Detecting an encoding is mostly guesswork, but these sources of
information help:

- A `byte order mark (BOM) <https://en.wikipedia.org/wiki/Byte_order_mark>`__
  at the start of the input is the most reliable sign. The lexer does not skip
  it; :ref:`java-unicode` shows how to remove it from the input stream.
- XML documents can declare their `encoding
  <https://www.w3.org/TR/xml/#charencoding>`__.
- HTML has an `encoding sniffing algorithm
  <https://html.spec.whatwg.org/multipage/parsing.html#encoding-sniffing-algorithm>`__.

Java libraries
--------------

- `juniversalchardet <https://github.com/albfernandez/juniversalchardet>`__
- `ICU4J <https://unicode-org.github.io/icu/userguide/conversion/detection.html>`__
- `Apache Tika <https://tika.apache.org/>`__, which combines several
  detectors.
