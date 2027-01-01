Maven
=====

The `CookCC Maven plugin <https://github.com/coconut2015/cookcc-maven-plugin>`__
runs CookCC during the ``generate-sources`` phase of a Maven build. It
supports Maven 3.6.3 through 3.10 on Java 8 or later.

Setup
-----

First, add CookCC as a dependency. The plugin uses this dependency to decide
which CookCC version to run, and Java annotation grammars need it to compile.
The generated code does not need it at run time.

.. code-block:: xml

   <dependency>
       <groupId>org.yuanheng.cookcc</groupId>
       <artifactId>cookcc</artifactId>
       <version>1.0.0</version>
       <scope>compile</scope>
   </dependency>

Then add the plugin, with one ``<task>`` per grammar file:

.. code-block:: xml

   <plugin>
       <groupId>org.yuanheng.cookcc</groupId>
       <artifactId>cookcc-maven-plugin</artifactId>
       <version>1.0.2</version>
       <configuration>
           <tasks>
               <task src="src/main/java/org/example/Calculator.java"/>
               <task src="src/main/java/org/example/WordCount.java" lexerAnalysis="true"/>
               <task src="src/main/xcc/Grammar.xcc">
                   <option name="-class" value="org.example.Grammar"/>
               </task>
           </tasks>
       </configuration>
       <executions>
           <execution>
               <phase>generate-sources</phase>
               <goals>
                   <goal>run</goal>
               </goals>
           </execution>
       </executions>
   </plugin>

A ``.java`` source is processed as a :doc:`Java annotation grammar
<../grammars/java-annotations>`; any other file is read as an ``.xcc`` or yacc
grammar.

An annotation grammar can import classes from the project's dependencies: the
plugin runs ``javac`` with the project's compile class path, which also has
the ``provided`` dependencies.

.. note::

   Versions of the plugin up to 1.0.2 give ``javac`` only the CookCC jar and
   the project's class output directory, so an import from any other
   dependency fails with ``package ... does not exist``.

It can also import classes from the project's other source directories, such as one
that ``build-helper-maven-plugin`` adds for generated sources. Its ``add-source`` goal
must run before CookCC, so put that plugin first in the ``pom.xml``.

A project can have a ``module-info.java``. To compile the annotations, it needs
``requires static cookcc;`` there.

.. note::

   Versions of the plugin up to 1.0.2 find only the classes of the main source
   directory, and fail with ``module not found: cookcc`` if the project has a
   ``module-info.java``.

A complete example project is in `cookcc-maven-test
<https://github.com/coconut2015/cookcc-maven-test>`__.

Plugin configuration
--------------------

.. list-table::
   :header-rows: 1
   :widths: 20 15 65

   * - Element
     - Default
     - Description
   * - ``<tasks>``
     - (required)
     - The list of ``<task>`` elements.
   * - ``<source>``
     - the project's level
     - Java source level used when compiling annotation grammars. Default:
       ``maven.compiler.release``, else ``maven.compiler.source``, else ``1.8``.
   * - ``<target>``
     - the project's level
     - Java target level used when compiling annotation grammars. Default:
       ``maven.compiler.release``, else ``maven.compiler.target``, else ``1.8``.

   * - ``<encoding>``
     - the project's encoding
     - Encoding of annotation grammars. Default: ``project.build.sourceEncoding``, else
       the default encoding of ``javac``.

.. note::

   In versions of the plugin up to 1.0.2, ``<source>`` and ``<target>`` are
   ``1.8`` by default, whatever the project's level is. These versions have no
   ``<encoding>`` and always use the default encoding of ``javac``. Before JDK 18, that is
   the encoding of the platform, so a lexer built on Windows may not match the
   characters outside ASCII in its patterns. Write them as escapes, such as
   ``\u00e9``, there.

``<task>`` attributes
~~~~~~~~~~~~~~~~~~~~~

.. list-table::
   :header-rows: 1
   :widths: 20 80

   * - Attribute
     - Description
   * - ``src``
     - The grammar file. Required.
   * - ``debug``
     - ``true`` is the same as ``-debug``.
   * - ``analysis``
     - ``true`` is the same as ``-analysis``.
   * - ``lexerAnalysis``
     - ``true`` is the same as ``-lexeranalysis``. The analysis files are
       written to the build directory (``target``).
   * - ``lexerTable``
     - Same as ``-lexertable``.
   * - ``parserTable``
     - Same as ``-parsertable``.
   * - ``defaultReduce``
     - ``true`` is the same as ``-defaultreduce``.
   * - ``public``
     - ``true`` is the same as ``-public``. Not passed for annotation
       grammars: their generated class is public when the annotated class is.
   * - ``abstract``
     - ``true`` is the same as ``-abstract``. Not passed for annotation
       grammars: their generated class is always abstract.
   * - ``extend``
     - Same as ``-extend``. Not passed for annotation grammars.

.. note::

   Versions of the plugin up to 1.0.2 write the analysis files to the current
   directory, not to ``target``.

``<option>``
~~~~~~~~~~~~

Any other option, such as ``-class`` or ``-nogenerated``, is passed with a
nested ``<option>`` element. ``name`` is the option, including the leading
``-``, and ``value`` is its argument, if it has one.

The generated Java files of an ``.xcc`` or yacc grammar go to the main source directory,
unless there is a ``-d`` option. For another :doc:`output language
<../reference/options>`, use ``-lang`` and ``-o``:

.. code-block:: xml

   <task src="src/main/xcc/Grammar.xcc">
       <option name="-lang" value="xtx"/>
       <option name="-o" value="${project.build.directory}/grammar.xtx"/>
   </task>

Start the directory of ``-o`` or ``-d`` with a Maven property, as here: a relative one
is not always relative to the project. Apart from the build directory, it must exist.

.. note::

   Versions of the plugin up to 1.0.2 fail if an ``.xcc`` or yacc grammar has the
   ``-lang`` option, and ignore its ``-d`` option.

Running
-------

The plugin runs as part of every build that reaches ``generate-sources``,
such as:

.. code-block:: bash

   mvn clean package

To run only the CookCC tasks:

.. code-block:: bash

   mvn clean cookcc:run

.. note::

   Include ``clean``. For annotation grammars, CookCC reads the file and class
   header comments of the generated class from its source, and the Java
   compiler skips that source when an up-to-date class file exists.

Errors
------

When a grammar has an error, the plugin fails its build step with the error
message, and Maven reports ``BUILD FAILURE`` as for any other failed plugin.
In a multi-module build, ``--fail-at-end`` and the reactor summary work as
usual, and an IDE that runs Maven inside its own process keeps running.

.. note::

   Versions of the plugin up to 1.0.2 let a grammar error end the whole Maven
   process, with no ``BUILD FAILURE`` report.
