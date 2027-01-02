#!/bin/bash

source ../../bin/settings.sh

v=Names.java
echo testing $v

cp Parser.java.orig Parser.java

apt $v
compile $v $v

# the casts to generic types must not warn
"$javac" -Xlint:unchecked -proc:none -classpath "$COOKCC:.:$COOKCC_RT" Parser.java > output 2>&1
if grep unchecked output; then
	testerror $v
fi

run Names $v test.input test.output

# a grammar with type parameters of its own
v=Raw.java
echo testing $v
cp Parser.java.orig Parser.java
apt $v
compile $v $v
run Raw $v test.input Raw.output

rm -f Parser.java
rm -f *.class
rm -f output
