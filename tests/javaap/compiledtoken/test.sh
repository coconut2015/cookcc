#!/bin/bash

source ../../bin/settings.sh

v=Words.java
echo testing $v

"$javac" -proc:none -cp "$COOKCC" -d . lib/Token.java || testerror lib/Token.java

for other in "" Other.java
do
	cp Lexer.java.orig Lexer.java
	apt $v $other
	compile $v $v
	run Words $v test.input test.output
	rm -f Lexer.java Words.class Lexer*.class
done

# the names of the tokens need the source of the enum
cp Lexer.java.orig Lexer.java
for other in "" Other.java
do
	echo testing BadNames.java
	"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:." -s . BadNames.java $other > ccoutput 2>&1 && testerror BadNames.java
	if [ "$(head -1 ccoutput | tr -d '\r')" != "BadNames.java:11: error: The tokens of Token are not known.  Compile it together with this class." ]; then
		cat ccoutput
		testerror BadNames.java
	fi
done
cmp Lexer.java Lexer.java.orig || testerror "BadNames.java (generated class)"

rm -f Lexer.java ccoutput
rm -f *.class
rm -f output
