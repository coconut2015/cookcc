#!/bin/bash

source ../../../bin/settings.sh

function testposition ()
{
	v=$1
	shift
	echo testing $v with $@

	cookcc $@ $v
	compile $v Lexer.java
	run Lexer $v ${v%.xcc}.input ${v%.xcc}.output

	rm -f Lexer.java
	rm -f Lexer*.class
	rm -f output
}

# LexerPositionTest covers more combinations
testposition position.xcc -eob off -lexertable ecs
testposition position.xcc -eob on -lexertable full
testposition position.xcc -eob on -lexertable compressed -unicode
testposition linemode.xcc -eob off
testposition reset.xcc -eob off
testposition reset.xcc -eob on
testposition reset.xcc -eob on -lexertable full
testposition change.xcc -eob off
testposition change.xcc -eob on -lexertable compressed
