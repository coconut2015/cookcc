#!/bin/bash

source ../../../bin/settings.sh

# -eob on covers the end-of-buffer marker code, which is off by default
# for these ecs lexers
for v in *.xcc
do
	for eob in off on
	do
		echo testing $v with -eob $eob

		# a test uses its own input when it has one
		INPUT=${v%.xcc}.input
		if [ ! -f $INPUT ]; then
			INPUT=test.input
		fi
		OUTPUT=${v%.xcc}.output

		cookcc -eob $eob $v
		compile $v Lexer.java
		run Lexer $v $INPUT $OUTPUT

		rm -f Lexer.java
		rm -f Lexer*.class
		rm -f output
	done
done
