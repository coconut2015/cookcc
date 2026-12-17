#!/bin/bash

source ../../../bin/settings.sh

v=../calc/calc.xcc
echo testing $v in a package

cookcc -class example.Calculator $v
compile $v example/Calculator.java
run example.Calculator $v ../calc/test.input ../calc/calc.output

rm -rf example
rm -f output
