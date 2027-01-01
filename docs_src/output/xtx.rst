XTX (XML Table Exchange)
========================

``-lang xtx`` writes the tables CookCC builds for a grammar as XML, so that a
code generator for another language can write the lexer and parser itself.
CookCC computes the tables; the other tool writes the code. *New in 1.0.*

`cookcc-cpp <https://github.com/coconut2015/cookcc-cpp>`__ (C++) and
`cookcc-cs <https://github.com/coconut2015/cookcc-cs>`__ (C#) are two such
tools. A tool that uses XTX works like this:

#. It writes the grammar as a ``.xcc`` file, giving each pattern, rule and
   production an ``id`` (see :ref:`xcc-ids`) so that it can find its own code
   for them again.
#. It runs ``java -jar cookcc.jar -lang xtx -o grammar.xtx grammar.xcc``.
#. It reads ``grammar.xtx``. On an error it shows the messages to its user.
   Otherwise it writes the lexer and parser from the tables, with the code
   it kept for each ``id``. :doc:`fast-code` explains how to make them fast.

XTX holds no code: no actions, no ``<code>`` sections, no class names. Each
case and rule has the ``id`` the ``.xcc`` gave it, and the tool supplies the
code. Options of other output languages, such as ``-class``, are errors with
``-lang xtx``.

.. code-block:: bash

   java -jar cookcc.jar -lang xtx -o calc.xtx calc.xcc

The output is UTF-8. The format is described by a DTD, `xtx.dtd
<https://github.com/coconut2015/cookcc/blob/master/cookcc-core/src/main/resources/xtx.dtd>`__,
which is also in CookCC's jar. The format of the ``.xcc`` input has its own,
`cookcc.dtd
<https://github.com/coconut2015/cookcc/blob/master/cookcc-core/src/main/resources/cookcc.dtd>`__
(see :doc:`../grammars/xml`).

Options
-------

.. list-table::
   :header-rows: 1
   :widths: 25 75

   * - Option
     - Description
   * - ``-o <file>``
     - The output file. Without it, the output goes to the console.
   * - ``-doctype``
     - Write a ``DOCTYPE`` line that names ``xtx.dtd``, for tools that
       validate the file:
       ``<!DOCTYPE xtx PUBLIC "-//CookCC//XTX 1" "https://raw.githubusercontent.com/coconut2015/cookcc/master/cookcc-core/src/main/resources/xtx.dtd">``.
       It is off by default: .NET's ``XmlReader`` refuses a document with a
       ``DOCTYPE`` unless told otherwise, and Java's ``DocumentBuilder``
       fetches the DTD from the web when it reads one.

The options for all languages, such as ``-lexertable``, ``-parsertable``,
``-unicode``, ``-utf8``, ``-defaultreduce`` and ``-quiet``, work as usual.

An example
----------

A lexer with one rule, ``[0-9]+`` with ``id="number"``, and a token
``NUMBER`` declared in ``<tokens id="tokens">`` gives this (the ``ecs`` array
shortened):

.. code-block:: xml

   <?xml version="1.0" encoding="UTF-8"?>
   <xtx version="1" generator="1.0.0">
       <messages>
           <warning section="lexer" type="incomplete-state">The following states do not have patterns that cover all character sets:
       [INITIAL]</warning>
           <warning section="lexer" type="no-eof-rule">The following states have no &lt;&lt;EOF&gt;&gt; rule:
       [INITIAL]</warning>
       </messages>
       <token name="NUMBER" value="256" id="tokens"/>
       <lexer table="ecs" unicode="false" eob="false" backup="false" bol="false" bolstates="false" linemode="false" yywrap="false" position="false">
           <stats states="4" classes="3" cases="3" maxsymbol="256" eof="256"/>
           <state name="INITIAL" begin="0"/>
           <case value="1" id="number" newline="false"/>
           <case value="2" internal="default" newline="true"/>
           <case value="3" internal="eof" newline="false"/>
           <array name="accept" size="4" min="0" max="3">
               0 2 1 3
           </array>
           <array name="ecs" size="257" min="0" max="2">
               0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0
               ...
               2
           </array>
           <array name="next" size="12" min="0" max="3" rows="4" columns="3">
               1 2 3 0 0 0 0 2 0 0 0 0
           </array>
       </lexer>
   </xtx>

General rules
-------------

* Attributes hold the values the tables were built with, after defaults and
  ``auto`` are resolved. For example, ``-eob auto`` shows as ``eob="true"`` or
  ``eob="false"``. A reader never needs to know CookCC's defaults.
* Numbers are decimal. Every ``<array>`` has ``size``, ``min`` and ``max``,
  so a reader can choose the element type before it reads the values. A
  two-dimensional table is one array with ``rows`` and ``columns``, row by
  row. Values are separated by white space.
* ``<messages>`` always comes first. A grammar with only a lexer has no
  ``<parser>``, and one with only a parser has no ``<lexer>``.
* ``version`` is the version of the format, now 1. A reader should refuse a
  file with a higher version. ``generator`` is the CookCC version.

Tokens
------

``<token name value readable? id?>``: every named token, and every character
token with a readable name, in value order. A character token's name is
written as in a grammar, such as ``'+'`` or ``'\x0a'``. ``readable`` is the
name used in syntax error messages (see :ref:`parser-token-names`), and
``id`` the id of the ``<tokens>`` element that declared it.

The lexer
---------

Attributes of ``<lexer>``: ``table`` (``full``, ``ecs`` or ``compressed``;
``full`` also works with ``unicode``, unlike in Java code),
``unicode``, ``eob``, ``backup``, ``bol``, ``bolstates``, ``linemode``,
``yywrap`` and ``position``. ``utf8="true"`` is there only if the lexer matches
UTF-8 bytes; see `UTF-8 lexers`_.

* ``<stats states classes cases maxsymbol eof eobcase?>``: the number of DFA
  states, of character classes (with ``full``, of symbols), and of cases; the
  largest symbol; the symbol of the end of the input; and with ``eob``, the case
  of the end of the buffer.
* ``<state name begin>``: each lexer state and its start state.
* ``<case value id? internal? newline>``: one per pattern, so a rule with two
  patterns gives two cases with the same ``id`` unless the patterns have ids
  of their own. ``internal`` marks a case CookCC adds: ``default`` (input no
  pattern matches), ``surrogate`` (a lone surrogate half in Unicode lexers),
  ``malformed`` (a byte that is not part of a character in UTF-8 lexers) or
  ``eof`` (the end of the input). ``newline`` says whether the pattern,
  with its trailing context, can match ``\n``. If it cannot, the generated code
  does not have to look for ``\n`` in the text to count lines, and the next
  token is not at the beginning of a line. An empty match, from trailing context
  or ``<<EOF>>``, is an exception: the next token is at the same place. A case
  may contain:

  * ``<trail from length wholechars>``: trailing context of fixed length. The
    text is ``length`` characters from the ``start`` or the ``end`` of the
    match; ``wholechars`` counts whole characters instead of ``char``\ s.
  * ``<trailsplit>`` with ``<head>`` and ``<tail>``: trailing context where
    neither part has a fixed length. Each is a small DFA as a list of
    numbers: for each state, 1 if it accepts, else 0, then the number of
    character ranges, then the first character, last character and next
    state of each range. ``head`` reads the match forward from its start, and
    ``tail`` backward from its end. The text ends at the last position where
    ``tail`` accepts and ``head`` accepted.
  * ``<group name>`` with ``<start>`` and ``<end>``: a named group. Each
    position is ``offset`` characters from the ``start`` or the ``end`` of
    the match, then for each ``<scan chars skip wholechars>``, forward to the
    first character in ``chars`` (pairs of first and last character), then
    ``skip`` more. If there is no such character before the end of the match,
    the position is the end of the match. For example, ``h`` of
    ``(?<g>[a-c]*)(?<h>x*)`` is empty in ``abc``.

* Arrays: ``accept`` (the case of each state, 0 if the state does not
  accept); with ``full``, ``next`` (a row of next states for each state);
  with ``ecs``, ``ecs`` (the class of each symbol) and ``next``; with
  ``compressed``, ``ecs``, ``base``, ``next``, ``check``, and when needed
  ``default`` and ``meta``; with ``eob``, ``nul`` (each state's transition on
  a real ``\0``).

State 0 as the next state means no transition. With ``bolstates``, the start state at the
beginning of a line is ``begin + 1``. With ``backup``, the lexer keeps the last
accepting state and returns to it when the DFA stops. The compressed lookup
of state ``s`` and class ``c`` is ``check[c + base[s]] == s ? next[c +
base[s]] : 0``; with ``default``, while the check fails, ``s`` becomes
``default[s]`` and, past the last state, ``c`` becomes ``meta[c]``, or 0
without ``meta``.
:doc:`../reference/table-formats` explains the formats.

UTF-8 lexers
~~~~~~~~~~~~

With ``utf8="true"``, which :ref:`-utf8 <lexer-utf8>` gives, the patterns match
characters and the tables read their UTF-8 bytes. ``unicode`` is then ``false``.

* The symbols are the 256 bytes and the end of the input, as in a byte lexer.
* The case ``malformed`` takes one byte that is not part of a character. A reader
  should treat it like ``default``.
* ``length``, ``offset`` and ``skip`` count bytes, or UTF-8 characters with
  ``wholechars="true"``. The matched text only has complete characters, so going
  over a character means going to the next byte that is not from ``80`` to ``BF``.
* ``chars`` of ``<scan>`` and the ranges of ``<trailsplit>`` are bytes. Nothing has
  to be decoded. ``tail`` reads each character from its last byte.
* ``backup`` is nearly always ``true``.

The parser
----------

Attributes of ``<parser>``: ``table`` (``ecs`` or ``compressed``),
``recovery``, ``parseerror``, ``ignore``, ``capture``, and ``baseadd`` with
``compressed``.

* ``<stats states rules cases maxterminal usedterminals nonterminals
  shiftreduce reducereduce>``.
* ``<symbol value name>``: each non-terminal and named token, for messages and
  debugging.
* ``<rule value id? internal? lhs symbol length symbols terms? translated?>``:
  one per production. ``value`` is its case; ``symbols`` the symbol values of
  its right-hand side, ``length`` of them. ``internal`` marks a production CookCC
  adds for the :doc:`extended grammar <../parser/extended-grammar>`: ``?``,
  ``*``, ``+`` or ``|``, with its symbols in ``terms``.
  ``translated`` is the right-hand side of a production that uses such parts or
  parentheses, with each part replaced by the name of its non-terminal and
  without the parentheses.
* Arrays: ``ecs`` (the class of each token), ``reverse`` (the token of each
  class), ``rules`` (the length of each production), ``lhs`` (the class of
  each production's left-hand side); with ``ecs``, ``next``; with ``compressed``,
  ``base``, ``next``, ``check``, ``gotodefault``, and when needed ``default``
  and ``meta``.

In ``next``, a positive number shifts to that state, a negative one reduces
by that production, and 0 is a syntax error.

With ``compressed``, the action for a token is looked up as in the lexer. After a
reduction, the next state is the *goto* of state ``s``, the one below the
symbols of the production, and the left-hand side: with ``n`` as the class of the
left-hand side minus ``usedterminals``, and ``r`` as ``baseadd + n``, it is
``check[base[r] + s] == r ? next[base[r] + s] : gotodefault[n]``. The array
``gotodefault`` has the most frequent next state of each non-terminal, or 0
if the parser never needs it. Use this only after a reduction: it also gives a
state where there is no goto.

Messages
--------

Warnings and errors about the grammar go into ``<messages>`` as ``<warning>``
and ``<error>`` elements, not to the console. Each has the full message as its
text and these attributes:

``section``
   ``input`` (the ``.xcc`` file itself, such as XML that is not well formed),
   ``lexer``, ``parser``, ``grammar`` (the grammar as a whole), or
   ``internal`` (a bug in CookCC).
``type``
   A short name for the kind of message, so that a tool can react without
   reading the text. Warnings: ``no-rules``, ``incomplete-state``,
   ``no-eof-rule``, ``multiline``, ``unreachable``, ``empty-head`` and
   ``backup`` in the lexer (see :doc:`../lexer/warnings`); ``shift-reduce``,
   ``reduce-reduce``, ``unused-token`` and ``unfinished-rule`` in the parser. Errors: ``pattern``,
   ``rhs``, ``grammar``, ``input`` and ``internal``.
``id``
   The id of the pattern or production the message is about.
``offset``
   For an error in a pattern, where in the pattern it was found, counted in
   ``char``\ s from 0 after XML decoding (``&lt;`` is one character). An
   error in a character class is at its ``[``, and one in the text of a
   shortcut is where the pattern names the shortcut. An error about the
   pattern as a whole, such as a named group whose end cannot be found, has
   no offset.
``line``, ``column``
   The place in the ``.xcc`` file, when known.

Each conflict, and each pattern a lexer warning is about, gets a message of
its own, so that each has its ``id``. All conflicts are listed, not only the
first few. ``-quiet`` leaves the warnings out.

On an error, the document has only ``<messages>`` and the exit code is 1.
A bad option or a missing input file is still reported on the console, since
there is no grammar yet.
