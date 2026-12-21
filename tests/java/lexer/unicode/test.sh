#!/bin/bash

# The bytes-*.xcc tests need byte mode, and the others set character mode
# themselves (unicode="true" or -unicode).
export UNICODE=

source ../../../bin/settings.sh

# Like run, but with a Latin-1 default charset.  The generated main () opens
# its input as UTF-8 whatever the default charset is, so the output must not
# change.
function run_latin1 ()
{
	"$java" -Dfile.encoding=ISO-8859-1 $(gen_coverage_opts "$2") -cp . $1 $3 > output || testerror $2
	diff output $4 > /dev/null || testerror $2
}

function clean ()
{
	rm -f Lexer.java
	rm -f Lexer*.class
	rm -f output
}

for v in unicode-*.xcc
do
	echo testing $v

	cookcc $v
	compile $v Lexer.java
	run Lexer $v test.input unicode.output
	clean
done

# Java code for a Unicode lexer cannot use the full table
v=fulltable.xcc
echo testing $v
"$java" $COOKCC_JVM_OPTS -jar "${COOKCC}" $v > ccoutput 2>&1 && testerror "$v (no error)"
[ "$(cat ccoutput)" = "error: invalid lexer table: full.  A Unicode lexer in Java cannot use the full table; use ecs or compressed." ] || { cat ccoutput; testerror $v; }
rm -f ccoutput
[ -e Lexer.java ] && testerror "$v (Lexer.java)"

v=wholechars.xcc
for table in ecs compressed
do
	for eob in on off
	do
		echo testing $v with $table table, eob $eob

		cookcc -lexertable $table -eob $eob $v
		compile $v Lexer.java
		run Lexer $v wholechars.input wholechars.output
		clean
	done
done

for v in bytes-*.xcc
do
	echo testing $v

	cookcc $v
	compile $v Lexer.java
	run Lexer $v bytes.input bytes.output
	clean
done

v=include.xcc
echo testing $v
cookcc -unicode $v
compile $v Lexer.java
run_latin1 Lexer $v include.input include.output
clean

v=linemode.xcc
echo testing $v
cookcc $v
compile $v Lexer.java
run_latin1 Lexer $v linemode.input linemode.output
clean
