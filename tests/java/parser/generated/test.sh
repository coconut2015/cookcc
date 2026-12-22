#!/bin/bash

source ../../../bin/settings.sh

nogenerated=""

v=../calc/calc.xcc
echo testing $v

cookcc $v
compile $v Lexer.java
run Lexer $v ../calc/test.input ../calc/calc.output
checkgenerated $v 'Lexer$Generated' Lexer.class 'Lexer$YYLexerTables.class' 'Lexer$YYParserTables.class' 'Lexer$YYParserSymbols.class' 'Lexer$YYParserState.class'

rm -f Lexer.java
rm -f Lexer*.class
rm -f output

# the class for positions is also marked
v=../position/position.xcc
echo testing $v

cookcc $v
compile $v Lexer.java
run3 Lexer $v ../position/position.input ../position/position.output
checkgenerated $v 'Lexer$Generated' Lexer.class 'Lexer$YYPosition.class' 'Lexer$YYParserState.class'

rm -f Lexer.java
rm -f Lexer*.class
rm -f output
