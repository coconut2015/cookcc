#!/bin/bash
#
# Measures the lexers that build.sh made, after checking that they all return
# the same tokens.
#
# Usage: ./run.sh work_directory results_name [input file]
#
# JAVA_HOME	the JDK to measure with
# JMH_OPTS	JMH options (default: -f 3 -wi 2 -w 1 -i 3 -r 500ms)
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
if [ -n "$3" ]; then INPUTS="sql,`abspath "$3"`"; fi
JAVA="$JAVA_HOME/bin/java"
CP="$WORK/classes$SEP$WORK/lib/*"
# the same garbage collector on every JDK, and a stack for java.util.regex
JVM="-Xms2g -Xmx2g -Xss8m -XX:+UseParallelGC"

mkdir -p "$WORK/results"
"$JAVA" -cp "$CP" bench.Verify ${INPUTS/,/ } | tee "$OUT-verify.txt"
LEXERS=`"$JAVA" -cp "$CP" bench.Lexers`

"$JAVA" -cp "$CP" org.openjdk.jmh.Main -foe true CompareBench.scan ${JMH_OPTS:--f 3 -wi 2 -w 1 -i 3 -r 500ms} \
	-jvmArgs "$JVM" -prof gc -p lexer=$LEXERS -p input=$INPUTS -rf json -rff "$OUT-scan.json" > "$OUT-scan.log"
"$JAVA" -cp "$CP" org.openjdk.jmh.Main -foe true CompareBench.small ${JMH_OPTS:--f 3 -wi 2 -w 1 -i 3 -r 500ms} \
	-jvmArgs "$JVM" -prof gc -p lexer=$LEXERS -rf json -rff "$OUT-small.json" > "$OUT-small.log"

# one lexer after the other in each round, so that a change in the load of the
# computer affects all of them
for ((i = 0; i < ${STARTS:-15}; ++i)); do
	for lexer in ${LEXERS//,/ }; do
		echo "$lexer `"$JAVA" -cp "$CP" bench.Startup $lexer`"
	done
done > "$OUT-startup.txt"

HERE=`dirname "$0"`
REPORT=`abspath "$HERE/report.py"`
python3 "$REPORT" "$WORK" "$2" 2> /dev/null || python "$REPORT" "$WORK" "$2"
