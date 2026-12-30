Writing Fast Lexers and Parsers
===============================

This page is for authors of code generators that read :doc:`XTX <xtx>` and write
the lexer and parser in another language. It lists what makes the Java code of
CookCC fast. *New in 1.0.*

The tables that CookCC computes are only one part of it. The rest is in the code
around them, which each generator writes itself. Most of these techniques do not
depend on the language, but how much they help does. The numbers here are for
Java, so measure each one in your language, with real input.

.. list-table::
   :header-rows: 1
   :widths: 46 27 27

   * - Technique
     - Where it is done
     - Languages
   * - Character classes, compressed rows, next state by symbol
     - Tables in XTX
     - All
   * - :ref:`fast-flat`
     - Generator
     - All
   * - :ref:`fast-eob`
     - ``-eob on`` and generator
     - All
   * - :ref:`fast-scan`
     - Generator
     - All
   * - :ref:`fast-stack`
     - Generator
     - All
   * - :ref:`fast-pass`
     - Generator
     - All
   * - :ref:`fast-large`
     - Generator
     - Java VM; others only for very large grammars
   * - :ref:`fast-size`
     - Generator
     - Mostly Java

Tables
------

:doc:`../reference/table-formats` explains the formats. ``ecs`` is the best choice
for speed and ``compressed`` for size. ``full`` was no faster than ``ecs`` in Java.

.. _fast-flat:

Row offsets as states
~~~~~~~~~~~~~~~~~~~~~

XTX has plain state numbers. With ``ecs`` tables, do not use an array for each
state, and do not compute ``next[state * width + column]`` for each character
either. Multiply all the states in the table by the row width once, when the code
is generated or the table is loaded. A state is then the offset of its row:

.. code-block:: text

   state = next[state + column]

- Multiply the start states as well. State 0 stays 0, so it still means that there
  is no transition.
- In a lexer, the accepted case of a state can be in the first column of its row,
  with the classes moved up by one. The scanner then reads it from the row it
  needs next anyway.
- In a parser, multiply only the positive entries. A negative entry is a rule.
- Divide by the width to print a state, for example for debugging.
- The offsets are larger than the state numbers, so check that they fit the type of
  the array. Java uses 16 bits when they fit and 32 bits otherwise.

In Java, this made lexers 5 to 20% faster on real text and the parser about 10%. The
version that multiplies in each step was no faster than an array for each state.

.. _fast-goto:

The state after a reduction
~~~~~~~~~~~~~~~~~~~~~~~~~~~

The ``compressed`` parser table stores this state by symbol, so that finding it
takes one comparison. See :doc:`xtx` for the lookup. Do not use the lookup for
tokens there, which can take several steps.

Lexer
-----

.. _fast-eob:

End-of-buffer marker
~~~~~~~~~~~~~~~~~~~~

A simple scanner checks for each character if it is at the end of the buffer. With
``-eob on``, the tables have a special state for ``\0``. The buffer has a ``\0``
after its last character, so the loop needs no check, and the case of that state
reads more input. ``\0`` can still be part of the input. See :ref:`java-eob`.

In Java, this made lexers with ``compressed`` tables about 17% faster. There was no
clear gain with ``ecs`` tables. Java also checks each array access itself, so this can
be different in a language that does not. Try both.

If the lexer matches a token from its start again after it reads more input, as in Java, a very
long token takes much more time when each read returns only a small piece. See
:ref:`java-eob`.

.. _fast-scan:

Scanning
~~~~~~~~

- Keep the state, the position and the buffer in local variables while matching a
  token, and write them to fields only at its end.
- Create no object for a token, and no string for its text until an action asks for
  it. A view of the buffer is cheaper still, if the language has one.
- Only the patterns that can match a new line, or have trailing context, need code for
  the line count and for ``^``. The ``newline`` attribute in XTX shows the first kind.
- Generate the code for backing up, ``^``, positions and other features only for
  grammars that need it. XTX has an attribute for each of them.

Parser
------

.. _fast-stack:

The parser stack
~~~~~~~~~~~~~~~~

Do not create an object for each symbol on the stack. Use an array for the states
and one for the values, or an array of structures in a language that has them, and
let the arrays grow when they are full. Keep captured tokens and positions in arrays
of their own, and only for grammars that use them.

In Java, this took the time to check the syntax from 72 to 51 milliseconds, and the
allocated memory from 149 MB to less than 1 MB.

If the language has a garbage collector, clear the values that leave the stack, or
they stay in memory until the array entry is used again.

.. _fast-pass:

Rules that pass a value
~~~~~~~~~~~~~~~~~~~~~~~

Many grammars have rules with one symbol that only pass its value, such as
``expr : term { $$ = $1; }``. The value is already in the right place on the stack. The
parser only has to replace the state and the symbol there, so it needs neither the
code of the action nor a copy of the value:

.. code-block:: text

   if (passes[rule])
       states[top] = goto (states[top - 1], left side of the rule)
       continue

In Java, this made an SQL parser that builds a tree up to about 12% faster.

- The internal rules that CookCC adds for ``?`` and ``|`` can always use this if they
  have one symbol. XTX marks them with ``internal``.
- For other rules, the generator has to know what the code does. If the rule is a
  method that can change without generating the parser again, always call it.
- Do not leave out a type cast or a conversion that can fail or change the value.
- Error handling can look at the last rule, so update what it reads.

:ref:`java-passed-values` describes what the Java parser does.

.. _fast-large:

Large grammars
~~~~~~~~~~~~~~

By default, the Java VM does not compile a method with more than 8000 bytes of
bytecode, so the actions of a large lexer or parser are in several methods (see
:ref:`java-method-size`). A parser with 259 rules took 41 instead of 261
milliseconds, and a lexer with 300 keywords 8 instead of 42. Other languages do not have this limit, but a very large function can
take long to compile or be optimized less, so look at this for a grammar with hundreds
of rules.

Keep code that rarely runs, such as error recovery, out of the main loop in every
language.

.. _fast-size:

Size and start-up
-----------------

The map from characters to classes has 65,537 entries in a Unicode lexer, and most
neighbors are the same. Java stores it as runs and expands it when the class is loaded,
which made the class of an SQL lexer 69 KB instead of 117 KB. A language that can put
constant arrays into the program file does not need this for speed. There, the smallest
type that fits each array matters more; XTX has the largest value of each one.

What did not help
-----------------

These were measured in Java and gave no clear gain. They may still be worth a try in
another language:

- Handing a new token to the parser in local variables instead of fields.
- Reading the tables from static fields instead of copying them to local variables
  first.
- Storing the state and the symbol of a stack entry in one number.

Measuring
---------

- Use real text. Random or repeated input makes branches and caches behave
  differently.
- Measure the lexer alone, the parser alone, and both together. A gain in one part can
  be too small to matter in the whole.
- Run the versions in turns, several times each, on a computer that does nothing else.
  Differences below 5% are often noise.
- Compare the results of the two versions as well, including those for input with
  errors.
