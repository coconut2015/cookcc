#!/bin/bash

source ../../../bin/settings.sh

# -eob on covers the end-of-buffer marker code, which is off by default
# for these ecs lexers
for v in *.xcc
do
	for eob in off on
	do
		echo testing $v with -eob $eob

		INPUT=test.input
		OUTPUT=${v%.xcc}.output
		DEBUGOUTPUT=${v%.xcc}.debugoutput

		cookcc -debug -eob $eob $v
		compile $v Lexer.java
		run Lexer $v $INPUT $OUTPUT 2>debugoutput
		diff debugoutput $DEBUGOUTPUT || testerror $v

		rm -f Lexer.java
		rm -f Lexer*.class
		rm -f output debugoutput
	done
done
