#!/bin/bash
#
# Measures the lexers that build.sh made, after checking that they all return
# the same tokens.
#
# Usage: ./run.sh work_directory results_name [input file]
#
# JAVA_HOME	the JDK to measure with
# ROUNDS	number of JVMs for each time (default: 5)
# JMH_OPTS	JMH options (default: -wi 2 -w 1 -i 3 -r 1, and half of
#		the time for the short statement)
# STARTS	number of JVMs for the startup time (default: 15)

set -e -o pipefail

abspath ()
{
	if command -v cygpath > /dev/null; then cygpath -am "$1"; else realpath -m "$1"; fi
}

SEP=:
if command -v cygpath > /dev/null; then SEP=";"; fi

WORK=`abspath "$1"`
OUT="$WORK/results/$2"
INPUTS=sql
if [ -n "$3" ]; then
	INPUT=`abspath "$3"`
	# the results of each input are stored by its file name
	if [ "`basename "$INPUT"`" = sql ]; then
		echo "error: rename the input file, sql is the name of the built-in input" >&2
		exit 1
	fi
	INPUTS="sql,$INPUT"
fi
JAVA="$JAVA_HOME/bin/java"
CP="$WORK/classes$SEP$WORK/lib/*"
# the same garbage collector on every JDK, and a stack for java.util.regex
JVM="-Xms2g -Xmx2g -Xss8m -XX:+UseParallelGC"

mkdir -p "$WORK/results"
"$JAVA" -cp "$CP" bench.Verify ${INPUTS/,/ } | tee "$OUT-verify.txt"
LEXERS=`"$JAVA" -cp "$CP" bench.Lexers`

# measure benchmark file_name inputs [JMH options]
measure ()
{
	local bench="$1" file="$OUT-$2" inputs="$3"
	shift 3
	"$JAVA" -cp "$CP" org.openjdk.jmh.Main -foe true "$bench" "$@" -jvmArgs "$JVM" \
		-p lexer=$LEXERS -p input=$inputs -rf json -rff "$file.json" > "$file.log"
}

rm -f "$OUT"-time-*.json
# Every round measures each lexer in a new JVM, so that a change in the load of
# the computer affects all of them.
for ((i = 1; i <= ${ROUNDS:-5}; ++i)); do
	measure CompareBench.scan time-scan-$i $INPUTS -f 1 ${JMH_OPTS:--wi 2 -w 1 -i 3 -r 1}
	measure CompareBench.small time-small-$i sql -f 1 ${JMH_OPTS:--wi 2 -w 500ms -i 3 -r 500ms}
done
"$JAVA" -cp "$CP" -Xss8m bench.Memory ${INPUTS/,/ } > "$OUT-memory.txt"

for ((i = 0; i < ${STARTS:-15}; ++i)); do
	for lexer in ${LEXERS//,/ }; do
		echo "$lexer `"$JAVA" -cp "$CP" bench.Startup $lexer`"
	done
done > "$OUT-startup.txt"

HERE=`dirname "$0"`
REPORT=`abspath "$HERE/report.py"`
python3 "$REPORT" "$WORK" "$2" 2> /dev/null || python "$REPORT" "$WORK" "$2"
