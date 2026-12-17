#!/bin/bash

# The grammars that test.sh checks, one per line.  tests/bin/run_tests.sh runs
# test.sh once for each of them.
tr -d '\r' < grammars.txt | grep -v -e '^#' -e '^$'
