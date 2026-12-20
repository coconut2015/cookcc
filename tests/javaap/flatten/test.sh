#!/bin/bash

source ../../bin/settings.sh

v=Flatten.java
echo testing $v

cp Parser.java.orig Parser.java

apt $v
compile $v $v
run Flatten $v test.input test.output

rm -f Parser.java
rm -f *.class
rm -f output
