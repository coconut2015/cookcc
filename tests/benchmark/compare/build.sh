#!/bin/bash
#
# Downloads the other tools, generates all of the lexers and compiles them.
#
# Usage: ./build.sh cookcc.jar work_directory
#
# JAVA_HOME	the JDK to compile with (8 or later)
# JAVA11_HOME	JDK 11 or later, to run the ANTLR tool (default: JAVA_HOME)
# RE2C		the re2c command, version 4 or later (default: re2c)

set -e -o pipefail

abspath ()
{
	if command -v cygpath > /dev/null; then cygpath -am "$1"; else realpath -m "$1"; fi
}

JAR=`abspath "$1"`
WORK=`abspath "$2"`
HERE=`dirname "$0"`
HERE=`abspath "$HERE"`
RE2C=${RE2C:-re2c}
JAVA="$JAVA_HOME/bin/java"
JAVA11="${JAVA11_HOME:-$JAVA_HOME}/bin/java"

mkdir -p "$WORK"
if [ ! -d "$WORK/lib" ]; then
	mvn -q -B -f "$HERE/pom.xml" dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory="$WORK/lib"
fi
LIB="$WORK/lib"

rm -rf "$WORK/java" "$WORK/grammars" "$WORK/classes"
python3 "$HERE/gen.py" "$WORK" 2> /dev/null || python "$HERE/gen.py" "$WORK"
cd "$WORK"

for table in ecs full compressed; do
	"$JAVA" -jar "$JAR" -quiet -public -lexertable $table -class cookccbyte$table.Sql -d java grammars/sql.xcc
done
for table in ecs compressed; do
	"$JAVA" -jar "$JAR" -quiet -public -unicode -lexertable $table -class cookccchar$table.Sql -d java grammars/sql.xcc
done
"$JAVA" -cp "$LIB/*" jflex.Main --quiet -d java/jflexsql grammars/Sql.flex
mkdir -p java/javaccsql
"$JAVA11" -cp "$LIB/*" org.antlr.v4.Tool -no-listener -package antlrsql -Xexact-output-dir -o java/antlrsql grammars/AntlrSql.g4
"$JAVA" -cp "$LIB/javacc-7.0.13.jar" javacc -OUTPUT_DIRECTORY=java/javaccsql grammars/Sql.jj > javacc.log
for encoding in byte char; do
	option=
	if [ $encoding = char ]; then option=--utf-16; fi
	$RE2C --lang java -i --no-generation-date $option grammars/re2c$encoding.re -o java/re2c$encoding/Sql.java
done

mkdir classes
find java "$HERE/src" -name '*.java' > sources.txt
"$JAVA_HOME/bin/javac" -nowarn -d classes -cp "$LIB/*" @sources.txt
