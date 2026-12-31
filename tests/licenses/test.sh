#!/bin/bash

source ../bin/settings.sh

echo testing the license files

# A file LICENSE next to the folder license cannot be extracted on Windows, and
# it would look like the license of CookCC.
"${JAVA_HOME}/bin/jar" tf "$(native_path "$COOKCC")" > files || error cannot read the jar
grep -q "^LICENSE" files && testerror LICENSE

rm -rf jar
mkdir jar
(cd jar && "${JAVA_HOME}/bin/jar" xf "$(native_path "$COOKCC")" META-INF/LICENSE META-INF/NOTICE license) || error cannot read the jar

diff --strip-trailing-cr ../../LICENSE jar/META-INF/LICENSE > /dev/null || testerror META-INF/LICENSE

for name in "CookCC" "Apache FreeMarker" "Apache Xerces Java" "Apache XML Commons XML APIs" "CookXml"; do
	grep -q "^ *$name" jar/META-INF/NOTICE || testerror "$name in META-INF/NOTICE"
done
grep -q "Permission is hereby granted, free of charge" jar/license/LICENSE.cookxml.txt || testerror license/LICENSE.cookxml.txt
for name in LICENSE.dom-software.txt LICENSE.sax.txt; do
	test -s jar/license/$name || testerror license/$name
done

rm -rf jar files
exit 0
