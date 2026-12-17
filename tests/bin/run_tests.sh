#!/bin/bash
#
# Runs the test directories below the current directory, several at once.
# Every group script (such as tests/test.sh and tests/java/lexer/test.sh)
# ends up here.
#
# A test directory is one with a test.sh and no other test.sh below it.  If it
# also has a parts.sh, that script prints one name per line, and the directory
# is split: "./test.sh <name>" runs once for each name.  The parts of a
# directory can run at the same time, so they must not share files.
#
# COOKCC_TEST_JOBS sets how many tests run at once.  The default is the number
# of CPUs.  The output of a test is printed in one piece when the test ends.
# All tests run even if some fail; the failed ones are listed at the end.

bin=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
source "$bin/settings.sh"

# Prints the number of CPUs.
function cpu_count ()
{
	nproc 2> /dev/null || getconf _NPROCESSORS_ONLN 2> /dev/null || echo 1
}

# Prints the tests to run, one per line: "<directory>" or "<directory> <part>".
function list_tests ()
{
	local script dir parts
	find . -mindepth 2 -name test.sh | LC_ALL=C sort | while IFS= read -r script
	do
		dir=${script%/test.sh}
		dir=${dir#./}
		if [ -n "$(find "$dir" -mindepth 2 -name test.sh)" ]; then
			continue
		fi
		parts=""
		if [ -f "$dir/parts.sh" ]; then
			parts=$(cd "$dir" && ./parts.sh)
		fi
		if [ -n "$parts" ]; then
			printf '%s\n' "$parts" | sed "s:^:$dir :"
		else
			echo "$dir"
		fi
	done
}

# Runs one test with its output in $logs/<number>.log, then prints "<number>
# <exit code>" for the loop below.  xargs runs this in its own bash.
function run_test ()
{
	local number=$1 name=$2 code
	local dir=${name%% *}
	local part=${name#"$dir"}
	(cd "$dir" && ./test.sh ${part:+"${part# }"}) > "$logs/$number.log" 2>&1 < /dev/null
	code=$?
	echo "$number $code"
}

jobs=${COOKCC_TEST_JOBS:-$(cpu_count)}
case "$jobs" in
	""|0*|*[!0-9]*) error "COOKCC_TEST_JOBS must be a positive number: $jobs" ;;
esac

tests=()
while IFS= read -r name
do
	tests+=("$name")
done < <(list_tests)
test ${#tests[@]} -eq 0 && error "no tests were found in $(pwd)"

logs=$(mktemp -d) || exit 1
trap 'rm -rf "$logs"' EXIT
export logs
export -f run_test

echo "Running ${#tests[@]} tests, $jobs at a time"

# A test that never reports back (for example, because it was killed) must
# count as failed, so this records the tests that passed.
passed=()
while read -r number code
do
	echo "running ${tests[$number]}"
	cat "$logs/$number.log"
	if [ "$code" = 0 ]; then
		passed[$number]=1
	else
		echo "FAILED: ${tests[$number]} (exit code $code)"
	fi
done < <(
	for number in "${!tests[@]}"
	do
		printf '%s\0%s\0' "$number" "${tests[$number]}"
	done | xargs -0 -n 2 -P "$jobs" bash -c 'run_test "$@"' run_test
)

failed=0
for number in "${!tests[@]}"
do
	if [ -z "${passed[$number]}" ]; then
		if [ $failed -eq 0 ]; then
			echo
			echo "Failed tests:"
		fi
		echo "  ${tests[$number]}"
		failed=$((failed + 1))
	fi
done
test $failed -ne 0 && error "$failed of ${#tests[@]} tests failed."

echo "All ${#tests[@]} tests passed."
