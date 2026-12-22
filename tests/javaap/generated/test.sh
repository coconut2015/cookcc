#!/bin/bash

source ../../bin/settings.sh

anogenerated=""

v=Calculator.java
echo testing $v

cp ../calc/Calculator.java .
cp ../calc/Parser.java.orig Parser.java

apt $v
compile $v $v
run Calculator $v ../calc/test.input ../calc/test.output
checkgenerated $v org/yuanheng/cookcc/Generated Parser.class 'Parser$YYLexerTables.class' 'Parser$YYParserTables.class' 'Parser$YYParserSymbols.class' 'Parser$YYParserState.class'

rm -f Calculator.java
rm -f Parser.java
rm -f *.class
rm -f output
