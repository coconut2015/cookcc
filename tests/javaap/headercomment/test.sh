#!/bin/bash

source ../../bin/settings.sh

v=HeaderComment.java
echo testing $v

cp Parser.java.orig Parser.java

# the second run reads the header that the first one wrote
apt $v
cp Parser.java Parser.java.first
apt $v
diff Parser.java Parser.java.first > /dev/null || testerror $v
compile $v $v
run HeaderComment $v test.input test.output

rm -f Parser.java Parser.java.first
rm -f *.class
rm -f output
