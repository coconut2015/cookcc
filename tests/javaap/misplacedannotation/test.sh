#!/bin/bash

source ../../bin/settings.sh

v=Words.java
echo testing $v

cp Lexer.java.orig Lexer.java
cp InnerLexer.java.orig InnerLexer.java

apt $v
compile $v $v
run Words $v test.input test.output

# the generated class can come from a class file too
mkdir classes
mv Lexer*.class InnerLexer*.class classes
cp Lexer.java.orig Lexer.java
"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:classes" -sourcepath classes -s . $v || testerror "$v (class file)"
cmp -s Lexer.java Lexer.java.orig && testerror "$v (class file, nothing is generated)"
"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:classes" -sourcepath classes -s . $v || testerror "$v (class file, second time)"
rm -rf classes

# the same errors with -Aquiet
for option in -Alang=java -Aquiet; do
	echo testing Misplaced.java $option
	cp Lexer.java.orig Lexer.java
	"$javac" $COOKCC_JAVAC_OPTS -proc:only $option -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:." -s . Misplaced.java > output 2>&1
	code=$?
	if [ $code -ne 1 ] || ! diff --strip-trailing-cr output Misplaced.ccoutput; then
		testerror "Misplaced.java $option (exit code $code)"
	fi
	cmp Lexer.java Lexer.java.orig || testerror "Misplaced.java $option (Lexer.java is replaced)"
done

rm -f Lexer.java
rm -f InnerLexer.java
rm -f *.class
rm -f output
