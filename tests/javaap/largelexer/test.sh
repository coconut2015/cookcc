#!/bin/bash

source ../../bin/settings.sh

v=LargeLexer.java
echo testing $v

cp Parser.java.orig Parser.java

apt $v
grep -q "private int yyLexActions2 (int yyCase)" Parser.java || testerror $v
compile $v $v
run LargeLexer $v test.input test.output

rm -f Parser.java
rm -f *.class
rm -f output
