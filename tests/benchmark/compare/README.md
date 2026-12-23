# Comparison with other lexer generators

Measures the same SQL lexer made with CookCC, JFlex, ANTLR 4, JavaCC, re2c and
`java.util.regex`, and one written by hand.  It is not part of the build or the
test suite, and CookCC does not depend on the other tools.

```
export JAVA_HOME=<JDK 8 or later>
export JAVA11_HOME=<JDK 11 or later>
./build.sh ../../../dist/cookcc-1.0.0-SNAPSHOT.jar /tmp/compare
python3 ../make_corpus.py /tmp/corpus.txt 8 <python dir> <markdown dir> <java source dir>
./run.sh /tmp/compare jdk8 /tmp/corpus.txt
```

`build.sh` needs Python 3, Maven (it downloads the versions in `pom.xml`) and
re2c 4 or later.  `run.sh` measures with the JDK in `JAVA_HOME`, takes about
15 minutes, and prints the results as Markdown tables.  Leave the computer
alone while it runs.

## What is compared

`gen.py` writes all of the grammars from the keywords in `../sql.xcc` and one
list of patterns.  `run.sh` first checks that all of the lexers return the same
token numbers, lengths and text, also for tokens that are longer than the
buffers, and stops if they do not.

- `tokens`: the number and the length of each token.
- `with text`: also the text of each token as a `String`.
- `Short statement`: a new lexer for one statement of about 100 characters.
- `First statement in a new JVM`: loading the classes and tables, and the first
  tokens.  It leaves out the start of the JVM itself.
- Memory is what is allocated, not what is kept.  It is only shown for JDK 9 and
  later, since JMH misses it on JDK 8.

The names end in `-byte` for lexers that read an `InputStream`, and in `-char`
for those that read a `Reader`.  Compare those with the same ending.

## What to keep in mind

- `tokens` favors the lexers that do not create an object for each token:
  CookCC, JFlex, re2c and the handwritten one.  ANTLR and JavaCC always create
  one, and JavaCC also creates the text, except for keywords and operators.
- ANTLR also tracks the line and column, which cannot be turned off.  The others
  do not.
- ANTLR and `java.util.regex` have the whole input in memory.  The others read
  it in parts.
- re2c, `java.util.regex` and the handwritten lexers match an identifier and
  look it up in a table of keywords.  With the keywords as rules, the method
  that re2c generates is larger than the 64 KB that Java allows.
- The other tools have their default table and code options.
