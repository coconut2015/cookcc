#!/bin/bash

source ../bin/settings.sh

# Writes XTX (-lang xtx) for grammars with each kind of table and compares it
# with the expected .xtx files.  The generator attribute holds the CookCC
# version, so it is left out.  Warnings and errors go into the XTX, so
# nothing may be printed on stderr, and an error gives exit code 1.
function xtx ()
{
	local expected=$1
	local code=$2
	shift 2
	echo "testing $expected"
	"$java" $COOKCC_JVM_OPTS -jar "${COOKCC}" -lang xtx "$@" > out 2> err
	local status=$?
	[ "$status" = "$code" ] || { echo "exit code $status, not $code"; testerror "$expected"; }
	[ -s err ] && { cat err; testerror "$expected"; }
	sed 's/ generator="[^"]*"//' out > out.norm
	diff -u "$expected" out.norm || testerror "$expected"
	rm -f out err out.norm
}

calc=../java/parser/calc/calc.xcc
xtx calc-full.xtx 0 -lexertable full -parsertable ecs $calc
xtx calc-ecs.xtx 0 -lexertable ecs -parsertable compressed $calc
xtx calc-compressed.xtx 0 -lexertable compressed -parsertable compressed -eob off $calc
xtx calc-unicode.xtx 0 -unicode -doctype $calc
xtx features.xtx 0 features.xcc
xtx utf8.xtx 0 utf8.xcc
xtx parser.xtx 0 parser.xcc
xtx parser-quiet.xtx 0 -quiet parser.xcc
xtx unfinished.xtx 0 unfinished.xcc
xtx error-pattern.xtx 1 error-pattern.xcc
xtx error-shortcut.xtx 1 error-shortcut.xcc
xtx error-rhs.xtx 1 error-rhs.xcc
xtx error-rhs-syntax.xtx 1 error-rhs-syntax.xcc
xtx error-xml.xtx 1 error-xml.xcc
xtx error-unfinished.xtx 1 error-unfinished.xcc
xtx error-states.xtx 1 error-states.xcc
xtx error-nfa.xtx 1 error-nfa.xcc
xtx error-utf8.xtx 1 error-utf8.xcc

# with -o, the XTX goes to the file, also on an error
echo "testing -o"
"$java" $COOKCC_JVM_OPTS -jar "${COOKCC}" -lang xtx -o out.xtx error-rhs.xcc > out 2>&1
[ $? = 1 ] && [ ! -s out ] || testerror "-o"
sed 's/ generator="[^"]*"//' out.xtx | diff -u error-rhs.xtx - || testerror "-o"
rm -f out out.xtx

# Java options are not options of -lang xtx: an error on stderr
echo "testing -class"
"$java" $COOKCC_JVM_OPTS -jar "${COOKCC}" -lang xtx -class Foo $calc > out 2>&1
[ $? = 1 ] || testerror "-class"
diff -u - out <<'END' || testerror "-class"
error: -class is not an option of CookCC or of -lang xtx.
END
rm -f out
