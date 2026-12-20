#!/bin/bash

source ../../bin/settings.sh

for name in Marked Plain; do
	echo testing $name.java
	cp Parser.java.orig Parser.java

	apt $name.java
	compile $name.java $name.java
	run $name $name.java test.input test.output

	rm -f Parser.java
	rm -f output
	rm -f *.class
done
