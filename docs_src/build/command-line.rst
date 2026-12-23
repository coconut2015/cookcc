Command Line
============

The CookCC jar can be run directly to generate code from ``.xcc`` and yacc
files:

.. code-block:: bash

   java -jar cookcc-0.4.3.jar [options] file

For example, to generate ``src/org/example/Calc.java`` from ``Calc.xcc``:

.. code-block:: bash

   java -jar cookcc-0.4.3.jar -class org.example.Calc -d src Calc.xcc

Grammars written as Java annotations are processed by ``javac`` instead; see
:doc:`javac`.

The options come before the file; anything after the file is an error.

Options
-------

:doc:`../reference/options` lists all options. The most common ones are:

- ``-class`` and ``-d`` for the name and the output directory of the generated
  class
- ``-lexertable`` and ``-parsertable`` for the :doc:`table formats
  <../reference/table-formats>`
- ``-analysis`` for a description of the :ref:`parser states and conflicts
  <parser-analysis>`
- ``-lang`` for an output language other than Java

Some options belong to one output language, such as ``-class`` to Java. Using
one with another language is an error. Put ``-lang`` before them:

.. code-block:: bash

   java -jar cookcc-0.4.3.jar -lang yacc -o calc.y Calc.xcc

``-help`` lists the options. Add ``-lang <language>`` to include those of that
language.
