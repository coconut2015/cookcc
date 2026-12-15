#!/bin/bash

source ../../bin/settings.sh

# Another processor generates a source file in the first round, so javac runs a
# second round.  CookCC must generate each grammar only once, so the marker
# that ExtraRoundProcessor appends to Parser.java in the second round must
# still be there at the end.  ExtraRoundProcessor comes first because CookCC
# claims the annotations it processes.

v=Calculator1.java
echo testing $v

cp ../ignore/Calculator1.java .
cp ../ignore/Parser.java.orig Parser.java

"$javac" -d . ExtraRoundProcessor.java > /dev/null 2>&1 || testerror ExtraRoundProcessor.java

"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor ExtraRoundProcessor,org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:." -s . $anogenerated $v > ccoutput 2>&1 || { cat ccoutput; testerror $v; }
diff ccoutput ../ignore/Calculator1.ccoutput > /dev/null || { cat ccoutput; testerror $v; }
test -f ExtraRound.java || testerror "$v (no second round)"
grep -q "^// second round$" Parser.java || testerror "$v (generated again in the second round)"

compile $v $v ExtraRound.java
run2 ${v%.java} $v ../ignore/test.input ../ignore/Calculator1.output

rm -f Calculator1.java Parser.java ExtraRound.java
rm -f ccoutput output
rm -f *.class
