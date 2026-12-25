#!/bin/bash
#
# Checks that the functions that run a generated class fail when the output or
# the exit code is not the expected one.

source ../bin/settings.sh

# Checks that a call fails.  testerror ends the shell, so the call gets its own.
function check_fails ()
{
	if ("$@") > /dev/null; then
		testerror "$@"
	fi
}

compile Driver Driver.java

for f in run run2 run3
do
	echo testing $f

	$f Driver $f 0 expected.output
	check_fails $f Driver $f 0 other.output
	check_fails $f Driver $f 1 expected.output
done

# an exit code that is expected
for f in run2 run3
do
	$f Driver $f 1 exit1.output
	check_fails $f Driver $f 0 exit1.output
	check_fails $f Driver $f 2 exit1.output
	$f Driver $f "1 noline" exit1.output
done

rm -f Driver.class output
