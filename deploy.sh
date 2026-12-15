#!/bin/bash
#
# This script deploys jars
#

mvn clean package javadoc:aggregate-jar

mv target/cookcc-parent-1.0.0-SNAPSHOT-javadoc.jar dist/cookcc-1.0.0-SNAPSHOT-javadoc.jar

# deploying cookcc-rt
(cd cookcc-rt; mvn deploy -Prelease)

# deploying cookcc
mvn gpg:sign-and-deploy-file -Durl=https://oss.sonatype.org/service/local/staging/deploy/maven2/ -DrepositoryId=ossrh -DpomFile=cookcc.pom -Dfile=dist/cookcc-1.0.0-SNAPSHOT.jar
mvn gpg:sign-and-deploy-file -Durl=https://oss.sonatype.org/service/local/staging/deploy/maven2/ -DrepositoryId=ossrh -DpomFile=cookcc.pom -Dfile=dist/cookcc-1.0.0-SNAPSHOT-sources.jar -Dclassifier=sources
mvn gpg:sign-and-deploy-file -Durl=https://oss.sonatype.org/service/local/staging/deploy/maven2/ -DrepositoryId=ossrh -DpomFile=cookcc.pom -Dfile=dist/cookcc-1.0.0-SNAPSHOT-javadoc.jar -Dclassifier=javadoc
