Legacy Versions (0.3.x and APT)
===============================

This page collects information that only applies to CookCC 0.3.x and to the
old Annotation Processing Tool (APT). Current versions of CookCC require Java
8 or later and use the standard ``javac`` annotation processing API.

Annotation processing history
-----------------------------

The ``apt`` tool shipped with JDK 5 and 6 and was deprecated in Java 7, after
JDK 6 introduced annotation processing in ``javac`` itself.

- CookCC 0.3.3 and earlier only support ``apt``, and so need JDK 5 or 6.
- CookCC 0.4.0 and later use the ``javac`` processing API. The old ``apt``
  code is still in the sources, but none of the features added since 0.4 use
  it.
- Releases up to 0.4.3 also run on Java versions older than 8. Versions
  after 0.4.3 require Java 8 or later.

Running APT (0.3.x only)
------------------------

.. code-block:: bash

   apt -nocompile -cp tool/cookcc-0.3.jar:src -s src org/example/Code.java

CookCC options are passed to ``apt`` as ``-A`` options, the same way as to
``javac`` (see :doc:`../build/javac`). With the Ant task, ``.java`` sources
were processed through ``apt`` in 0.3.x.

Crash in APT with an extra comma
--------------------------------

``apt`` 1.6 could crash with an exception like this one:

.. code-block:: text

   [cookcc] An exception has occurred in apt (1.6.0_22). ...
   [cookcc] java.lang.ClassCastException: com.sun.tools.javac.tree.JCTree$JCErroneous
            cannot be cast to com.sun.tools.javac.tree.JCTree$JCAnnotation
   [cookcc]     at com.sun.tools.javac.comp.Annotate.enterAttributeValue(Annotate.java:205)
   ...
   [cookcc]     at com.sun.tools.apt.Main.main(Main.java:34)

The usual cause is a comma after the last element of an annotation array:

.. code-block:: java

   @Shortcuts (shortcuts = {
       @Shortcut (name = "arg", pattern = "[^=;, \\t\\r\\n\\f'\"]"),
       @Shortcut (name = "ws", pattern = "[ \\t\\r\\n\\f]"),   // <- this comma
   })

The Eclipse compiler accepts the extra comma and ``apt`` reports it with
this confusing exception. Remove the comma. If the problem persists, check
the class path given to ``apt``: a wrong path separator causes a similar stack
trace.

Unicode tables and the Oracle compiler (0.3.3)
----------------------------------------------

CookCC 0.3.3 stores Unicode lexer tables in a string constant that is too
long for Oracle's Java compiler. Compile the generated code with the Eclipse
compiler (ECJ) instead, or upgrade: CookCC 0.4 fixes this.

Older documentation
-------------------

The `tutorial slides
<https://github.com/coconut2015/cookcc/blob/master/docs_src/CookCC.pdf>`__
were written for CookCC 0.3 and still show the ``apt`` setup, but the grammar
annotations they describe are unchanged.
