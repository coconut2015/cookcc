# Lexer benchmark

`bench.sh` compares the speed of the lexers that two CookCC jars generate for
`sql.xcc` (about 150 SQL keywords plus identifiers, numbers, strings, comments
and operators).  It is not part of the test suite.

```
./bench.sh old/cookcc.jar dist/cookcc-1.0.0-SNAPSHOT.jar 3
```

For each lexer table format (ecs, full, compressed) and for two inputs, it
prints the average time of a 64 MB pass for each jar (`a` is the first jar),
once per JVM run:

- `short`: typical SQL with short tokens, plus some literal `\0` characters.
- `long`: long comments, string literals and identifiers, plus some `\0`.

It stops with `MISMATCH` if the two lexers produce different tokens.
