#!/bin/bash

source ../../../bin/settings.sh

for v in *.xcc
do
	echo testing $v

	# a test uses its own input when it has one
	INPUT=${v%.xcc}.input
	if [ ! -f $INPUT ]; then
		INPUT=test.input
	fi
	OUTPUT=${v%.xcc}.output
	DEBUGOUTPUT=${v%.xcc}.debugoutput

	cookcc -debug $v
	compile $v Lexer.java
	run Lexer $v $INPUT $OUTPUT 2>debugoutput
	diff debugoutput $DEBUGOUTPUT || testerror $v

	rm -f Lexer.java
	rm -f Lexer*.class
	rm -f output debugoutput
done
