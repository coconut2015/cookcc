#!/bin/bash

# The bytes-*.xcc tests need byte mode, and the others set character mode
# themselves (unicode="true" or -unicode).
export UNICODE=

source ../../../bin/settings.sh

# Like run, but the generated main () opens its input with the platform
# charset, so make that UTF-8.
function run_utf8 ()
{
	"$java" -Dfile.encoding=UTF-8 $(gen_coverage_opts "$2") -cp . $1 $3 > output || testerror $2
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
run_utf8 Lexer $v include.input include.output
clean

v=linemode.xcc
echo testing $v
cookcc $v
compile $v Lexer.java
run_utf8 Lexer $v linemode.input linemode.output
clean
