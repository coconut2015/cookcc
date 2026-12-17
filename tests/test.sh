#!/bin/bash

if [ -z "$COOKCC" ]; then
	export COOKCC=`realpath ../dist/cookcc-1.0.0-SNAPSHOT.jar`
fi
if [ -z "$COOKCC_RT" ]; then
	export COOKCC_RT=`realpath ../dist/cookcc-rt-1.0.0-SNAPSHOT.jar`
fi

exec bin/run_tests.sh
