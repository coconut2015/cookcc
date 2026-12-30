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
   Returns the name of a token in the grammar, such as ``NUMBER`` or ``'+'``.
   Override it to show other names in both the messages and the debug output.
``yyGetTokenName (int)``
   Returns the name that the messages show for a token, or ``end of input`` for
   ``0``. It is only generated if the grammar has :ref:`readable token names
   <parser-token-names>`. Override it to show other names, such as
   translations.
``isUnhandledTerminal (int)``
   Returns whether the grammar does not use the token at all. This includes the
   values 2 to 4, which the parser uses itself. It does not include 1, the ``error``
   token, so a lexer can return 1 to start the error recovery.

.. versionchanged:: 1.0
   Earlier versions do not print a message, and do not have
   ``yyGetErrorMessage``, ``yyGetExpectedTokens`` and ``yyGetTokenName``.

.. _parser-token-names:

Readable token names
~~~~~~~~~~~~~~~~~~~~

The messages show tokens by their names in the grammar, such as ``LE``. To
show the users of your parser something they know, give the tokens readable
names:

.. code-block:: java

   // annotations
   @TokenName ("number") INTEGER,
   @TokenName ("'<='") LE,

.. code-block:: xml

   <!-- XML -->
   <tokens><![CDATA[INTEGER "number" LE "'<='"]]></tokens>

.. code-block:: text

   /* yacc */
   %token INTEGER "number" LE "'<='"

A message then reads:

.. code-block:: text

   syntax error: unexpected '<=', expecting number or '('

Names are optional, and each token has at most one. A name is shown exactly as
it is written, so it has its own quotes if you want them. Characters such as
``'+'`` can have names too. A name that several tokens share is listed once,
which is useful for tokens that look the same to the user, such as integers
and decimals. The grammar rules, warnings and debug output keep the real names.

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
5. If the same token is an error again and recovery comes back to the same place in
   the grammar, the parser skips the token. This happens after a rule such as
   ``stmt : error`` if the token cannot start the next statement either.
   ``yyParseError`` and the action of the rule are then called twice for the token.
   The end of the input cannot be skipped, so ``yyParse ()`` returns ``1`` there.

.. versionchanged:: 1.0
   In earlier versions, the parser does not skip the token and repeats the
   same steps forever, unless the action calls ``yyPopLookahead ()``.

Two methods help inside error productions:

``yyPeekLookahead ()``
   Returns the token that caused the error, a ``YYParserState`` whose ``token`` is the
   type of the token and whose ``value`` is its value. It is only accurate when no
   tokens follow ``error`` in the production.
``yyPopLookahead ()``
   Removes the offending token. Call it at most once. The end of the input is
   never removed.

The `error recovery tests
<https://github.com/coconut2015/cookcc/tree/master/tests/java/parser/error>`__
show these behaviors.
