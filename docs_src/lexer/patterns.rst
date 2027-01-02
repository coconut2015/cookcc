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
   * - ``[\[\]]``
     - A character class with the literal characters ``[`` and ``]``. Both need a
       backslash in a class, also where flex takes them without one: ``[`` in any
       position, and ``]`` as the first character.
   * - ``[^A-Z]``
     - A negated character class: any character except an uppercase letter.
   * - ``[^A-Z\n]``
     - Any character except an uppercase letter or ``\n``.
   * - ``\d``
     - A digit. See `Character class escapes`_ for this and the next ones.
   * - ``\s``
     - A white space character.
   * - ``\w``
     - A word character: a letter, a digit or ``_``.
   * - ``\D``, ``\S``, ``\W``
     - Any character that ``\d``, ``\s`` or ``\w`` does not match.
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
     - ``r``, but only when followed by ``s``; ``s`` is not consumed. See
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
       whole pattern, and ``(?-i:r)`` turns it off for a part. A negated
       class matches neither case: ``(?i:[^a])`` does not match ``a`` or ``A``.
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

An octal escape ends at the first character that is
not an octal digit, and a ``\x`` escape at the first that is not a hexadecimal
digit, so ``\x4g`` is ``\x04`` followed by ``g``. ``\8``, ``\9``, ``\x`` without a digit
and ``\u`` without four digits are errors.

A backslash before any other letter is an error, except for the character
classes below. Before any other character, it means that character itself,
without its special meaning. For example, ``\*`` matches ``*``.

In a byte lexer, a character above ``\xff`` is an error. See :ref:`lexer-unicode`
for the characters above U+FFFF.

Character class escapes
-----------------------

These escapes are character classes. They also work inside ``[]``, as in
``[\w-]``, but not in quotes, where only single characters are possible.

.. list-table::
   :header-rows: 1
   :widths: 20 80

   * - Escape
     - Same as
   * - ``\d``
     - ``[0-9]``. (Since 1.0.)
   * - ``\s``
     - ``[ \t\n\v\f\r]``, any white space. (Since 1.0; before, only the space.)
   * - ``\w``
     - ``[a-zA-Z0-9_]``. (Since 1.0.)
   * - ``\D``, ``\S``, ``\W``
     - ``[^\d]``, ``[^\s]``, ``[^\w]``: any other character. ``\D`` and ``\W``
       match ``\n`` too. (Since 1.0.)

They hold ASCII characters only, in Unicode lexers too, as in Java's regular
expressions. With ``nocase``, ``\w`` in a Unicode lexer also has the characters that
match an ASCII letter, such as the Kelvin sign U+212A for ``k``.

For example, ``\d+`` matches a number, ``\s+`` any white space between tokens, new
lines included, and ``"<"[^\s>]+">"`` a tag without white space. For white space
within a line, use ``[ \t]+``. In a Java annotation, the backslash is doubled:
``"\\d+"``.

.. _lexer-escape-differences:

Differences from other regular expressions
------------------------------------------

These escapes mean something else, or nothing, in flex or in the regular
expressions of languages such as Java, C# and Perl. Where those languages
differ, the table says which one it is about. The escapes of flex, ``\a``,
``\b``, ``\f``, ``\n``, ``\r``, ``\t``, ``\v``, ``\123`` and ``\x2a``, are the same in
CookCC. In flex, a backslash before any other letter is that letter.

.. list-table::
   :header-rows: 1
   :widths: 14 30 16 22 18

   * - Escape
     - Regular expressions
     - flex
     - CookCC 1.0
     - CookCC before 1.0
   * - ``\s``
     - White space
     - ``s``
     - White space
     - Space only
   * - ``\S``
     - Not white space
     - ``S``
     - Not white space
     - Space
   * - ``\d``, ``\w``
     - Digit, word character
     - ``d``, ``w``
     - Digit, word character
     - ``d``, ``w``
   * - ``\D``, ``\W``
     - The opposite
     - ``D``, ``W``
     - The opposite
     - ``D``, ``W``
   * - ``\b``
     - Word boundary
     - Backspace
     - Backspace
     - Backspace
   * - ``\1``
     - The text of group 1
     - Octal code
     - Octal code
     - Octal code
   * - ``\v``
     - Vertical tab; any vertical white space in Java and Perl
     - Vertical tab
     - Vertical tab
     - ``v``
   * - ``\h``
     - Horizontal white space (Java, Perl)
     - ``h``
     - Error; use ``[ \t]``
     - ``h``
   * - ``\R``
     - Any line ending (Java, Perl)
     - ``R``
     - Error; use ``\r?\n``
     - Carriage return
   * - ``\N``
     - Not a line feed (Perl)
     - ``N``
     - Error; use ``[^\n]``
     - Line feed
   * - ``\p{L}``
     - A Unicode property
     - ``p``, then ``{L}``
     - Error
     - ``p``, then ``{L}``
   * - ``\A``, ``\z``, ``\G``
     - Start, end, last match
     - The letter
     - Error; ``^`` and ``<<EOF>>`` are similar to the first two
     - The letter
   * - ``\B``, ``\E``, ``\F``, ``\T``
     - ``\B`` is not a word boundary; the others vary
     - The letter
     - Error; use the lower case form
     - The same as the lower case form

.. versionchanged:: 1.0
   ``\s`` matches any white space, not only the space, and ``\d``, ``\w``, ``\D``,
   ``\S`` and ``\W`` are classes as well. To match only a space, write a space, or
   ``" "`` where it has to be easy to see. Other letters without a meaning are errors
   instead of the letter itself, and so are the upper case forms of the escapes.

   When upgrading, look for ``\s`` in patterns: if it can now match a ``\n``, tokens
   can span lines. In quotes, ``\s`` is an error, so CookCC finds those itself.

POSIX character classes
-----------------------

These can be used inside a character class, as in ``[[:digit:]_]``.
``[:^name:]`` is the opposite class; see `Character class operations`_.

The first twelve are the character classes of POSIX regular expressions
(`POSIX.1-2024, 9.3.5 RE Bracket Expression
<https://pubs.opengroup.org/onlinepubs/9799919799/basedefs/V1_chap09.html#tag_09_03_05>`__).
Their characters are those of the POSIX locale (`7.3.1.1 LC_CTYPE Category in
the POSIX Locale
<https://pubs.opengroup.org/onlinepubs/9799919799/basedefs/V1_chap07.html>`__),
which is also what the C function in the third column tests in the C locale.
flex has the same twelve. ``[:ascii:]`` and ``[:word:]`` are
CookCC's own and do not work in flex.

.. list-table::
   :header-rows: 1
   :widths: 15 45 15 10 15

   * - Class
     - Same as
     - C function
     - flex
     - Standard
   * - ``[:alnum:]``
     - ``[a-zA-Z0-9]``
     - ``isalnum``
     - Yes
     - POSIX
   * - ``[:alpha:]``
     - ``[a-zA-Z]``
     - ``isalpha``
     - Yes
     - POSIX
   * - ``[:blank:]``
     - ``[ \t]``
     - ``isblank``
     - Yes
     - POSIX
   * - ``[:cntrl:]``
     - ``[\x00-\x1f\x7f]``
     - ``iscntrl``
     - Yes
     - POSIX
   * - ``[:digit:]``
     - ``[0-9]``
     - ``isdigit``
     - Yes
     - POSIX
   * - ``[:graph:]``
     - ``[[:alnum:][:punct:]]``, ``[\x21-\x7e]``
     - ``isgraph``
     - Yes
     - POSIX
   * - ``[:lower:]``
     - ``[a-z]``
     - ``islower``
     - Yes
     - POSIX
   * - ``[:print:]``
     - ``[[:graph:] ]``, ``[\x20-\x7e]``
     - ``isprint``
     - Yes
     - POSIX
   * - ``[:punct:]``
     - ``[!"#$%&'()*+,-./:;<=>?@\[\\\]^_`{|}~]``
     - ``ispunct``
     - Yes
     - POSIX
   * - ``[:space:]``
     - ``[ \t\n\x0b\f\r]``
     - ``isspace``
     - Yes
     - POSIX
   * - ``[:upper:]``
     - ``[A-Z]``
     - ``isupper``
     - Yes
     - POSIX
   * - ``[:xdigit:]``
     - ``[a-fA-F0-9]``
     - ``isxdigit``
     - Yes
     - POSIX
   * - ``[:ascii:]``
     - ``[\x00-\x7f]``
     - ``isascii``
     - No
     - CookCC
   * - ``[:word:]``
     - ``[a-zA-Z0-9_]``. (Since 0.4.)
     -
     - No
     - CookCC; the same as ``\w``

The classes hold ASCII characters only, in Unicode lexers too: ``[:alpha:]``
does not match ``é``. Add such characters yourself, as in ``[[:alpha:]é]``. With
``nocase``, a class in a Unicode lexer also has the characters that match one of its
letters, such as the Kelvin sign U+212A for ``k``.

.. versionchanged:: 1.0
   ``[:print:]`` includes the space, as in POSIX; before, it was the same as
   ``[:graph:]``. ``[:cntrl:]`` and ``[:ascii:]`` hold every character listed
   above; before, they held only a few of them. ``[:^name:]`` matches ``\n`` unless
   the class ``name`` has it; before, it never did.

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
     - ``[[:^alpha:]]`` is ``[^[:alpha:]]``, every character except ``a`` to ``z``
       and ``A`` to ``Z``.

.. _lexer-state-limit:

Size limit
----------

A lexer can have at most 65536 states, the states of all its patterns and lexer
states together, since the tables store each state number in 16 bits. Above that,
CookCC stops with an error on the largest of the patterns that the last state was
made for, which is usually the one that needs so many states:

.. code-block:: text

   Error on line 12: pattern: a{500}{500}, the lexer has more than 65536 states, and
   this is the largest pattern in the last state.  Use simpler patterns, for example
   with smaller repeat counts.

A repeat count copies its pattern: ``a{70000}`` needs about 70000 states, and
nested counts multiply, so ``a{500}{500}`` needs 250000. To accept long runs, use
``a+`` and check the length of ``yyText ()`` in the action. A short pattern can
also need many states when the lexer must remember several characters at once:
``[ab]*a[ab]{15}`` needs one state for each of the 2\ :sup:`16` ways that the last
16 characters can end the pattern.

To find those states, CookCC first builds an NFA from the copies, and the patterns
of a lexer can have at most a million NFA states together. That is far more than
real lexers need, and a lexer that needs more would also need more than 65536
states. The limit stops patterns such as ``a{1000}{1000}{1000}`` in about a
second, before they use up the memory:

.. code-block:: text

   Error on line 12: pattern: a{1000}{1000}{1000}, the lexer needs more than 1000000
   NFA states with this pattern.  Use simpler patterns, for example with smaller
   repeat counts.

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
