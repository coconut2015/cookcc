#!/bin/bash

source ../../../bin/settings.sh

for v in *.xcc
do
	for table in ecs full compressed
	do
		echo testing $v with -lexertable $table

		INPUT=test.input
		OUTPUT=${v%.xcc}.output

		cookcc -lexertable $table $v
		compile $v Lexer.java
		run Lexer $v $INPUT $OUTPUT

		rm -f Lexer.java
		rm -f Lexer*.class
		rm -f output
	done
done
