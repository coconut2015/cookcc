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
often all you need when corrupt input is simply rejected. There is no error
message in this case.

.. _parser-error-messages:

Error messages
--------------

The generated ``yyParseError (int)`` method prints a message to
``System.err`` for each syntax error:

.. code-block:: text

   syntax error: unexpected end of input, expecting '(', '-' or NUMBER

The expected tokens are left out when there are more than five.

With the :ref:`position option <lexer-positions>` of the lexer, the message
starts with the position of the unexpected token. If the input has a name, it
comes first:

.. code-block:: text

   calc.txt: line 3, column 14: syntax error: unexpected end of input, expecting '(', '-' or NUMBER

To report errors in another way, replace the method. In a grammar written with
annotations, override it. In XML, set ``parseerror="false"`` on ``<parser>``
and define it in ``<code>``. Return ``true`` to stop the parser, or ``false``
to recover as described below. For example, to collect the messages in a list:

.. code-block:: java

   protected boolean yyParseError (int terminal) throws IOException
   {
       m_errors.add (yyGetErrorMessage (terminal));
       return isUnhandledTerminal (terminal);
   }

These methods help to write messages:

``yyGetErrorMessage (int)``
   Returns the message shown above.
``yyGetExpectedTokens ()``
   Returns the values of the tokens that the parser can continue with, as an
   ``int[]``. ``0`` is the end of the input. Some tokens can be missing if the
   parser reduced a rule before it found the error, which is more likely with
   :ref:`default reduce <parser-default-reduce>`.
``getSymbolName (int)``
   Returns the name of a token, such as ``NUMBER`` or ``'+'``. Override it to
   show other names in the messages.
``isUnhandledTerminal (int)``
   Returns whether the grammar does not use the token at all.

.. versionchanged:: 1.0
   Earlier versions do not print a message, and do not have
   ``yyGetErrorMessage`` and ``yyGetExpectedTokens``.

.. _parser-error-token:

How recovery works in Java
--------------------------

1. On a syntax error, the parser calls ``yyParseError (token)``. If it
   returns ``true``, the parser stops and ``yyParse ()`` returns ``1``. The
   default implementation prints a message. It returns ``true`` for a token
   that the grammar does not use, and ``false`` for others.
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

The `error recovery tests
<https://github.com/coconut2015/cookcc/tree/master/tests/java/parser/error>`__
show these behaviors.
