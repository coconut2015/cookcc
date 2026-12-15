XML
===

``-lang xml`` writes the grammar back out in CookCC's :doc:`XML input format
<../grammars/xml>` (``.xcc``). It is useful for converting a yacc grammar to
XML, and for checking how CookCC read a grammar. The output file is written in
UTF-8, as its XML declaration says.

.. code-block:: bash

   java -jar cookcc-0.4.3.jar -lang xml -o calc.xcc calc.y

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
