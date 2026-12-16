#!/bin/bash

source ../../../bin/settings.sh

for v in *.xcc
do
	for eob in on off
	do
		echo testing $v with -eob $eob

		INPUT=test.input
		OUTPUT=${v%.xcc}.output

		cookcc -eob $eob $v
		compile $v Lexer.java
		run Lexer $v $INPUT $OUTPUT

		rm -f Lexer.java
		rm -f Lexer*.class
		rm -f output
	done
done
