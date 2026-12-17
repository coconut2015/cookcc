#!/bin/bash

source ../../../bin/settings.sh

v=position.xcc
for table in ecs compressed
do
	echo testing $v with -parsertable $table

	cookcc -parsertable $table $v
	compile $v Lexer.java
	run3 Lexer $v position.input position.output

	rm -f Lexer.java
	rm -f Lexer*.class
	rm -f output
done
