#!/bin/bash

source ../../../bin/settings.sh

for v in *.xcc
do
	for tables in ecs compressed
	do
		echo testing $v with $tables tables

		INPUT=${v%.xcc}.input
		OUTPUT=${v%.xcc}.output

		cookcc -lexertable $tables -eob off -parsertable $tables $v
		compile $v Lexer.java
		run3 Lexer $v $INPUT $OUTPUT

		rm -f Lexer.java
		rm -f Lexer*.class
		rm -f output
	done
done
