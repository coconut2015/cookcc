function sizeof ()
{
	stat -c '%s' $1
}

function error ()
{
	echo $@ && exit 1
}

function testerror ()
{
	error test for $@ failed
}

test -z "$JAVA_HOME" && error need to set JAVA_HOME env

export COOKCC=`/usr/bin/realpath "$COOKCC"`
javac="${JAVA_HOME}/bin/javac"
java="${JAVA_HOME}/bin/java"

# Extra JVM options for the JVMs that run CookCC itself, such as the JaCoCo
# agent for coverage ("./make.sh test --coverage" sets this).  Empty by
# default.  The options must not contain spaces.  For javac, where CookCC
# runs as the annotation processor, each option is passed with -J.
COOKCC_JVM_OPTS="${COOKCC_JVM_OPTS:-}"
COOKCC_JAVAC_OPTS=""
for opt in $COOKCC_JVM_OPTS; do
	COOKCC_JAVAC_OPTS="$COOKCC_JAVAC_OPTS -J$opt"
done

# CookCC's own tests turn off the Generated annotation so that the coverage
# of the generated code can be measured.  A test that checks the annotation
# sets these to empty strings before calling cookcc / apt.
nogenerated="-nogenerated"
anogenerated="-Anogenerated"

# Generated-code coverage variables (exported by "./make.sh test --coverage",
# empty otherwise).
COOKCC_GEN_AGENT="${COOKCC_GEN_AGENT:-}"
COOKCC_GEN_COVERAGE_DIR="${COOKCC_GEN_COVERAGE_DIR:-}"
COOKCC_GEN_TESTS_DIR="${COOKCC_GEN_TESTS_DIR:-}"
ccbefore=""
ccgenerated=""

# Converts a POSIX path to a Windows path for the JVM on Git Bash.
function native_path ()
{
	if command -v cygpath > /dev/null 2>&1; then
		cygpath -m "$1"
	else
		echo "$1"
	fi
}

# Lists .java files under the current directory with their modification times.
function java_snapshot ()
{
	find . -name '*.java' -printf '%p %T@\n' | sort
}

# Snapshots .java files before running CookCC when generated coverage is enabled.
function generated_begin ()
{
	if [ -n "$COOKCC_GEN_COVERAGE_DIR" ]; then
		ccbefore=$(java_snapshot)
	fi
}

# Finds .java files created or modified by CookCC since generated_begin.
function generated_end ()
{
	if [ -n "$COOKCC_GEN_COVERAGE_DIR" ]; then
		local after before_file after_file
		after=$(java_snapshot)
		before_file="$COOKCC_GEN_COVERAGE_DIR/.before.$$"
		after_file="$COOKCC_GEN_COVERAGE_DIR/.after.$$"
		if [ -n "$ccbefore" ]; then
			printf '%s\n' "$ccbefore" > "$before_file"
		else
			: > "$before_file"
		fi
		if [ -n "$after" ]; then
			printf '%s\n' "$after" > "$after_file"
		else
			: > "$after_file"
		fi
		ccgenerated=$(comm -13 "$before_file" "$after_file" | sed 's/ [^ ]*$//')
		rm -f "$before_file" "$after_file"
	fi
}

# Copies generated sources and classes for a test run and prints the JaCoCo agent option.
function gen_coverage_opts ()
{
	if [ -z "$COOKCC_GEN_COVERAGE_DIR" ] || [ -z "$ccgenerated" ]; then
		return
	fi

	local pwd_dir rel_dir test_name id snap n
	pwd_dir=$(pwd)
	if [ "$pwd_dir" = "$COOKCC_GEN_TESTS_DIR" ]; then
		rel_dir=""
	else
		rel_dir="${pwd_dir#"$COOKCC_GEN_TESTS_DIR"/}"
	fi
	test_name=$(printf '%s\n' "$1" | sed 's/[^A-Za-z0-9._-]/_/g')
	if [ -n "$rel_dir" ]; then
		id="$rel_dir/$test_name"
	else
		id="$test_name"
	fi

	snap="$COOKCC_GEN_COVERAGE_DIR/$id"
	if [ -e "$snap" ]; then
		n=2
		while [ -e "$COOKCC_GEN_COVERAGE_DIR/$id-$n" ]; do
			n=$((n + 1))
		done
		snap="$COOKCC_GEN_COVERAGE_DIR/$id-$n"
	fi
	mkdir -p "$snap/classes" "$snap/src"

	local src_path rel_path rel_parent base cls
	while IFS= read -r src_path; do
		if [ -z "$src_path" ]; then
			continue
		fi
		rel_path="${src_path#./}"
		if [ "${rel_path%/*}" = "$rel_path" ]; then
			rel_parent=""
		else
			rel_parent="${rel_path%/*}"
		fi
		if [ -n "$rel_parent" ]; then
			mkdir -p "$snap/src/$rel_parent" "$snap/classes/$rel_parent"
		fi
		if [ -f "$src_path" ]; then
			if [ -n "$rel_parent" ]; then
				cp "$src_path" "$snap/src/$rel_parent/"
			else
				cp "$src_path" "$snap/src/"
			fi
		fi
		base="${src_path%.java}"
		if [ -f "${base}.class" ]; then
			if [ -n "$rel_parent" ]; then
				cp "${base}.class" "$snap/classes/$rel_parent/"
			else
				cp "${base}.class" "$snap/classes/"
			fi
		fi
		for cls in "${base}"\$*.class; do
			if [ -f "$cls" ]; then
				if [ -n "$rel_parent" ]; then
					cp "$cls" "$snap/classes/$rel_parent/"
				else
					cp "$cls" "$snap/classes/"
				fi
			fi
		done
	done <<< "$ccgenerated"

	echo "-javaagent:$(native_path "$COOKCC_GEN_AGENT")=destfile=$(native_path "$snap/jacoco.exec")"
}

function cookcc ()
{
	v=${@: -1}
	if [ -z "$UNICODE" ]; then
		unicode=""
	else
		unicode="-unicode"
	fi
	CCOUTPUT=${v%.xcc}.ccoutput
	generated_begin
	"$java" $COOKCC_JVM_OPTS -jar "${COOKCC}" $unicode $generics $nogenerated $@ > ccoutput 2>&1
	if [ -f $CCOUTPUT ]; then
		diff ccoutput $CCOUTPUT > /dev/null || testerror $v
	elif [ `sizeof ccoutput` -ne 0 ]; then
		cat ccoutput
		testerror $v
	fi
	rm -f ccoutput
	generated_end
}

function apt ()
{
	v=$1
	if [ -z "$UNICODE" ]; then
		unicode=""
	else
		unicode="-Aunicode"
	fi
	CCOUTPUT=${v%.java}.ccoutput
	generated_begin
	"$javac" $COOKCC_JAVAC_OPTS -proc:only -processor org.yuanheng.cookcc.input.ap.CookCCProcessor -cp "${COOKCC}:." -s . $unicode $anogenerated $@ > ccoutput 2>&1
	if [ -f $CCOUTPUT ]; then
		diff ccoutput $CCOUTPUT > /dev/null || testerror $v
	elif [ `sizeof ccoutput` -ne 0 ]; then
		cat ccoutput
		testerror $v
	fi
	rm -f ccoutput
	generated_end
}

function compile ()
{
	TEST=$1
	shift
	"$javac" -classpath "$COOKCC:.:$COOKCC_RT" $@ > /dev/null 2> /dev/null || testerror $TEST
}


function run ()
{
	"$java" $(gen_coverage_opts "$2") -cp . $1 $3 > output || testerror $2
	diff output $4 > /dev/null || testerror $2
}

# Adds an exit code to the output, on a line of its own.
function record_exit ()
{
	test -z "$(tail -c 1 output)" || echo >> output
	echo "exit=$1" >> output
}

# Like run, but for a class that may fail: the output includes the error
# messages and, unless it is 0, the exit code.
function run2 ()
{
	"$java" $(gen_coverage_opts "$2") -cp . $1 $3 > output 2>&1 || record_exit $?
	diff output $4 > /dev/null || testerror $2
}

# Like run2, for a class that needs cookcc-rt.
function run3 ()
{
	"$java" $(gen_coverage_opts "$2") -cp ".:$COOKCC_RT" $1 $3 > output 2>&1 || record_exit $?
	diff output $4 > /dev/null || testerror $2
}

function checkgenerated ()
{
	local test_name=$1
	local annot=$2
	shift 2
	local cls
	for cls in "$@"; do
		if [ ! -f "$cls" ]; then
			testerror "$test_name"
		fi
		if ! "${JAVA_HOME}/bin/javap" -v "$cls" > javap.out 2>&1; then
			rm -f javap.out
			testerror "$test_name"
		fi
		if ! grep -Fq "RuntimeInvisibleAnnotations" javap.out; then
			rm -f javap.out
			testerror "$test_name"
		fi
		if ! grep -Fq -- "L${annot};" javap.out; then
			rm -f javap.out
			testerror "$test_name"
		fi
		rm -f javap.out
	done
}

