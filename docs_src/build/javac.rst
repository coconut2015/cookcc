javac Annotation Processing
===========================

Grammars written as :doc:`Java annotations <../grammars/java-annotations>`
are read by CookCC's annotation processor, which runs inside ``javac``. The
:doc:`Maven plugin <maven>` and the :doc:`Ant task <ant>` set this up for
you; this page is for running it directly or from other build tools.

Running the processor
---------------------

.. code-block:: bash

   javac -proc:only -implicit:none \
         -processor org.yuanheng.cookcc.input.ap.CookCCProcessor \
         -cp cookcc-1.0.0.jar:src -Ad=src src/org/example/Calculator.java

- ``-proc:only`` runs the annotation processors without compiling. Compile
  your code in a separate, normal ``javac`` run afterwards.
- ``-implicit:none`` stops ``javac`` from compiling other sources that it
  finds on the way, such as the placeholder for the generated class.
- The CookCC jar must be on the class path, because it contains the
  annotations as well as the processor.
- The source directory must be on the class path too.
- ``-Ad=src`` writes the generated classes below ``src``, in the directories of their
  packages. The directory must exist. Without this option, they are written below the
  current directory. CookCC does not use the ``-s`` option of ``javac``.
- ``-encoding UTF-8`` gives the encoding of the grammar, as in a normal ``javac`` run. It
  matters if a pattern has characters outside ASCII.
- Several grammar files can be processed in one run.

On Windows, separate class path entries with ``;`` instead of ``:``, and put the
class path in quotes, as in ``-cp "cookcc-1.0.0.jar;src"``. Without them, PowerShell
takes the ``;`` as the end of the command.

Passing CookCC options
----------------------

CookCC options are passed as ``-A`` options, without the leading ``-`` of the
option name:

.. list-table::
   :header-rows: 1
   :widths: 40 60

   * - CookCC option
     - Annotation processor option
   * - ``-d src``
     - ``-Ad=src``
   * - ``-lang xcc``
     - ``-Alang=xcc``
   * - ``-defaultreduce``
     - ``-Adefaultreduce``
   * - ``-lexertable compressed``
     - ``-Alexertable=compressed``
   * - ``-nogenerated``
     - ``-Anogenerated``

Errors
------

A grammar error is reported as a ``javac`` error on the annotation that has
it, so ``javac`` fails, and with it the Maven plugin or Ant task that runs it:

.. code-block:: text

   Calculator.java:13: error: Error on line 13: pattern: [a-, Unexpected end of input.
           @Lex (pattern = "[a-")
           ^
   1 error

Conflicts in the grammar are reported in the same way, as ``javac`` warnings
on a ``@Rule``; see :ref:`parser-conflicts`. ``-Aquiet`` turns them off. With
``-Werror``, ``javac`` fails if there are any.

.. note::

   CookCC 0.4.3 and earlier print such errors without failing ``javac``, and
   report errors in ``@Lexs`` and ``@Rules`` on line 0.

Other annotation processors
---------------------------

If you name the processors with ``-processor``, list CookCC last. It claims the
annotations of its grammars, and ``javac`` may not call the processors after it.

A rule method can have parameters whose classes another processor writes, such as
``Node<String>``. Import such a class by its name. With an import such as
``import nodes.*``, CookCC cannot know its package, and the generated class does not
compile. Classes in the package of the grammar need no import. For a class nested in one of
them, such as ``Stack.Nested<String>``, import the outer class too: the generated class can
import another class with its name, such as ``java.util.Stack``.

Gradle and other build tools
----------------------------

Any build tool that can run ``javac`` with an annotation processor can run
CookCC: put the CookCC jar on the annotation processor path and the compile
class path, and run the processor in a step before compiling. Keep the
generated sources in, or added to, a source directory so that they are
compiled together with your code.
