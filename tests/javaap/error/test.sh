#!/bin/bash

source ../../bin/settings.sh

# Runs the annotation processor on a grammar with an error.  javac must exit
# with 1, and its first line of output must be the expected error.
function apt_error ()
{
	local v=$1
	local expected=$2
	echo testing $v
	"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:." -s . $v > ccoutput 2>&1
	local code=$?
	if [ $code -ne 1 ]; then
		cat ccoutput
		testerror "$v (exit code $code)"
	fi
	if [ "$(head -1 ccoutput | tr -d '\r')" != "$expected" ]; then
		cat ccoutput
		testerror $v
	fi
	rm -f ccoutput
}

# Runs the annotation processor on a grammar with several errors.  They must be
# on exactly the given lines, in that order.
function apt_error_lines ()
{
	local v=$1
	shift
	"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:." -s . $v > ccoutput 2>&1
	local lines=$(tr -d '\r' < ccoutput | sed -n "s/^$v:\([0-9]*\): error: .*/\1/p" | tr '\n' ' ')
	if [ "$lines" != "$* " ]; then
		cat ccoutput
		testerror "$v (errors on lines $lines)"
	fi
	rm -f ccoutput
}

# Like apt_error, but the output must be the error alone, without a stack
# trace after it.
function apt_error_only ()
{
	local v=$1
	local expected=$2
	echo testing $v
	"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:." -s . $v > ccoutput 2>&1
	local code=$?
	if [ $code -ne 1 ]; then
		cat ccoutput
		testerror "$v (exit code $code)"
	fi
	if [ "$(tr -d '\r' < ccoutput | grep -c '^\s*at ')" != "0" ] || [ "$(grep -c "error:" ccoutput)" != "1" ] || ! grep -qF "$expected" ccoutput; then
		cat ccoutput
		testerror $v
	fi
	rm -f ccoutput
}

cp Lexer.java.orig Lexer.java
cp Parser.java.orig Parser.java

# the error is on the second @Lex inside @Lexs, so javac points at line 13
apt_error BadLexer.java "BadLexer.java:13: error: Error on line 13: pattern: [a-, Unexpected end of input."
# a lexer with too many states, reported at the largest pattern of the last state
apt_error BadTooManyStates.java "BadTooManyStates.java:11: error: Error on line 11: pattern: x{500}{500}, the lexer has more than 65536 states, and this is the largest pattern in the last state.  Use simpler patterns, for example with smaller repeat counts."
# the same error with stacked @Lex annotations, which javac packs into @Lexs
apt_error BadStacked.java "BadStacked.java:12: error: Error on line 12: pattern: [a-, Unexpected end of input."
apt_error BadArgs.java "BadArgs.java:10: error: Method parseS(java.lang.Object) does not have the same number of arguments (2 vs 1) as specified."
apt_error BadArgsWord.java "BadArgsWord.java:10: error: Invalid args in @Rule: a is not the position of a symbol.  The first one is 1."
apt_error BadArgsZero.java "BadArgsZero.java:10: error: Invalid args in @Rule: 0 is not the position of a symbol.  The first one is 1."
apt_error BadArgsNegative.java "BadArgsNegative.java:10: error: Invalid args in @Rule: -1 is not the position of a symbol.  The first one is 1."
apt_error BadArgsRange.java 'BadArgsRange.java:9: error: Error on line 9: $2 is used in the action of a rule of s that has only $1.'

# a @Lex method with parameters, also if there is another method with the same name
apt_error_only BadLexParameter.java "BadLexParameter.java:11: error: Method scan(java.lang.String) has parameters, but a method with @Lex is called without arguments."
apt_error_only BadLexsParameter.java "BadLexsParameter.java:10: error: Method scan(java.lang.String...) has parameters, but a method with @Lex is called without arguments."
# other output does not call the method
"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:." -Alang=plain -Aquiet BadLexParameter.java > ccoutput 2>&1 || testerror "BadLexParameter.java (plain)"
rm -f ccoutput

# an array whose elements have two bounds, which Java has no cast for
apt_error_only BadArrayBounds.java "BadArrayBounds.java:38: error: A method with @Rule cannot have a parameter of the type T[], since its elements have several bounds and Java has no cast to such an array.  Use an array of one of them, such as java.lang.Number[]."
"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:." -Alang=plain -Aquiet BadArrayBounds.java > ccoutput 2>&1 || testerror "BadArrayBounds.java (plain)"
rm -f ccoutput

# a class that does not extend the class to generate, a token enum that does not exist
apt_error NoSuperClass.java "NoSuperClass.java:4: error: NoSuperClass must extend the class to be generated."
if [ -e java ]; then
	testerror "NoSuperClass.java (java/lang/Object.java)"
fi
# a class to generate that is nested in another class; the grammar itself can be nested
apt_error_only NestedParent.java "NestedParent.java:10: error: NestedParent.Grammar cannot extend NestedParent.Generated, since the class to be generated must not be nested in another class."
if [ -e NestedParent ]; then
	testerror "NestedParent.java (NestedParent/Generated.java)"
fi
apt_error NoTokenClass.java "NoTokenClass.java:4: error: Unable to find the token class NoSuchEnum"

# two grammars for the same generated class: only the second one is an error
apt_error_only SameParent.java "SameParent.java:15: error: SameParent.Second and SameParent.First cannot both extend Lexer, since each of them needs a generated class of its own."
if ! grep -q "SameParent.First m_this" Lexer.java || ! grep -q "SameParent.Other m_this" Parser.java; then
	testerror "SameParent.java (generated classes)"
fi
# the name of the class does not matter for other output
"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:." -Alang=plain -Aquiet SameParent.java > ccoutput 2>&1 || testerror "SameParent.java (plain)"
rm -f ccoutput
cp Lexer.java.orig Lexer.java
cp Parser.java.orig Parser.java

# a grammar cannot extend a class with patterns or another grammar, since the generated class
# would replace it
apt_error_only BadParent.java "BadParent.java:20: error: BadParent cannot extend OwnParent, which has @Lex, since CookCC would replace it with the generated class."
grep -q '@Lex ' OwnParent.java || testerror "BadParent.java (OwnParent.java is replaced)"
apt_error_only BadGrammarParent.java "BadGrammarParent.java:20: error: BadGrammarParent cannot extend BadParent, which has @CookCCOption, since CookCC would replace it with the generated class."
grep -q '@Lex ' BadParent.java || testerror "BadGrammarParent.java (BadParent.java is replaced)"
apt_error_only BadNestedGrammar.java "BadNestedGrammar.java:24: error: BadNestedGrammar.Inner cannot extend BadNestedGrammar, which has @CookCCOption, since CookCC would replace it with the generated class."
grep -q '@Lex ' BadNestedGrammar.java || testerror "BadNestedGrammar.java (it is replaced)"
apt_error_only BadTokenParent.java "BadTokenParent.java:20: error: BadTokenParent cannot extend TokenParent, which has @CookCCToken, since CookCC would replace it with the generated class."
# only one error, not another one for the same class
"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:." -s . BadParent.java OwnParent.java > ccoutput 2>&1
if [ "$(grep -c "error:" ccoutput)" != "1" ] || ! grep -q "BadParent cannot extend OwnParent" ccoutput; then
	cat ccoutput
	testerror "BadParent.java OwnParent.java"
fi
# The same if javac reads the class file, which does not have the annotations.
mkdir classes
"$javac" -proc:none -cp "${COOKCC}:." -d classes OwnParent.java || testerror OwnParent.java
"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:classes" -sourcepath classes -s . BadParent.java > ccoutput 2>&1
if ! grep -q "BadParent cannot extend OwnParent, which has @Lexs" ccoutput || ! grep -q '@Lex ' OwnParent.java; then
	cat ccoutput
	testerror "BadParent.java (class file)"
fi
# also if its only annotation does not start a line
mkdir out
echo 'class OwnParent extends Object { @Deprecated @org.yuanheng.cookcc.Lex (pattern = "b") void b () {} }' > out/OwnParent.java
cp out/OwnParent.java classes/OwnParent.java.orig
"$javac" -proc:none -cp "${COOKCC}" -d classes out/OwnParent.java || testerror "OwnParent.java (one line)"
"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:classes" -sourcepath classes -Ad=out BadParent.java > ccoutput 2>&1
if ! grep -q "BadParent cannot extend OwnParent, which has @Lex," ccoutput || ! cmp -s out/OwnParent.java classes/OwnParent.java.orig; then
	cat ccoutput
	testerror "BadParent.java (class file, one line)"
fi
rm -rf classes out
# other output does not replace the class
"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:." -Alang=plain -Aquiet BadParent.java > ccoutput 2>&1 || testerror "BadParent.java (plain)"
rm -f ccoutput

# nothing is generated after an error in the options
COOKCC_JAVAC_OPTS="$COOKCC_JAVAC_OPTS -Alexertable=bad" apt_error BadLexer.java "error: invalid lexer table: bad.  Valid choices are ecs, full, compressed."

# token names that are not in the token enum: each is reported on its own @Lex,
# and names that are not in the enum on purpose ($, error, ';') are accepted
apt_error BadToken.java "BadToken.java:21: error: Unknown token NUMBR."
apt_error_lines BadToken.java 21 27 33
# the same with a token enum in another class
apt_error BadTokenClass.java "BadTokenClass.java:6: error: Unknown token NUMBR."

# a Java name that cannot be a token name, and an error in a list of tokens
apt_error BadTokenName.java 'BadTokenName.java:10: error: Invalid token name PLUS$: Invalid character: $'
apt_error BadIgnore.java "BadIgnore.java:19: error: Invalid character: #"
# a token in @Ignore that a rule uses, reported at that rule
apt_error BadIgnoreUsed.java "BadIgnoreUsed.java:16: error: Error on line 16: SPACE is in the ignore list, so it cannot be used in a rule."
# a start symbol that can never be finished, reported at its rule
apt_error BadUnfinishedStart.java "BadUnfinishedStart.java:10: error: Error on line 10: the start symbol list can never be finished: each of its rules needs list, so the parser cannot accept any input."

# a table name that is not known, and the full table for a Unicode lexer
apt_error_only BadLexerTable.java "BadLexerTable.java:4: error: invalid lexer table: bad.  Valid choices are ecs, full, compressed."
apt_error_only BadUnicodeFull.java "BadUnicodeFull.java:4: error: invalid lexer table: full.  A Unicode lexer in Java cannot use the full table; use ecs or compressed."

# a syntax error in a rule
apt_error BadRule.java "BadRule.java:14: error: Error on line 14: Unexpected end of the rule: A (B."

rm -f Lexer.java Parser.java
rm -f *.class
