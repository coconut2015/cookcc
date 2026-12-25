Lexer Warnings
==============

CookCC warns about four kinds of problems in a lexer. Each section below
links to test cases that trigger the warning.

.. _lexer-backup:

Backing up
----------

The lexer has to back up when a pattern can match a long string with no
accepting state along the way: if the match fails near the end, the lexer
must go back to the last accepted position. Backing up costs a little
performance, though for Java the difference is small.

This warning is off by default. Turn it on with ``warnbackup="true"`` on
``<lexer>`` or ``@CookCCOption (warnBackup = true)``.
`Examples <https://github.com/coconut2015/cookcc/tree/v0.4.3/tests/java/lexer/backup>`__.

Incomplete states
-----------------

A state is incomplete when its patterns do not cover every possible
character. CookCC then adds a default rule that copies unmatched characters
to standard output, and warns about it. To handle every character yourself,
end the state with a catch-all rule such as ``.|\n``. Keep it last, or
later rules for a single character can never match (see below). Rules that match a
longer text still win.

CookCC also expects every state to handle ``<<EOF>>``, since the input can end
anywhere, for example inside a block comment. Without an ``<<EOF>>`` rule,
the lexer exits with the value ``0``.
`Examples <https://github.com/coconut2015/cookcc/tree/v0.4.3/tests/java/lexer/incomplete>`__.

Patterns that can never match
-----------------------------

When two rules match the same longest text, the earlier one wins. A rule
whose every match is always taken by earlier rules can never match, and
CookCC warns about it. Usually the fix is to move the rule up.
`Examples <https://github.com/coconut2015/cookcc/tree/v0.4.3/tests/java/lexer/unreachable>`__.

Multi-line patterns in line mode
--------------------------------

In :ref:`line mode <lexer-line-mode>`, patterns that span lines cannot
match. Fix this warning first: until it is fixed, the other warnings may not
be accurate.
`Examples <https://github.com/coconut2015/cookcc/tree/v0.4.3/tests/java/lexer/linemode>`__.
