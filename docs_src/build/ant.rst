Ant
===

CookCC includes an Ant task, ``<cookcc>``, in its jar. Ant must run on Java 8
or later.

Defining the task
-----------------

.. code-block:: xml

   <target name="initcookcc">
       <taskdef name="cookcc" classname="org.yuanheng.cookcc.ant.Task"
                classpath="${basedir}/tool/cookcc-1.0.0.jar"/>
   </target>

The jar can also be given to Ant itself, with ``ant -lib tool/cookcc.jar``.
Leave out the ``classpath`` attribute then.

.. versionchanged:: 1.0
   Before, the task stopped with an error when it was loaded with ``ant -lib``.

XML and yacc grammars
---------------------

.. code-block:: xml

   <target name="TokenParser.java" depends="initcookcc">
       <cookcc src="${basedir}/src/org/yuanheng/cookcc/util/TokenParser.xcc">
           <option name="-class" value="org.yuanheng.cookcc.util.TokenParser"/>
           <option name="-d" value="${basedir}/src"/>
       </cookcc>
   </target>

Java annotation grammars
------------------------

Files whose names end in ``.java`` are processed as :doc:`Java annotation
grammars <../grammars/java-annotations>`, by running ``javac`` with the
CookCC annotation processor (see :doc:`javac`). For these, ``srcdir`` is
required and the ``src`` paths are relative to it. Other ``src`` paths that
are not absolute are relative to the project's base directory, like other
file attributes in Ant, and CookCC runs in that directory, so analysis files
are written there.

.. code-block:: xml

   <target name="FileHeaderScanner.java" depends="initcookcc">
       <cookcc srcdir="${basedir}/src"
               src="org/yuanheng/cookcc/input/ap/FileHeaderScanner.java"/>
   </target>

``javac`` reports the imports that it cannot resolve as errors, even though it
only runs the annotation processor. When a grammar imports classes from other
libraries, give the task their class path with the ``classpath`` or
``classpathref`` attribute, or a nested ``<classpath>`` element, which works
as in Ant's own ``<javac>`` task:

.. code-block:: xml

   <target name="MyScanner.java" depends="initcookcc">
       <cookcc srcdir="${basedir}/src" src="org/example/MyScanner.java">
           <classpath>
               <fileset dir="${basedir}/lib" includes="*.jar"/>
           </classpath>
       </cookcc>
   </target>

.. versionadded:: 1.0
   ``classpath``, ``classpathref``, ``<classpath>`` and ``encoding``.

Attributes
----------

.. list-table::
   :header-rows: 1
   :widths: 20 80

   * - Attribute
     - Description
   * - ``src``
     - The grammar files, separated by white space (spaces, tabs or new
       lines). Required.
   * - ``srcdir``
     - The source directory of Java annotation grammars. Required for
       ``.java`` files.
   * - ``classpath``
     - The class path of Java annotation grammars, for the classes that they
       import. CookCC and ``srcdir`` are always on it.
   * - ``classpathref``
     - The same as ``classpath``, as a reference to a path defined elsewhere.
   * - ``encoding``
     - The encoding of Java annotation grammars, such as ``UTF-8``. The default is the
       default encoding of ``javac``. Set it if a pattern has characters outside ASCII:
       with a wrong encoding, the lexer does not match them.
   * - ``destdir``
     - The output directory of the generated Java files. It is the same as
       ``-d`` for other grammars, which then write to the current directory
       when it is not set. For Java annotation grammars the default is
       ``srcdir``. A nested ``<option name="-d" .../>`` takes precedence.
   * - ``lang``
     - Same as ``-lang``. The default is ``java``.
   * - ``debug``
     - ``true`` is the same as ``-debug``.
   * - ``analysis``
     - ``true`` is the same as ``-analysis``.
   * - ``lexertable``
     - Same as ``-lexertable``, but the name must be in lower case.
   * - ``parsertable``
     - Same as ``-parsertable``, but the name must be in lower case.
   * - ``defaultreduce``
     - ``true`` is the same as ``-defaultreduce``.

Nested ``<option>``
-------------------

Any other option is passed with a nested ``<option>``. ``name`` is the option,
including the leading ``-``, and ``value`` is its argument, if it has one. For
Java annotation grammars the task turns it into the matching ``-A`` option.
For example, ``<option name="-nogenerated"/>`` keeps generated code in
coverage reports (see :ref:`java-code-coverage`).
