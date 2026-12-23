#!/bin/bash

source ../../bin/settings.sh

v=Dollar.java
echo testing $v

cp Parser.java.orig Parser.java

apt $v
compile $v $v
run Dollar $v test.input test.output

rm -f Parser.java
rm -f *.class
rm -f output
