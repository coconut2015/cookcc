#!/bin/bash

source ../../bin/settings.sh

v=Positions.java
echo testing $v

cp Lexer.java.orig Lexer.java

apt $v
compile $v $v
run Positions $v test.input test.output

rm -f Lexer.java

v=Sums.java
echo testing $v

cp Parser.java.orig Parser.java

apt $v
compile $v $v
run Sums $v sums.input sums.output

rm -f Parser.java
rm -f *.class
rm -f output
