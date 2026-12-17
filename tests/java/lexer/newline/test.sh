#!/bin/bash

source ../../../bin/settings.sh

for v in *.xcc
do
	for table in ecs full compressed
	do
		for eob in off on
		do
			echo testing $v with -lexertable $table -eob $eob

			INPUT=test.input
			OUTPUT=${v%.xcc}.output

			cookcc -lexertable $table -eob $eob $v
			compile $v Lexer.java
			run Lexer $v $INPUT $OUTPUT

			rm -f Lexer.java
			rm -f Lexer*.class
			rm -f output
		done
	done
done
