Error Recovery
==============

When the parser meets a token that it cannot shift or reduce, it has found a
syntax error. It can either stop, or recover and keep parsing, which is useful
to report more than one error at a time. Recovery uses the special ``error``
token, as in yacc.

Turning recovery off
--------------------

Recovery is on by default. Set ``recovery="false"`` on ``<parser>`` to turn it
off: the parser then stops at the first error and ``yyParse ()`` returns
``1``. This also makes the generated parser smaller and faster, which is
often all you need when corrupt input is simply rejected.

How recovery works in Java
--------------------------

1. On a syntax error, the parser calls ``yyParseError (token)``. If it
   returns ``true``, the parser stops and ``yyParse ()`` returns ``1``. The
   default implementation returns ``false``.
2. Otherwise the parser pushes the ``error`` token in front of the offending
   token and enters error mode.
3. If no production can shift ``error`` in the current state, the parser pops
   states off its stack until it reaches one that can. Those are the
   productions that contain ``error``, such as
   ``stmt : error ';'``.
4. After ``error`` is shifted, the parser reduces at once if nothing follows
   ``error`` in the production. Otherwise it discards input tokens until it
   finds one that it can continue with (the ``';'`` above), or until the end
   of the input.

Two methods help inside error productions:

``yyPeekLookahead ()``
   Returns the token that caused the error. It is only accurate when no
   tokens follow ``error`` in the production.
``yyPopLookahead ()``
   Removes the offending token. Call it at most once.

To replace the generated ``yyParseError`` with your own, for example to print
better messages, set ``parseerror="false"`` on ``<parser>`` and define the
method in your class.

The `error recovery tests
<https://github.com/coconut2015/cookcc/tree/master/tests/java/parser/error>`__
show these behaviors.
