#!/bin/bash

source ../bin/settings.sh

# Runs cookcc with the given arguments and records the exit code and the
# first line of its output.  The help text starts with the version, so its
# version line is skipped.
function check ()
{
	local skip=$1
	shift
	echo "### cookcc $*" >> output
	"$java" $COOKCC_JVM_OPTS -jar "${COOKCC}" "$@" > out 2>&1
	echo "exit=$?" >> output
	tail -n +$skip out | head -1 >> output
}

# Like check, but records all of the output, so that a stack trace after the
# error message shows up as a difference.
function check_all ()
{
	echo "### cookcc $*" >> output
	"$java" $COOKCC_JVM_OPTS -jar "${COOKCC}" "$@" > out 2>&1
	echo "exit=$?" >> output
	cat out >> output
}

echo testing cli.xcc
rm -f output

check 2
check 2 -help
check 1 cli.txt
check 1 -lexertable bad cli.xcc
check 1 -parsertable full cli.xcc
check 1 -lang nosuch cli.xcc
check 1 -lang xml cli.xcc
check 1 -quiet -lexertable FULL -parsertable Compressed cli.xcc
check_all -quiet -lexertable bad cli.xcc
check_all -quiet -unicode -lexertable full cli.xcc
check_all -d nosuchdir cli.xcc
check 1 -d
check_all -class 1x cli.xcc
check_all -quiet -public -lang plain cli.xcc
check_all -quiet cli.xcc -public
check 1 malformed.xcc
check_all unknowntag.xcc
check_all misplacedtag.xcc
check_all nosuch.xcc
check_all nosuch.y
check_all missingprod.y

diff output test.output > /dev/null || testerror cli.xcc

rm -f Lexer.java
rm -f out output
