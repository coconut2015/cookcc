Building from Source
====================

This page is for building CookCC itself, for example to try the development
version or to contribute. To use a released version, see
:doc:`../getting-started/installation`.

Requirements
------------

- JDK 8 or later, with ``JAVA_HOME`` pointing to it. The code stays at the
  Java 8 level whatever JDK builds it.
- Maven 3.9.0 or later on the ``PATH``.
- Internet access to Maven Central for the first build.
- For the documentation only: Python 3.13 or later with the packages in
  ``docs_src/requirements.txt``
  (``pip install -r docs_src/requirements.txt``).

Build commands
--------------

Clone the `repository <https://github.com/coconut2015/cookcc>`__ and run the
build script for your platform from any directory: ``make.cmd`` on Windows,
``./make.sh`` on Linux and macOS. Run it without arguments, or with ``help``,
to list the commands.

.. list-table::
   :header-rows: 1
   :widths: 25 75

   * - Command
     - What it does
   * - ``package``
     - Compiles all modules, runs the unit tests, generates the javadoc, and
       collects the jars in ``dist/``. The combined unit test coverage report
       is in ``cookcc-build/target/site/jacoco-aggregate/index.html``.
   * - ``package --skip-tests``
     - The same, without running the unit tests.
   * - ``test``
     - Runs the integration tests in ``tests/`` against the jars in
       ``dist/``, so run ``package`` first. ``make.sh`` only: the tests are
       bash scripts for Linux and macOS. Several test directories run at
       once, as many as there are CPUs; ``--jobs N`` changes that number, and
       ``--jobs 1`` runs them one after another. All of them run even if some
       fail, and the failed ones are listed at the end. Add ``--coverage`` for
       coverage reports (see `Coverage reports`_), or ``--viaxtx`` to check that
       :doc:`XTX <../output/xtx>` holds everything that a code generator needs.
   * - ``docs``
     - Builds this documentation in ``docs_src/_build/html``. Open
       ``index.html`` there.
   * - ``full``
     - Builds everything: ``package``, then ``docs``. Also accepts
       ``--skip-tests``.

For example:

.. code-block:: bash

   ./make.sh package
   make.cmd package --skip-tests
   ./make.sh full

Any other arguments after ``package`` or ``full`` are passed to Maven, for
example ``./make.sh package -o`` to build offline. With ``make.cmd``, quote
Maven arguments that contain ``=``.

Build output
------------

``package`` places these files in ``dist/``, where ``<version>`` is the version
in the ``pom.xml`` files:

.. list-table::
   :header-rows: 1
   :widths: 35 65

   * - File
     - Contents
   * - ``cookcc-<version>.jar``
     - CookCC with all of its dependencies bundled. Run it with
       ``java -jar cookcc-<version>.jar``.
   * - ``cookcc-<version>-sources.jar``
     - Sources for the above.
   * - ``cookcc-<version>-javadoc.jar``
     - Javadoc for all modules.
   * - ``cookcc-rt-<version>.jar``
     - The small runtime library used by parsers that use the
       :doc:`extended grammar operators <../parser/extended-grammar>`.

Coverage reports
----------------

``./make.sh test --coverage`` writes these reports:

- ``target/site/jacoco-it``: JaCoCo coverage of CookCC during the
  integration tests.
- ``target/site/jacoco-generated/``: coverage of the generated lexers and
  parsers that the tests run, one report per test.
  ``summary.txt`` there lists generated methods that no test grammar
  executes, and ``template.txt`` shows which parts of the code generation
  templates the tests generate and execute. CI shows the latter on the run's
  summary page.

Template coverage is also uploaded to Codecov under the ``template`` flag,
where a line counts as covered when a test generated it and, for Java code,
ran it.

Dependencies
------------

Maven downloads these automatically. They are bundled into the CookCC jar, so
nothing else is needed to run CookCC.

.. list-table::
   :header-rows: 1
   :widths: 25 15 60

   * - Dependency
     - Version
     - Used for
   * - `FreeMarker <https://freemarker.apache.org/>`__
     - 2.3.35
     - Code generation templates
   * - CookXml
     - 3.0.2
     - Reading ``.xcc`` grammar files
   * - `Xerces <https://xerces.apache.org/xerces2-j/>`__
     - 2.12.2
     - XML parsing

Build-only dependencies, not bundled:

.. list-table::
   :header-rows: 1
   :widths: 25 15 60

   * - Dependency
     - Version
     - Used for
   * - `Apache Ant <https://ant.apache.org/>`__
     - 1.10.18
     - Compiling the CookCC Ant task (``provided``; Ant supplies it at run
       time)
   * - `JUnit <https://junit.org/>`__
     - 5.14.5
     - Unit tests
