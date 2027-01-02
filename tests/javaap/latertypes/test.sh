#!/bin/bash

source ../../bin/settings.sh

CC=org.yuanheng.cookcc.input.ap.CookCCProcessor

function clean ()
{
	rm -rf later
	rm -f pkg/Stack.java pkg/Collection.java pkg/Parser.java pkg/*.class external/*.class
	rm -f Parser.java Same.java ccoutput output *.class
}

# Runs LaterTypesProcessor and CookCC.  LaterTypesProcessor comes first because CookCC claims
# the annotations it processes.
function apt_later ()
{
	generated_begin
	"$javac" $COOKCC_JAVAC_OPTS -proc:only -implicit:none -processor LaterTypesProcessor,$CC -cp "${COOKCC}:processor:." -s . $anogenerated $@ > ccoutput 2>&1 || { cat ccoutput; testerror $@; }
	generated_end
	if [ -s ccoutput ]; then
		cat ccoutput
		testerror $@
	fi
}

"$javac" -proc:none -d . LaterTypesProcessor.java > /dev/null 2>&1 || testerror LaterTypesProcessor.java
mkdir -p processor
mv LaterTypesProcessor.class processor

v=Names.java
echo testing $v
cp Parser.java.orig Parser.java
apt_later $v
compile $v $v
# the casts to generic types must not warn
"$javac" -Xlint:unchecked -proc:none -classpath "$COOKCC:.:$COOKCC_RT" Parser.java > output 2>&1 || testerror $v
if grep unchecked output | grep -v "^Names.java"; then
	testerror $v
fi
run Names $v test.input test.output
clean

v=pkg/Packaged.java
echo testing $v
cp pkg/Parser.java.orig pkg/Parser.java
apt_later $v
compile $v $v
run pkg.Packaged $v packaged.input packaged.output
clean

for c in Arguments Star; do
	v=pkg/$c.java
	echo testing $v
	cp pkg/Parser.java.orig pkg/Parser.java
	apt_later $v
	compile $v $v
	run pkg.$c $v packaged.input $c.output
	clean
done

# no Parser.java here, since the class of the parameter must not exist
v=Own.java
echo testing $v
apt $v
compile $v $v
clean

v=BadType.java
echo testing $v
cp Parser.java.orig Parser.java
"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor $CC -cp "${COOKCC}:." -s . $v > ccoutput 2>&1 && testerror "$v (no error)"
if ! grep -q "^BadType.java:49: error: cannot find symbol" ccoutput || [ "$(grep -c "error:" ccoutput)" != "1" ] || grep -q "^\s*at " ccoutput; then
	cat ccoutput
	testerror $v
fi
clean
rm -rf processor
