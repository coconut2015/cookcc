#!/bin/bash

source ../../../bin/settings.sh

v=tokenname.xcc
for table in ecs compressed
do
	echo testing $v with -parsertable $table

	cookcc -parsertable $table $v
	compile $v Lexer.java
	run3 Lexer $v tokenname.input tokenname.output

	rm -f Lexer.java
	rm -f Lexer*.class
	rm -f output
done
