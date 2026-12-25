#!/bin/bash
#
# This script deploys jars
#

# stop at the first error, so that nothing is deployed after a failed build
set -e

VERSION=1.0.0-SNAPSHOT
URL=https://oss.sonatype.org/service/local/staging/deploy/maven2/

# Signs and deploys a jar: deploy <pom> <jar> [<classifier>]
function deploy ()
{
	mvn gpg:sign-and-deploy-file -Durl=$URL -DrepositoryId=ossrh -DpomFile=$1 -Dfile=$2 ${3:+-Dclassifier=$3}
}

mvn clean package javadoc:aggregate-jar

mv target/cookcc-parent-$VERSION-javadoc.jar dist/cookcc-$VERSION-javadoc.jar

# Both are deployed with a pom of their own, because the parent pom of the
# modules is not published.  A pom that names it could not be used.

# deploying cookcc-rt
deploy cookcc-rt.pom dist/cookcc-rt-$VERSION.jar
deploy cookcc-rt.pom cookcc-rt/target/cookcc-rt-$VERSION-sources.jar sources
deploy cookcc-rt.pom cookcc-rt/target/cookcc-rt-$VERSION-javadoc.jar javadoc

# deploying cookcc
deploy cookcc.pom dist/cookcc-$VERSION.jar
deploy cookcc.pom dist/cookcc-$VERSION-sources.jar sources
deploy cookcc.pom dist/cookcc-$VERSION-javadoc.jar javadoc
