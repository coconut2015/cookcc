#!/bin/bash

source ../bin/settings.sh

licenses=../../cookcc-build/src/main/license

# Prints a file of the jar.
function show ()
{
	(rm -rf jar && mkdir jar && cd jar && "${JAVA_HOME}/bin/jar" xf "$(native_path "$1")" "$2" && cat "$2")
}

# Checks that a file of the jar is the same as a file of the sources.
function check ()
{
	show "$1" "$2" | diff --strip-trailing-cr "$3" - > /dev/null || testerror "$2 in $1"
}

# Checks the files that are the same in the CookCC jar and its sources jar.
# On Windows, the file LICENSE and the folder license have the same name, so a
# jar with both cannot be extracted.
function check_cookcc ()
{
	check "$1" META-INF/LICENSE ../../LICENSE
	check "$1" META-INF/NOTICE $licenses/NOTICE
	check "$1" META-INF/LICENSE.cookxml.txt $licenses/LICENSE.cookxml.txt
	"${JAVA_HOME}/bin/jar" tf "$(native_path "$1")" > jar.list || error cannot read "$1"
	# a JDK for Windows ends the lines with \r\n
	tr -d '\r' < jar.list > files
	if grep -qix "license" files && grep -qi "^license/" files; then
		testerror "LICENSE and license/ in $1"
	fi
	show "$1" "$2LICENSE.dom-software.txt" | grep -aq "SOFTWARE NOTICE AND LICENSE" || testerror "DOM license in $1"
	show "$1" "$2LICENSE.dom-documentation.txt" | grep -aq "DOCUMENT LICENSE" || testerror "DOM documentation license in $1"
	show "$1" "$2LICENSE.sax.txt" | grep -q "SAX2 is Free" || testerror "SAX license in $1"
}

echo testing the license files

check_cookcc "$COOKCC" license/
grep -qx "LICENSE" files && testerror "LICENSE in $COOKCC"

for name in "CookCC" "Apache FreeMarker" "Apache Xerces Java" "Apache XML Commons XML APIs" "CookXml"; do
	grep -q "^ *$name" $licenses/NOTICE || testerror "$name in NOTICE"
done

# the jars next to it, which are released too
sources="${COOKCC%.jar}-sources.jar"
if [ -f "$sources" ]; then
	check_cookcc "$sources" ""
fi
runtime=$(dirname "$COOKCC")/cookcc-rt-$(basename "$COOKCC" | sed 's/^cookcc-//')
if [ -f "$runtime" ]; then
	check "$runtime" META-INF/LICENSE ../../LICENSE
fi

rm -rf jar jar.list files
exit 0
