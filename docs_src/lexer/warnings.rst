Lexer Warnings
==============

CookCC warns about the problems below in a lexer. Most sections link to test
cases that trigger the warning. ``-quiet`` turns the warnings off.

.. _lexer-backup:

Backing up
----------

The lexer has to back up when a pattern can match a long string with no
accepting state along the way: if the match fails near the end, the lexer
must go back to the last accepted position. Backing up costs a little
performance, though for Java the difference is small.

This warning is off by default. Turn it on with ``warnbackup="true"`` on
``<lexer>`` or ``@CookCCOption (warnBackup = true)``.
`Examples <https://github.com/coconut2015/cookcc/tree/master/tests/java/lexer/backup>`__.

Incomplete states
-----------------

A state is incomplete when its patterns do not cover every possible
character. CookCC then adds a default rule that copies unmatched characters
to standard output, and warns about it. To handle every character yourself,
end the state with a catch-all rule such as ``.|\n``. Keep it last, or
later rules for a single character can never match (see below). Rules that match a
longer text still win.

The warning is ``The following states do not have patterns that cover all
character sets``, followed by the names of the states.
`Examples <https://github.com/coconut2015/cookcc/tree/master/tests/java/lexer/incomplete>`__.

.. _lexer-warnings-eof:

States without an ``<<EOF>>`` rule
----------------------------------

CookCC also expects every state to handle ``<<EOF>>``, since the input can end
anywhere, for example inside a block comment. Without an ``<<EOF>>`` rule, the
default rule ends the input: the lexer returns ``0``, and the parser sees a
normal end, so a comment that is never closed goes unnoticed. CookCC warns
``The following states have no <<EOF>> rule``, followed by the names of the
states. Add an ``<<EOF>>`` rule to each state, for example one that reports an
error in a comment and returns ``0`` in ``INITIAL``. A rule can belong to
several states, so one rule can cover them all.

Patterns that can never match
-----------------------------

When two rules match the same longest text, the earlier one wins. A rule
whose every match is always taken by earlier rules can never match, and
CookCC warns about it. Usually the fix is to move the rule up.
`Examples <https://github.com/coconut2015/cookcc/tree/master/tests/java/lexer/unreachable>`__.

No text before the trailing context
-----------------------------------

.. versionadded:: 1.0

In ``r/s``, if ``r`` can match the empty string, a match can leave no text:
``a*/b+`` on ``b``, or ``.*/\n`` on an empty line. The lexer then gives
back everything it matched, and matches the same place again and again
without end. CookCC warns about such patterns. Make ``r`` match at least one
character (``a+/b+``), or put a rule first that wins at those places, such as
``b+`` in this `example
<https://github.com/coconut2015/cookcc/tree/master/tests/java/lexer/vartrail/emptyhead.xcc>`__.

.. _lexer-warnings-multiline:

Multi-line patterns in line mode
--------------------------------

In :ref:`line mode <lexer-line-mode>`, patterns that span lines cannot
match. CookCC lists each pattern that can match more text after a ``\n``,
counting its trailing context, such as ``a\nb``, ``a/\nb`` and ``[^a]a``
(``[^a]`` can be a ``\n``). A pattern that can only end with a ``\n``, such
as ``a\n`` or ``a$``, is fine. Fix this warning first: until it is fixed, the
other warnings may not be accurate.
`Examples <https://github.com/coconut2015/cookcc/tree/master/tests/java/lexer/linemode>`__.
