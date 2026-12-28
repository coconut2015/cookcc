#!/bin/bash
#
# Downloads the other tools, generates all of the parsers and compiles them.
#
# Usage: ./build.sh cookcc.jar work_directory
#
# JAVA_HOME	the JDK to compile with (8 or later)
# JAVA11_HOME	JDK 11 or later, to run the ANTLR tool (default: JAVA_HOME)
# BISON		the bison command, version 3.8 or later (default: bison)
# BYACCJ	the byaccj command, version 1.15 (default: byaccj)

set -e -o pipefail

abspath ()
{
	if command -v cygpath > /dev/null; then cygpath -am "$1"; else realpath -m "$1"; fi
}

SEP=:
if command -v cygpath > /dev/null; then SEP=";"; fi

JAR=`abspath "$1"`
WORK=`abspath "$2"`
HERE=`dirname "$0"`
HERE=`abspath "$HERE"`
BISON=${BISON:-bison}
BYACCJ=${BYACCJ:-byaccj}
JAVA="$JAVA_HOME/bin/java"
JAVA11="${JAVA11_HOME:-$JAVA_HOME}/bin/java"

mkdir -p "$WORK"
if [ ! -d "$WORK/lib" ]; then
	mvn -q -B -f "$HERE/pom.xml" dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory="$WORK/lib"
fi
LIB="$WORK/lib"

rm -rf "$WORK/java" "$WORK/grammars" "$WORK/classes"
python3 -B "$HERE/gen.py" "$WORK" 2> /dev/null || python -B "$HERE/gen.py" "$WORK"
cd "$WORK"

for table in ecs compressed; do
	for variant in none tree; do
		"$JAVA" -jar "$JAR" -quiet -public -parsertable $table -class cookcc$variant$table.Sql -d java grammars/cookcc$variant.xcc
	done
	"$JAVA" -jar "$JAR" -quiet -public -unicode -lexertable $table -parsertable $table -class cookcctext$table.Sql -d java grammars/cookcctext.xcc
done
# the annotated classes, which extend the classes that CookCC generates
"$JAVA_HOME/bin/javac" -proc:only -implicit:none -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -Aquiet -Ad=java \
	-cp "$JAR${SEP}java" java/annotations*/SqlGrammar.java "$HERE"/src/{Node,NodeList,Tree}.java
for variant in none tree; do
	mkdir -p java/cup$variant java/bison$variant java/byacc$variant
	"$JAVA" -cp "$LIB/*" java_cup.Main -destdir java/cup$variant -parser Parser -symbols sym -nopositions -nosummary \
		-nowarn grammars/cup$variant.cup
	$BISON -o java/bison$variant/Parser.java grammars/bison$variant.y
	(cd java/byacc$variant && $BYACCJ -J -Jclass=Parser -Jpackage=byacc$variant -Jsemantic=Object -Jnorun -Jnoconstruct -Jnodebug \
		../../grammars/byacc$variant.y)
done
for tool in Cup Bison Byacc; do
	"$JAVA" -cp "$LIB/*" jflex.Main --quiet -d java/jflexsql grammars/${tool}Lexer.flex
done
for variant in none tree text; do
	mkdir -p java/javacc$variant
	"$JAVA" -cp "$LIB/javacc-7.0.13.jar" javacc -OUTPUT_DIRECTORY=java/javacc$variant grammars/javacc$variant.jj > javacc-$variant.log 2>&1 \
		|| { cat javacc-$variant.log; exit 1; }
done
mkdir -p java/antlrsql
ANTLR="org.antlr.v4.Tool -no-listener -package antlrsql -Xexact-output-dir -lib java/antlrsql -o java/antlrsql"
"$JAVA11" -cp "$LIB/*" $ANTLR grammars/SqlLexer.g4
"$JAVA11" -cp "$LIB/*" $ANTLR grammars/SqlNone.g4 grammars/SqlTree.g4

mkdir classes
find java "$HERE/src" -name '*.java' > sources.txt
"$JAVA_HOME/bin/javac" -nowarn -d classes -cp "$LIB/*$SEP$JAR" @sources.txt
