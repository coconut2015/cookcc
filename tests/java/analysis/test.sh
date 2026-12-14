#!/bin/bash

source ../../bin/settings.sh

for v in *.xcc
do
	echo testing $v

	cookcc -lexeranalysis -analysis $v
	diff cookcc_lexer_analysis.txt ${v%.xcc}.lexeranalysis > /dev/null || testerror $v
	diff cookcc_parser_analysis.txt ${v%.xcc}.analysis > /dev/null || testerror $v

	rm -f Lexer.java
	rm -f cookcc_lexer_analysis.txt cookcc_parser_analysis.txt
done
