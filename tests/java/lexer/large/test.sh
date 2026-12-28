#!/bin/bash

source ../../../bin/settings.sh

for v in *.xcc
do
	for options in "-lexertable ecs -eob off" "-lexertable compressed -eob on" "-lexertable full -eob on" "-lexertable ecs -eob off -unicode"
	do
		echo testing $v with $options

		INPUT=${v%.xcc}.input
		OUTPUT=${v%.xcc}.output

		cookcc $options $v
		grep -q "private int yyLexActions2 (int yyCase)" Lexer.java || testerror $v
		compile $v Lexer.java
		run Lexer $v $INPUT $OUTPUT

		rm -f Lexer.java
		rm -f Lexer*.class
		rm -f output
	done
done
