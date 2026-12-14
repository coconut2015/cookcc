Ant
===

CookCC includes an Ant task, ``<cookcc>``, in its jar. Ant must run on Java 6
or later.

Defining the task
-----------------

.. code-block:: xml

   <target name="initcookcc">
       <taskdef name="cookcc" classname="org.yuanheng.cookcc.ant.Task"
                classpath="${basedir}/tool/cookcc-0.4.3.jar"/>
   </target>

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
required and the ``src`` paths are relative to it.

.. code-block:: xml

   <target name="FileHeaderScanner.java" depends="initcookcc">
       <cookcc srcdir="${basedir}/src"
               src="org/yuanheng/cookcc/input/ap/FileHeaderScanner.java"/>
   </target>

Attributes
----------

.. list-table::
   :header-rows: 1
   :widths: 20 80

   * - Attribute
     - Description
   * - ``src``
     - The grammar files, separated by spaces. Required.
   * - ``srcdir``
     - The source directory of Java annotation grammars. Required for
       ``.java`` files.
   * - ``destdir``
     - The output directory for Java annotation grammars. The default is
       ``srcdir``. For other grammars, use ``<option name="-d" .../>``.
   * - ``lang``
     - Same as ``-lang``. The default is ``java``.
   * - ``debug``
     - ``true`` is the same as ``-debug``.
   * - ``analysis``
     - ``true`` is the same as ``-analysis``.
   * - ``lexertable``
     - Same as ``-lexertable``.
   * - ``parsertable``
     - Same as ``-parsertable``.
   * - ``defaultreduce``
     - ``true`` is the same as ``-defaultreduce``.

Nested ``<option>``
-------------------

Any other option is passed with a nested ``<option>``. ``name`` is the option,
including the leading ``-``, and ``value`` is its argument, if it has one. For
Java annotation grammars the task turns it into the matching ``-A`` option.
For example, ``<option name="-nogenerated"/>`` keeps generated code in
coverage reports (see :ref:`java-code-coverage`).
