#!/bin/bash

# disable unicode testing for this one
export UNICODE=

source ../../bin/settings.sh

v=LexerState.java
echo testing $v

cp Lexer.java.orig Lexer.java

apt $v
compile $v $v
run LexerState $v test.input test.output

rm -f Lexer.java
rm -f *.class
rm -f output
