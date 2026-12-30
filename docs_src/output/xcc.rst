XCC
===

``-lang xcc`` writes the grammar back out in CookCC's :doc:`XML input format
<../grammars/xml>` (``.xcc``). It is useful for converting a yacc grammar to
XML, and for checking how CookCC read a grammar. The output file is written in
UTF-8, as its XML declaration says.

.. code-block:: bash

   java -jar cookcc.jar -lang xcc -o calc.xcc calc.y

*New in 1.0:* this language was called ``xml``; ``-lang xml`` is now an
error that points to ``-lang xcc``.

The output has all of the grammar: reading it back gives the same lexer and
parser. Comments are not kept, and a rule that belongs to several lexer states
is written once for each state. Options of the command line, such as
``-unicode``, are not added to the grammar.

XML cannot have most control characters. Form feeds and vertical tabs in code become spaces,
and control characters in a pattern become escapes, such as ``\x0c``. Any other place with
such a character is an error. This includes a token in quotes, which the grammar must have
as an escape, such as ``'\x0c'``. A carriage return in a token must be an escape too.

.. versionchanged:: 1.0
   Earlier versions leave out ``precedence``, ``<ignore>``, and the attributes of
   ``<cookcc>`` and ``<lexer>``, as well as ``table`` and ``defaultreduce`` of ``<parser>``.

Options
-------

.. list-table::
   :header-rows: 1
   :widths: 25 75

   * - Option
     - Description
   * - ``-o <file>``
     - The output file. Without it, the output goes to the console. (Since
       0.3.)
