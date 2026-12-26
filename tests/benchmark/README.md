# Lexer benchmark

`bench.sh` compares the speed of the lexers that two CookCC jars generate for
`sql.xcc` (about 220 SQL keywords plus identifiers, numbers, strings, comments
and operators).  It is not part of the test suite.

```
./bench.sh old/cookcc.jar dist/cookcc-1.0.0-SNAPSHOT.jar 3
```

For each lexer table format (ecs, full, compressed) and for two inputs, it
prints the average time of a 64 MB pass for each jar (`a` is the first jar),
once per JVM run:

- `short`: typical SQL with short tokens.
- `long`: long comments, string literals and identifiers.

Neither input has a `\0`: lexer input is almost always text.  The tests in
`tests/java/lexer/nulchar` check `\0` handling for correctness.

To time real text instead, build an input with `make_corpus.py` and pass it as
the fourth argument.  It joins ASCII Python scripts, Markdown and Java code,
about a third of the size each:

```
python3 make_corpus.py /tmp/corpus.txt 64 /usr/lib/python3.13 <markdown dir> <java source dir>
./bench.sh old/cookcc.jar dist/cookcc-1.0.0-SNAPSHOT.jar 3 /tmp/corpus.txt
```

It stops with `MISMATCH` if the two lexers produce different tokens.  Each rule
of `sql.xcc` returns a different token.

`OPTS_A` and `OPTS_B` add CookCC options for the first and second jar.  A lexer
with `-unicode` reads the input as UTF-8.  To
compare the lexers with and without the end-of-buffer marker using one jar:

```
OPTS_A="-eob off" OPTS_B="-eob on" ./bench.sh dist/cookcc-1.0.0-SNAPSHOT.jar dist/cookcc-1.0.0-SNAPSHOT.jar 3 /tmp/corpus.txt
```

To compare CookCC with JFlex, ANTLR, JavaCC, re2c and `java.util.regex`, see
[compare](compare/README.md).
To compare the parsers of CookCC with those of CUP, Bison, BYACC/J, ANTLR and
JavaCC, see [compare-parsers](compare-parsers/README.md).
