#!/bin/bash

source ../../bin/settings.sh

v=Unfinished.java
echo testing $v

cp Parser.java.orig Parser.java

apt $v
compile $v $v

rm -f Parser.java
rm -f *.class
