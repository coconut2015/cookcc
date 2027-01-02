#!/bin/bash

source ../../bin/settings.sh

v=Words.java
echo testing $v

cp Lexer.java.orig Lexer.java
cp InnerLexer.java.orig InnerLexer.java

apt $v
compile $v $v
run Words $v test.input test.output

# no warnings with -Aquiet
"$javac" $COOKCC_JAVAC_OPTS -proc:only -Aquiet -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:." -s . $v > output 2>&1 || testerror $v -Aquiet
if [ `sizeof output` -ne 0 ]; then
	cat output
	testerror $v -Aquiet
fi

rm -f Lexer.java
rm -f InnerLexer.java
rm -f *.class
rm -f output
