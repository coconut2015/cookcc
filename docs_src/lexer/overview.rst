Lexer Overview
==============

The lexer (scanner) splits its input into tokens. It is described by a list
of rules, each a :doc:`pattern <patterns>` with an action, and CookCC turns
the rules into a minimized DFA. The lexer works the way flex does, so flex
experience carries over. A few escapes in patterns differ; see
:ref:`lexer-escape-differences`. ``yyWrap ()`` is called earlier than in flex; see
:doc:`switching-inputs`.

How matching works
------------------

- The lexer always takes the **longest** match.
- When several rules match the same longest text, the rule that comes
  **first** wins. List keywords such as ``while`` before a general identifier
  pattern such as ``[a-z]+``.
- When a rule's action returns a value, ``yyLex ()`` returns it (usually a
  token for the parser). When the action does not return, the lexer goes on
  to the next match.
- Input that no rule matches is copied to standard output. To handle it
  yourself, add a catch-all rule such as ``.|\n`` at the end; CookCC
  :doc:`warns <warnings>` about states that do not cover every character.

.. _lexer-states:

States
------

Each rule belongs to one or more lexer *states* (flex calls them start
conditions), and only the rules of the current state are active. The lexer
starts in ``INITIAL``. States are useful for parts of the input with their
own syntax, such as comments and string literals.

In an action, switch states with:

``begin (STATE)``
   Make ``STATE`` the current state. The generated class has a constant
   for each state; ``begin ("STATE")`` takes the name instead.
``yyPushLexerState (STATE)``
   Save the current state on a stack and switch to ``STATE``.
``yyPopLexerState ()``
   Return to the state saved by the last ``yyPushLexerState``.

Every state should handle ``<<EOF>>``, in case the input ends in the middle
of, say, a comment. If a state does not, the lexer exits with the value
``0`` at the end of the input.

Actions
-------

These methods of the generated class are available in lexer actions:

.. list-table::
   :header-rows: 1
   :widths: 35 65

   * - Method
     - Description
   * - ``yyText ()``
     - The matched text. ``null`` for a match of ``<<EOF>>`` alone.
   * - ``yyText ("name")``
     - The text matched by the named group ``name``; see
       :ref:`lexer-named-groups`.
   * - ``yyLength ()``
     - The length of the matched text.
   * - ``yyLess (n)``
     - Keep the first ``n`` characters of the match and put the rest back
       into the input. ``yyLength ()`` is ``n`` then. With ``yyLess (0)``, change
       the state too, or the lexer loops forever. Call it before
       ``setInput ()``, ``yyPushInput ()`` and ``yyPopInput ()``.
   * - ``setBOL (bol)``
     - Choose whether ``^`` matches at the next token. It is only generated if
       a pattern uses ``^`` or ``bol`` is on.
   * - ``begin (state)``, ``yyPushLexerState (state)``, ``yyPopLexerState ()``
     - Change the lexer state; see `States`_.
   * - ``yyPushInput (stream)``, ``yyPopInput ()``, ``yyInputStackSize ()``
     - Switch to another input and back; see :doc:`switching-inputs`.
   * - ``yyLine ()``, ``yyColumn ()``, ``yyOffset ()``
     - Where the token starts, with the ``position`` option; see
       :ref:`lexer-positions`.
   * - ``yyWrap ()``
     - Called at the end of each input, always in annotation grammars and with
       ``yywrap="true"`` in XML; see :doc:`switching-inputs`.
   * - ``getLineNumber ()``
     - The line of the token, only in `Line mode`_.
   * - ``echo ()``
     - Write the matched text to standard output.

Beginning and end of line
-------------------------

``^r`` matches ``r`` only at the beginning of a line (or the start of the
first input). It has this meaning only at the start of the pattern; anywhere
else, ``^`` is a character. Switching to another input, with
``yyPushInput ()``, ``yyPopInput ()`` or ``setInput ()``, does not change
whether ``^`` matches next: it depends on the last token before the switch. To
match ``^`` at the start of an included file, call ``setBOL (true)`` after
``yyPushInput ()``; see :ref:`java-input-stack`.

``r$`` matches ``r`` only just before a ``\n``. ``^`` makes the DFA slightly
larger and the lexer slightly slower. ``$`` does not treat ``\r`` as part of
the line ending, so on files with DOS (CRLF) line endings, match an optional
``\r`` yourself, for example ``r\r?$``.

.. _lexer-line-mode:

Line mode
---------

.. versionadded:: 0.4

In line mode, a ``\n`` ends the current match right away, as if the input
ended there. The lexer never reads beyond the end of the current line before
it has matched everything on that line, so it does not block waiting for the
next line. This makes line mode suitable for interactive input.

Patterns that span lines cannot match in line mode, and CookCC warns about
them. Line mode costs one extra comparison per character, which rarely
matters for interactive input. Turn it on with ``linemode="true"`` on
``<lexer>`` (XML) or ``@CookCCOption (lineMode = true)`` (annotations).

In line mode, ``getLineNumber ()`` returns the line of the current token,
starting from ``1``. A ``\n`` belongs to the line that it ends.

.. versionchanged:: 1.0
   In earlier versions, a token ending in ``\n`` does not increase the line
   number, and ``^`` does not match after it, if its action returns. Call
   ``setBOL (true)`` in such an action to make ``^`` work there. The lines that
   ``yyResetBuffer ()`` drops do not count either.

.. _lexer-positions:

Positions
---------

.. versionadded:: 1.0

The lexer can keep track of where each token is in the input, for error
messages, syntax trees and editors. Turn it on with ``position="true"`` on
``<lexer>`` (XML) or ``@CookCCOption (position = true)`` (annotations). It is
off by default, since it costs time for each token: in a benchmark with actions
that do nothing, scanning took about 30% longer with the ``ecs`` and ``full``
tables, and about 10% longer with ``compressed``.

.. list-table::
   :header-rows: 1
   :widths: 35 65

   * - Method
     - Description
   * - ``yyLine ()``, ``yyColumn ()``
     - The line and column of the first character of the token. Both start
       at ``1``.
   * - ``yyOffset ()``
     - The number of bytes before the token in its input (characters in a
       Unicode lexer).
   * - ``yyEndLine ()``, ``yyEndColumn ()``, ``yyEndOffset ()``
     - The position right after the last character of the token.
   * - ``yyInputName ()``
     - The name of the input that the token is from, or ``null``.

For example, an error message with the position of an unexpected character:

.. code-block:: java

   throw new IOException ("line " + yyLine () + ", column " + yyColumn () +
                          ": unexpected character " + yyText ());

- A column is one byte, or one ``char`` in a Unicode lexer. A tab is
  one column.
- Only ``\n`` ends a line. In a file with DOS line endings, the ``\r`` is the
  last column of its line.
- Characters that trailing context or ``yyLess (n)`` gives back are not part of
  the token, so call ``yyLess (n)`` before the methods for the end.
- The position is still available after ``yyLex ()`` returns, until the next
  call.

Each input has its own positions, starting from line ``1``. To tell the inputs
apart, name them with ``setInput (stream, name)`` and
``yyPushInput (stream, name)``. ``yyPopInput ()`` goes back to the name and
position of the previous input. The position of the current token stays the same
when its action calls one of these or ``yyResetBuffer ()``.
``getLineNumber ()``, which is part of `Line mode`_, counts the lines of all
inputs together instead.

A parser also keeps the position of each grammar symbol; see
:ref:`parser-positions`.

.. _lexer-trailing-context:

Trailing context
----------------

``r/s`` matches ``r`` only when it is followed by ``s``, without consuming
``s``. The lexer matches all of ``rs`` and then gives ``s`` back, so it has to
find where ``r`` ends in the matched text:

- When ``r`` or ``s`` has a fixed length, as in ``abc/x*z`` or ``a.*b/xyz``, it
  is that distance from the start or the end of the match.
- Since 1.0, neither part needs a fixed length. The lexer then reads the
  matched text with two small DFAs, one for ``r`` forward and one for ``s``
  backward, and ``r`` ends at the end of the longest ``r`` whose rest matches
  ``s``. This takes a little time each time such a pattern matches, but costs
  nothing for the other patterns.

For example, ``zx*/xy*`` on ``zxxxyy`` matches ``zxx`` and gives back
``xyy``. In flex, this is "dangerous trailing context", which can give the
wrong split.

Because ``/`` is the trailing context operator, match a literal slash with
``[/]``, ``\/`` or ``"/"``.

.. _lexer-named-groups:

Named groups
------------

.. versionadded:: 1.0

``(?<name>r)`` matches the same text as ``r``, and lets the action read that
part of the match with ``yyText ("name")``. Java, JavaScript, .NET and Perl
use the same syntax. For example, this rule reads the digits of an escape
such as ``\x2a``, without the ``\x``:

.. code-block:: java

   @Lex (pattern = "'\\\\x'(?<hex>[a-fA-F0-9]{1,2})", token = "CHAR")
   protected Character parseHex ()
   {
       return (char)Integer.parseInt (yyText ("hex"), 16);
   }

In XML grammars, write ``<`` as ``&lt;`` or put the pattern in a CDATA
section.

A name is a letter followed by letters and digits. The patterns of one rule
can use the same name in different places, so that they can share an action.
If the pattern that matched has no group with the name, ``yyText ("name")``
throws an ``IllegalArgumentException``. A later ``yyLess ()`` does not move
the groups.

A DFA only finds where the whole match ends, so CookCC works out how to find
the groups when it generates the lexer. This limits where they can be used:

- Each end of a group must be in a place that CookCC can find:

  - At a fixed distance from the start or the end of the match. In
    ``"#"(?<n>[0-9]+)";"``, there is exactly one character on each side of the
    group.
  - Where a character comes that cannot be in the text before it. In
    ``(?<key>[a-z]+)=(?<value>[0-9]+)``, ``key`` ends at the first ``=``,
    because ``[a-z]+`` cannot contain one. ``yyText ("key")`` searches for it
    in the matched text. ``value`` starts right after the ``=``.

  ``(?<name>[a-z]+)(?<id>[a-z0-9]+)`` does not work, because a letter can be in
  either group. ``(?<key>.+)=(?<value>.+)`` does not work either, because there
  can be more than one ``=``. Use ``[^=\n]+`` for the key instead.

  The search compares ``char``\ s, so it cannot tell characters above U+FFFF
  apart if their surrogate pairs start with the same half.
- A group cannot be inside ``|``, ``*``, ``+``, ``?`` or ``{n}``, or in the
  trailing context. It can contain any of the operators except trailing
  context, and it can contain other groups.

CookCC reports an error for a group that it cannot support. For those cases,
use :ref:`lexer states <lexer-states>` to match the parts as separate tokens,
or match the text again in the action with ``java.util.regex.Pattern``.

.. _lexer-unicode:

Unicode
-------

By default the lexer reads bytes. Set ``unicode="true"`` on ``<cookcc>``
(XML), ``@CookCCOption (unicode = true)`` (annotations) or the ``-unicode``
option to read Java ``char``\ s instead. This is also the way to match UTF-8
text: Java decodes the input, and the patterns match characters. See also
:doc:`../reference/encoding-detection`.

A character above U+FFFF, such as an emoji, is two ``char``\ s in Java, a
surrogate pair. Since 1.0, patterns match it as one character:

- ``.``, ``[^a]`` and ``[[:^digit:]]`` match all of it. So do ranges, such as
  ``[\u{1f600}-\u{1f64f}]``, and ``nocase``.
- ``\u{1f600}``, the character itself and the pair ``\ud83d\ude00`` mean the
  same, except that a pair of escapes inside ``[]`` is two separate halves.
- In trailing context, ``r`` or ``s`` has a fixed length if it has a fixed number
  of characters, as in ``a./x+``.
- ``yyLength ()``, ``yyLess (n)``, columns and offsets still count ``char``\ s, like
  the methods of ``String``.

Half of a surrogate pair is not a character, so ``.`` and ``[^a]`` do not match
one that is on its own. Java never creates one when it decodes UTF-8. To handle
them anyway, add a rule with the pattern ``[\ud800-\udfff]``; otherwise the
default rule prints them. Patterns that spell out the halves, such as
``[\ud800-\udbff][\udc00-\udfff]``, still work.

.. _lexer-utf8:

UTF-8 bytes
-----------

(Since 1.0.) With ``utf8="true"`` on ``<cookcc>`` or the ``-utf8`` option, the
lexer reads the bytes of UTF-8 text, but the patterns still match characters.
This is only for :doc:`../output/xtx`, for languages that keep text as UTF-8.
Java text is UTF-16, so Java code uses ``unicode`` instead. The two cannot be used
together.

A UTF-8 lexer matches the same text as a Unicode lexer:

- ``.``, classes, negated classes and ``nocase`` work on whole characters. ``.``
  matches ``é`` (2 bytes), ``中`` (3 bytes) and an emoji (4 bytes).
- ``\xe9`` is the character ``é``, not a byte.
- ``nocase`` can match a character with a different number of bytes. For example,
  ``k`` also matches the Kelvin sign U+212A, which has 3 bytes.

These are different:

- Half of a surrogate pair is not a character in UTF-8, so ``\ud800`` or
  ``[\ud800-\udfff]`` is an error. A pair such as ``\ud83d\ude00`` is one
  character, as usual. A range over the halves, such as ``[\u0000-\uffff]``,
  leaves them out.
- No pattern matches a byte that is not part of a character, such as ``C3`` before
  a space, or ``C0 80``, which is a form that UTF-8 does not allow. The default
  rule takes these bytes one at a time.
- A named group is found by the first byte that can follow the text before it.
  Two different letters can start with the same byte, so CookCC reports an
  error for some groups that work in a Unicode lexer.
- The lexer nearly always needs :ref:`backup <lexer-backup>`, because a character can
  be cut off after its second byte. ``warnbackup`` does not warn about this.

A class with many separate ranges, such as all letters of Unicode, makes the
tables large, and they can be too large for the ``compressed`` format. A class with
everything outside ASCII, ``[\x80-\u{10ffff}]``, stays small. The action can then
check the characters.

.. _lexer-unicode-support:

What Unicode support covers
---------------------------

Unicode and UTF-8 lexers support:

- Every character from U+0000 to U+10FFFF, in text, classes, ranges and negated
  classes. Half of a surrogate pair is not a character; see above for what each kind
  of lexer does with it.
- ``nocase`` and ``(?i:r)`` for the letters of all scripts, not only ASCII.

``nocase`` compares one character with one character. Two characters match
if they become the same character when each is changed to upper case and then to lower
case. One character never matches two or more, even where Unicode has such a rule:

.. list-table::
   :header-rows: 1
   :widths: 30 35 35

   * - Pattern with ``nocase``
     - Matches
     - Does not match
   * - ``ß``
     - ``ß``, ``ẞ`` (U+1E9E)
     - ``ss``, ``SS``
   * - ``ss``
     - ``ss``, ``SS``, ``sS``, and with ``ſ`` (U+017F) for an ``s``
     - ``ß``, ``ẞ``
   * - ``ﬁ`` (U+FB01, one character)
     - ``ﬁ``
     - ``fi``, ``FI``
   * - ``σ``
     - ``σ``, ``Σ``, ``ς``
     -
   * - ``i``
     - ``i``, ``I``, ``İ`` (U+0130), ``ı`` (U+0131)
     - ``i`` and U+0307 (a dot above) as one letter; it matches only the ``i``

Few patterns need more. Write both forms in those that do: ``stra(ß|ss)e`` with
``nocase`` matches ``Straße``, ``STRAẞE`` and ``STRASSE``.

These are not supported:

- **Equivalent forms.** ``é`` can be one character (U+00E9) or an ``e`` followed by
  U+0301. They look the same, but a pattern matches only the form that it is
  written in, and ``.`` matches one character, not a letter with its accents.
  Write both forms, or convert the input with ``java.text.Normalizer`` first and
  write the patterns in the form that it gives.
- **Rules of one language.** ``nocase`` is the same everywhere. ``i`` and ``I`` match
  each other in Turkish text too.
- **Unicode properties**, such as ``\p{L}``. The named classes, such as
  ``[:alpha:]``, have only ASCII characters, and with ``nocase`` also the characters
  that match one of them, such as the Kelvin sign U+212A for ``k``. Write the
  ranges, or match a larger class and check the text in the action, for example with ``Character.isLetter``.

The case forms come from the Java version that runs CookCC, not from the one that
runs the lexer. Java 8 has those of Unicode 6.2, so ``nocase`` does not know letters
that got a second case later, such as Georgian: ``ა`` (U+10D0) got the
capital ``Ა`` (U+1C90) in Unicode 11. Generate the lexer with a newer Java if you need them. A newer Java
does not change the rest of this section: ``ß`` does not match ``ss`` with any version.

Not supported
-------------

These flex features are not implemented:

.. list-table::
   :header-rows: 1
   :widths: 30 70

   * - Feature
     - Description
   * - ``yymore``
     - Keep the current text and append the next match to it.
   * - ``REJECT``
     - Reject the current match and go on to the next best rule.
