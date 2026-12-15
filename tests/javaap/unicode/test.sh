#!/bin/bash

# Words.java sets unicode = true itself.
export UNICODE=

source ../../bin/settings.sh

v=Words.java
echo testing $v

cp Lexer.java.orig Lexer.java

apt $v
compile $v $v
run Words $v ../../java/lexer/unicode/test.input test.output

rm -f Lexer.java
rm -f *.class
rm -f output
