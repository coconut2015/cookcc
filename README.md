[![CI](https://github.com/coconut2015/cookcc/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/coconut2015/cookcc/actions/workflows/ci.yml)
[![Coverage](https://codecov.io/gh/coconut2015/cookcc/branch/master/graph/badge.svg)](https://codecov.io/gh/coconut2015/cookcc)
[![Maven Central](https://img.shields.io/maven-central/v/org.yuanheng.cookcc/cookcc)](https://central.sonatype.com/artifact/org.yuanheng.cookcc/cookcc)
[![Java 8+](https://img.shields.io/badge/Java-8%2B-blue.svg)](https://coconut2015.github.io/cookcc/dev/getting-started/installation.html)
[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)

# CookCC

CookCC is a combined lexer and LALR(1) parser generator for Java.  Lexer patterns and grammar rules can be written as Java annotations right in your own code, or in XML or yacc files.  The generated lexer and parser are fast, use compact tables, and need no library at run time.  The only exception is the tiny `cookcc-rt` library, which some grammars with the operators `?`, `*`, `+` and `|` need.

## C++ and C#

Two sister projects bring the same approach to other languages, with patterns and grammar rules written as attributes on your own methods.  Both use CookCC to compute the tables.

- [cookcc-cpp](https://github.com/coconut2015/cookcc-cpp) for C++17 and later
- [cookcc-cs](https://github.com/coconut2015/cookcc-cs) for C# with the .NET SDK 8 and later

## Status

CookCC 1.0 is in development on the `master` branch.  The current release is [0.4.3](https://github.com/coconut2015/cookcc/releases), available from Maven Central as `org.yuanheng.cookcc:cookcc:0.4.3`.

## Links

- [Documentation](https://coconut2015.github.io/cookcc/) for the released version, and the [development docs](https://coconut2015.github.io/cookcc/dev/) for 1.0
- [Building from source](https://coconut2015.github.io/cookcc/dev/reference/building.html)
- [Releases](https://github.com/coconut2015/cookcc/releases)
- [Discussions](https://github.com/coconut2015/cookcc/discussions) for questions and ideas
- [Issues](https://github.com/coconut2015/cookcc/issues) for bug reports

## License

CookCC is licensed under the [Apache License 2.0](LICENSE).  The license only applies to CookCC itself: the code it generates belongs to you.
