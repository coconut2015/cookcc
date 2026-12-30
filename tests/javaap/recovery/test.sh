#!/bin/bash

source ../../bin/settings.sh

v=Recovery.java
echo testing $v

cp Parser.java.orig Parser.java

# before the parser is generated
compile $v $v
rm -f *.class

apt $v
compile $v $v
run Recovery $v test.input test.output

rm -f Parser.java
rm -f *.class
rm -f output
