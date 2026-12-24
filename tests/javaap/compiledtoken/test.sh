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

# an error if the names of the tokens can be needed, or if it is not an enum
for g in "Names.java:25" "Letters.java:25" "NotEnum.java:25"
do
	v=${g%:*}
	echo testing $v
	cp Lexer.java.orig Lexer.java
	"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:." -s . $v Other.java > ccoutput 2>&1 && testerror $v
	if [[ "$(head -1 ccoutput | tr -d '\r')" != "$g: error: Unable to find the token class "* ]]; then
		cat ccoutput
		testerror $v
	fi
	cmp Lexer.java Lexer.java.orig || testerror "$v (generated class)"
done

rm -f Lexer.java ccoutput
rm -f *.class
rm -f output
