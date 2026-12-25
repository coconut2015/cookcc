#!/bin/bash

source ../../bin/settings.sh

v=Large.java
echo testing $v

cp Parser.java.orig Parser.java

apt $v
# the actions that return an int stay in yyParse (), so no method needs a result
grep -q "private void yyActions2 (int yyRuleState)" Parser.java || testerror $v
grep -q "private Integer" Parser.java && testerror $v
compile $v $v
run Large $v test.input test.output
run Large $v stop.input stop.output

rm -f Parser.java
rm -f *.class
rm -f output
