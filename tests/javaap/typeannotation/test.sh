#!/bin/bash

source ../../bin/settings.sh

v=Pairs.java
echo testing $v

cp Parser.java.orig Parser.java

apt $v
compile $v $v

# the casts to generic types must not warn
"$javac" -Xlint:unchecked -proc:none -classpath "$COOKCC:.:$COOKCC_RT" Parser.java > output 2>&1 || testerror $v
if grep unchecked output; then
	testerror $v
fi

run Pairs $v test.input test.output

rm -f Parser.java
rm -f *.class
rm -f output
