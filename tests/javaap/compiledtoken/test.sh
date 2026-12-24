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

# a warning if the names of the tokens are needed
for g in "Names.java:27" "Letters.java:25"
do
	v=${g%:*}
	for other in "" Other.java
	do
		echo testing $v
		cp Lexer.java.orig Lexer.java
		"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:." -s . $v $other > ccoutput 2>&1 || testerror "$v (exit code)"
		if [ "$(grep -c "warning: The tokens of" ccoutput)" != "1" ] ||
			[ "$(head -1 ccoutput | tr -d '\r')" != "$g: warning: The tokens of Token are not known.  It needs @CookCCToken and has to be compiled together with this class." ]; then
			cat ccoutput
			testerror $v
		fi
	done
done

rm -f Lexer.java ccoutput
rm -f *.class
rm -f output
