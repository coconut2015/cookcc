Table Formats
=============

CookCC can store the lexer and parser DFA tables in several formats, which
trade table size against speed. Set the format in the grammar
(``<lexer table>``, ``<parser table>``, or ``@CookCCOption``) or with the
``-lexertable`` and ``-parsertable`` options, which take precedence.

Lexer tables
------------

.. list-table::
   :header-rows: 1
   :widths: 20 80

   * - Format
     - Description
   * - ``full``
     - One row per state with an entry for every character. The simplest
       lookups, but very large, especially for 16-bit characters. Java code
       cannot use it for 16-bit characters: see below.
   * - ``ecs``
     - Characters that always behave the same are merged into *equivalence
       classes*, and the table has one entry per class. Much smaller than
       ``full`` and, in Java, :doc:`about as fast <../performance>`. The
       default on the command line and in XML.
   * - ``compressed``
     - Equivalence classes plus row compression similar to flex's. Usually
       the smallest, at some cost in speed. The default for Java annotation
       grammars.

Both 8-bit and 16-bit (``unicode``) lexers are supported in every format, with
one exception: Java code for a 16-bit lexer cannot use ``full``, and CookCC
reports an error. A row has 65537 entries there, so even a small lexer gives
megabytes of Java code, and a larger one does not fit in a class file. Use
``ecs``, which is about as fast in Java, or ``compressed``. Other outputs, such
as :doc:`XTX <../output/xtx>` and ``-lang plain``, can still use ``full`` for
16-bit lexers.

Parser tables
-------------

.. list-table::
   :header-rows: 1
   :widths: 20 80

   * - Format
     - Description
   * - ``ecs``
     - Good when the grammar does not have many symbols and states. The
       default on the command line and in XML.
   * - ``compressed``
     - Usually smaller, at some cost in speed. The default for Java
       annotation grammars. ``-defaultreduce`` makes it smaller still; see
       :ref:`parser-default-reduce`.

How the tables are stored
-------------------------

In the generated Java code, the tables are stored compactly in the class and
unpacked when it is loaded. See :doc:`../performance` for the speed and the class
size of each lexer format.

The class of each character is stored as runs, such as "65,000 characters of
class 1", when that is smaller. The classes of a Unicode lexer are therefore
usually not much larger than those of a byte lexer.

For ``ecs`` and ``full`` tables, the Java lexer keeps the transition table in
one flat array and stores each state as the offset of its row, so that each
character takes a single table lookup. The Java parser does the same with its
``ecs`` table. For generators in other languages, see :doc:`../output/fast-code`.

A parser has two kinds of entries: what to do with the next token, and which
state follows a reduction. The ``compressed`` table stores the second kind by
symbol. Most symbols lead to the same state from nearly everywhere, so the
table has that state once for each symbol, and entries only for the exceptions. A
state after a reduction thus takes one comparison.
