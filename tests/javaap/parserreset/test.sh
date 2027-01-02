#!/bin/bash

source ../../bin/settings.sh

v=Words.java
echo testing $v

for table in ecs compressed; do
	cp Parser.java.orig Parser.java
	apt $v -Aparsertable=$table
	compile $v $v
	run Words $v test.input test.output

	rm -f Parser.java
	rm -f *.class
	rm -f output
done
