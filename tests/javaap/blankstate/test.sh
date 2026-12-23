#!/bin/bash

source ../../bin/settings.sh

v=BlankState.java
echo testing $v

cp Lexer.java.orig Lexer.java

apt $v
compile $v $v
run BlankState $v test.input test.output

rm -f Lexer.java
rm -f *.class
rm -f output
