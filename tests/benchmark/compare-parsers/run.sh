#!/bin/bash
#
# Measures the parsers that build.sh made, after checking that they all build
# the same trees.
#
# Usage: ./run.sh work_directory results_name
#
# JAVA_HOME	the JDK to measure with
# ROUNDS	number of JVMs for each time (default: 5)
# JMH_OPTS	JMH options (default: -wi 6 -w 1 -i 3 -r 1)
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
JAVA="$JAVA_HOME/bin/java"
CP="$WORK/classes$SEP$WORK/lib/*"
# the same garbage collector on every JDK
JVM="-Xms2g -Xmx2g -XX:+UseParallelGC"

mkdir -p "$WORK/results"
"$JAVA" -cp "$CP" bench.Verify | tee "$OUT-verify.txt"
PARSERS=`"$JAVA" -cp "$CP" bench.Parsers | tr -d '\r'`

# measure file_name parsers benchmarks JVM_options
measure ()
{
	"$JAVA" -cp "$CP" org.openjdk.jmh.Main -foe true "CompareBench.($3)" -f 1 ${JMH_OPTS:--wi 6 -w 1 -i 3 -r 1} \
		-jvmArgs "$4" -p parser=$2 -rf json -rff "$OUT-$1.json" > "$OUT-$1.log"
}

rm -f "$OUT"-time-*.json "$OUT"-huge-*.json
# CUP needs about 4 seconds on JDK 8 until all of it is compiled.
# Every round measures each parser in a new JVM, so that a change in the load of
# the computer affects all of them.
for ((i = 1; i <= ${ROUNDS:-5}; ++i)); do
	measure time-$i $PARSERS "none|tree|text|small" "$JVM"
	# the method with the actions of CUP is too large for the JIT compiler
	measure huge-$i cup "tree|text|small" "$JVM -XX:-DontCompileHugeMethods"
done
"$JAVA" -cp "$CP" $JVM bench.Memory > "$OUT-memory.txt"

for ((i = 0; i < ${STARTS:-15}; ++i)); do
	for parser in ${PARSERS//,/ }; do
		time=`"$JAVA" -cp "$CP" bench.Startup $parser`
		echo "$parser $time"
	done
done > "$OUT-startup.txt"

HERE=`dirname "$0"`
REPORT=`abspath "$HERE/report.py"`
python3 -B "$REPORT" "$WORK" "$2" 2> /dev/null || python -B "$REPORT" "$WORK" "$2"
