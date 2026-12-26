#!/bin/bash
#
# Compares the speed of the lexers that two CookCC jars generate for sql.xcc.
#
# Usage: ./bench.sh old.jar new.jar [runs] [input file]
#
# Uses $JAVA_HOME if set.  For each lexer table format and for short and long
# tokens, prints the average time per 64 MB pass of each jar's lexer, for
# several separate JVM runs.
#
# OPTS_A and OPTS_B add CookCC options for each jar.  To compare the lexers
# with and without the end-of-buffer marker using one jar:
#
#	OPTS_A="-eob off" OPTS_B="-eob on" ./bench.sh cookcc.jar cookcc.jar

set -e -o pipefail

JAR_A=`realpath "$1"`
JAR_B=`realpath "$2"`
RUNS=${3:-3}
INPUTS=(short long)
if [ -n "$4" ]; then
	INPUTS=("`realpath "$4"`")
fi
DIR=`dirname "$(realpath "$0")"`

if [ -n "$JAVA_HOME" ]; then
	JAVA="$JAVA_HOME/bin/java"
	JAVAC="$JAVA_HOME/bin/javac"
else
	JAVA=java
	JAVAC=javac
fi

WORK=`mktemp -d`
trap "rm -rf $WORK" EXIT

for table in ecs full compressed; do
	# Java code for a Unicode lexer cannot use the full table
	if [ $table = full ]; then
		case " "`echo $OPTS_A $OPTS_B`" " in
		*" -unicode "*) continue ;;
		esac
	fi
	rm -rf "$WORK"/*
	mkdir -p "$WORK/gen/a" "$WORK/gen/b" "$WORK/classes"
	for v in a b; do
		if [ $v = a ]; then jar="$JAR_A"; opts="$OPTS_A"; else jar="$JAR_B"; opts="$OPTS_B"; fi
		"$JAVA" -jar "$jar" -quiet $opts -public -class Sql -lexertable $table -d "$WORK/gen/$v" "$DIR/sql.xcc"
		(echo "package $v;"; cat "$WORK/gen/$v/Sql.java") > "$WORK/gen/$v/Sql.java.tmp"
		mv "$WORK/gen/$v/Sql.java.tmp" "$WORK/gen/$v/Sql.java"
		# a Unicode lexer reads characters, not bytes
		input="new java.io.ByteArrayInputStream (data)"
		case " "`echo $opts`" " in
		*" -unicode "*) input="new java.io.InputStreamReader ($input, \"UTF-8\")" ;;
		esac
		cat > "$WORK/gen/$v/Input.java" <<-EOF
			package $v;
			public class Input
			{
			    public static void set (Sql lexer, byte[] data) throws java.io.IOException
			    {
			        lexer.setInput ($input);
			    }
			}
		EOF
	done
	"$JAVAC" -nowarn -d "$WORK/classes" "$WORK"/gen/[ab]/*.java "$DIR/LexerBench.java" 2>&1 | { grep -v '^Note:' || true; }
	for tokens in "${INPUTS[@]}"; do
		for ((i = 0; i < RUNS; ++i)); do
			# not in the echo, which would hide the exit code
			result=`"$JAVA" -Xmx2g -cp "$WORK/classes" LexerBench "$tokens" 12` || { echo "$table: $result"; exit 1; }
			echo "$table `basename "$tokens"`: $result"
		done
	done
done
