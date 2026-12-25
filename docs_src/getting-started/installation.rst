Installation
============

CookCC is distributed as a single jar file that contains the generator, the
annotation processor, the Ant task and all of their dependencies. It is only
needed when you build your project: the code it generates does not depend on
it at run time. Only some parsers need the small :ref:`runtime library
<installation-runtime>`.

Requirements
------------

- Java 8 or later (a JDK if you use :doc:`Java annotation grammars
  <../grammars/java-annotations>`, since those are processed by ``javac``).
- For the :doc:`Maven plugin <../build/maven>`: Maven 3.6.3 through 3.10.
- For the :doc:`Ant task <../build/ant>`: any recent Apache Ant.

The generated Java code compiles and runs on Java 8. It does not need Java 8
features, so it can also be compiled for older Java versions.

Getting the jar
---------------

From Maven Central
~~~~~~~~~~~~~~~~~~

CookCC is published to Maven Central as ``org.yuanheng.cookcc:cookcc``. With
Maven, add it as a dependency and run it with the :doc:`Maven plugin
<../build/maven>`:

.. code-block:: xml

   <dependency>
       <groupId>org.yuanheng.cookcc</groupId>
       <artifactId>cookcc</artifactId>
       <version>1.0.0</version>
       <scope>compile</scope>
   </dependency>

Manual download
~~~~~~~~~~~~~~~~~~

Download ``cookcc-1.0.0.jar`` from `Maven Central
<https://repo1.maven.org/maven2/org/yuanheng/cookcc/cookcc/1.0.0/>`__ and
check that it runs:

.. code-block:: bash

   java -jar cookcc-1.0.0.jar -help

Building from source
~~~~~~~~~~~~~~~~~~~~

To build the latest development version, clone the `GitHub repository
<https://github.com/coconut2015/cookcc>`__ and run ``./make.sh package``
(Linux / macOS) or ``make.cmd package`` (Windows). The build needs JDK 8 or
later and Maven 3.9.0 or later; the jars are placed in ``dist/``. See
:doc:`../reference/building` for the details.

.. _installation-runtime:

The cookcc-rt runtime library
-----------------------------

Parsers that use the :doc:`extended grammar operators
<../parser/extended-grammar>` (``?``, ``*``, ``+``, ``|`` and grouping) build
their values from a few small classes in ``cookcc-rt``. Only those parsers
need it on the run-time class path.

The ``cookcc`` jar has these classes too. If ``cookcc`` is a dependency with the
scope ``compile``, as above, there is nothing to add.

To run a parser without the ``cookcc`` jar, change the scope of ``cookcc`` to
``provided``, and add ``cookcc-rt`` with the same version:

.. code-block:: xml

   <dependency>
       <groupId>org.yuanheng.cookcc</groupId>
       <artifactId>cookcc-rt</artifactId>
       <version>1.0.0</version>
   </dependency>

Without Maven, download ``cookcc-rt-1.0.0.jar`` from `Maven Central
<https://repo1.maven.org/maven2/org/yuanheng/cookcc/cookcc-rt/1.0.0/>`__ and add it
to the class path. Maven cannot use the older version 0.4.0 as a dependency, since its
parent was never published.

Next steps
----------

Continue with the :doc:`quick-start`, which builds a small calculator.
