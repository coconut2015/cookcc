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

function checkerror
{
	echo testing $1 $2
	cp Lexer.java.orig Lexer.java
	"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:." -s . $1 $2 > ccoutput 2>&1 && testerror $1
	if [ "$(head -1 ccoutput | tr -d '\r')" != "$1:25: error: $3" ]; then
		cat ccoutput
		testerror $1
	fi
	cmp Lexer.java Lexer.java.orig || testerror "$1 (generated class)"
}

# an error if the tokens are needed, or if the token class is not an enum
advice="not known.  It needs @CookCCToken and has to be compiled together with this class."
checkerror Letters.java "" "The tokens of Token and their precedence are $advice"
checkerror Letters.java Other.java "The tokens of Token and their precedence are $advice"
checkerror Names.java Other.java "The tokens of Token are $advice"
checkerror NotEnum.java Other.java "Unable to find the token class java.lang.String"

rm -f Lexer.java ccoutput
rm -f *.class
rm -f output
