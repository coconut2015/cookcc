Pattern Syntax
==============

CookCC patterns follow the `flex pattern syntax
<https://westes.github.io/flex/manual/Patterns.html>`__ closely. The main
addition is that literal strings can be written with single quotes as well
as double quotes.

In Java annotations, every backslash must be doubled (``"\\n"``), because
Java processes string escapes first.

The test cases for `NFA construction
<https://github.com/coconut2015/cookcc/tree/master/tests/java/lexer/nfa>`__ and
`character classes
<https://github.com/coconut2015/cookcc/tree/master/tests/java/lexer/ccl>`__
have many examples.

Patterns
--------

.. list-table::
   :header-rows: 1
   :widths: 20 80

   * - Pattern
     - Matches
   * - ``x``
     - The character ``x``.
   * - ``.``
     - Any character except ``\n``.
   * - ``[xyz]``
     - A character class: ``x``, ``y`` or ``z``.
   * - ``[abj-oZ]``
     - A character class with a range: ``a``, ``b``, any letter from ``j``
       through ``o``, or ``Z``.
   * - ``[+-]`` or ``[-+]``
     - A character class with a literal ``-``, which must be the first or the
       last character. ``\-`` works in any position.
   * - ``[^A-Z]``
     - A negated character class: any character except an uppercase letter.
   * - ``[^A-Z\n]``
     - Any character except an uppercase letter or a newline.
   * - ``r*``
     - Zero or more ``r``, where ``r`` is any pattern.
   * - ``r+``
     - One or more ``r``.
   * - ``r?``
     - Zero or one ``r`` (an optional ``r``).
   * - ``r{2,5}``
     - Two to five ``r``.
   * - ``r{2,}``
     - Two or more ``r``.
   * - ``r{4}``
     - Exactly four ``r``.
   * - ``{name}``
     - The shortcut named ``name``.
   * - ``"[xyz]"``
     - The literal string ``[xyz]``.
   * - ``'[xyz]'``
     - The literal string ``[xyz]``. (Since 0.3.1.)
   * - ``\x``
     - An escape sequence; see `Escape sequences`_.
   * - ``(r)``
     - ``r``; parentheses group patterns.
   * - ``(?<name>r)``
     - ``r``, as a named group. ``yyText ("name")`` returns the text it
       matched. See :ref:`lexer-named-groups`. (Since 1.0.)
   * - ``(?:r)``
     - The same as ``(r)``. (Since 1.0.)
   * - ``(?i:r)``, ``(?s:r)``
     - ``r``, with flags that apply only to ``r``; see `Flags`_. (Since 1.0.)
   * - ``(?# text)``
     - A comment, which is ignored. It ends at the first ``)``. (Since 1.0.)
   * - ``rs``
     - ``r`` followed by ``s``.
   * - ``r|s``
     - Either ``r`` or ``s``.
   * - ``r/s``
     - ``r``, but only when followed by ``s``; ``s`` is not consumed. Either
       ``r`` or ``s`` must have a fixed length. See
       :ref:`lexer-trailing-context`.
   * - ``^r``
     - ``r`` at the beginning of a line or of the input.
   * - ``r$``
     - ``r`` at the end of a line, not including the ``\n``. ``\r`` is not
       treated as part of the line ending.
   * - ``<<EOF>>``
     - The end of the input. If the pattern is only ``<<EOF>>``,
       ``yyText ()`` returns ``null``.

Flags
-----

.. versionadded:: 1.0

``(?i:r)`` turns a flag on for ``r``, and ``(?-i:r)`` turns it off. Like in
flex, flags can be combined: ``(?is:r)`` turns on both, and ``(?i-s:r)`` turns
on ``i`` and turns off ``s``.

.. list-table::
   :header-rows: 1
   :widths: 10 90

   * - Flag
     - Meaning
   * - ``i``
     - Ignore case. For example, ``0(?i:x[0-9a-f]+)`` matches ``0x1F`` and
       ``0X1f``. The ``nocase`` attribute of a pattern does the same for the
       whole pattern, and ``(?-i:r)`` turns it off for a part.
   * - ``s``
     - ``.`` also matches ``\n``.

The flags of a group also apply to the groups and the shortcuts inside it.

The flag ``x`` of flex is not supported. Neither are the lookahead, lookbehind
and other ``(?`` groups of Perl-style regular expressions; CookCC reports an
error that names them. Instead of a lookahead at the end of a pattern, use
:ref:`trailing context <lexer-trailing-context>`.

Escape sequences
----------------

.. list-table::
   :header-rows: 1
   :widths: 20 80

   * - Escape
     - Character
   * - ``\a``
     - Bell (``\007``). (Since 1.0; before, the letter ``a``.)
   * - ``\b``
     - Backspace.
   * - ``\e``
     - Escape (``\033``).
   * - ``\f``
     - Form feed.
   * - ``\n``
     - Line feed.
   * - ``\r``
     - Carriage return.
   * - ``\t``
     - Tab.
   * - ``\v``
     - Vertical tab (``\013``). (Since 1.0; before, the letter ``v``.)
   * - ``\s``
     - Space.
   * - ``\\``
     - Backslash.
   * - ``\"``
     - Double quote.
   * - ``\'``
     - Single quote.
   * - ``\0``
     - The character with code 0.
   * - ``\123``
     - The character with octal code ``123`` (up to 3 digits).
   * - ``\x2a``
     - The character with hexadecimal code ``2a`` (up to 2 digits).
   * - ``\u002a``
     - The Unicode character with hexadecimal code ``002a`` (exactly 4
       digits).
   * - ``\u{1f600}``
     - The Unicode character with hexadecimal code ``1f600`` (1 to 6
       digits). (Since 1.0.)

``\B``, ``\E``, ``\F``, ``\N``, ``\R``, ``\S`` and ``\T`` are the same as
their lower case forms. An octal escape ends at the first character that is
not an octal digit, and a ``\x`` escape at the first that is not a hexadecimal
digit, so ``\x4g`` is ``\x04`` followed by ``g``. ``\8``, ``\9``, ``\x`` without a digit
and ``\u`` without four digits are errors.

A backslash before any other character means that character itself, without
its special meaning. For example, ``\*`` matches ``*``.

In a byte lexer, a character above ``\xff`` is an error. See :ref:`lexer-unicode`
for the characters above ``\uffff``.

POSIX character classes
-----------------------

These can be used inside a character class, as in ``[[:digit:]_]``.

.. list-table::
   :header-rows: 1
   :widths: 25 75

   * - Class
     - Same as
   * - ``[:alnum:]``
     - ``[a-zA-Z0-9]``
   * - ``[:alpha:]``
     - ``[a-zA-Z]``
   * - ``[:blank:]``
     - ``[ \t]``
   * - ``[:cntrl:]``
     - ``[\x00-\x1f\x7f]``
   * - ``[:digit:]``
     - ``[0-9]``
   * - ``[:graph:]``
     - ``[[:alnum:][:punct:]]``
   * - ``[:lower:]``
     - ``[a-z]``
   * - ``[:print:]``
     - ``[[:graph:] ]``
   * - ``[:punct:]``
     - ``[!"#$%&'()*+,-./:;<=>?@[\\\]^_`{|}~]``
   * - ``[:space:]``
     - ``[ \t\n\x0b\f\r]``
   * - ``[:upper:]``
     - ``[A-Z]``
   * - ``[:xdigit:]``
     - ``[a-fA-F0-9]``
   * - ``[:word:]``
     - ``[a-zA-Z0-9_]``. Not part of POSIX. (Since 0.4.)

For example, ``[[:alnum:]]``, ``[[:alpha:][:digit:]]``, ``[[:alpha:]0-9]``
and ``[a-zA-Z0-9]`` are all the same class.

Character class operations
--------------------------

.. list-table::
   :header-rows: 1
   :widths: 15 35 50

   * - Operator
     - Meaning
     - Example
   * - ``{+}``
     - Union of two classes.
     - ``[A-Z]{+}[a-z]`` is ``[A-Za-z]``.
   * - ``{-}``
     - The first class without the characters of the second.
     - ``[A-Za-z]{-}[a-z]`` is ``[A-Z]``. ``[a-z]{-}[aeiou]`` is the
       lowercase consonants.
   * - ``^``
     - Negation.
     - ``[[:^alpha:]]`` is ``[^[:alpha:]]``, which is
       ``[\0-\xff]{-}[a-zA-Z]``.

Tips for small and fast lexers
------------------------------

- Prefer character classes to alternatives of single characters: ``[ab]``
  rather than ``(a|b)``. Each distinct character set can add a column to the
  ``ecs`` and ``compressed`` tables, which matters when there are many
  states. (Since 0.4, CookCC turns simple cases like ``(a|b)`` into ``[ab]``
  itself.)
- Many keyword patterns such as ``"while"`` and ``"continue"`` can make the
  DFA much larger. Consider matching a general identifier pattern and looking
  the keywords up in a hash table (or a `perfect hash
  <https://en.wikipedia.org/wiki/Perfect_hash_function>`__) instead.
- Patterns that avoid :ref:`backing up <lexer-backup>` make the lexer faster,
  at the cost of more DFA states.
