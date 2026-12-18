#!/usr/bin/env bash
#
# Build script for CookCC.  Run "./make.sh help" for usage.
#
set -euo pipefail

cd "$(dirname "$0")"

usage ()
{
	cat <<'EOF'
Usage: ./make.sh <command> [options] [extra Maven arguments]

Commands:
  package     Build all modules, run the unit tests, generate the javadoc,
              and collect the jars in dist/.  The combined unit test coverage
              report is in cookcc-build/target/site/jacoco-aggregate.
  test        Run the integration tests in tests/ against the jars in dist/.
              Run package first.
  docs        Build the HTML documentation in docs_src/_build/html.
  full        Build everything: package, then docs.
  help        Show this help.

Options for package and full:
  --skip-tests  Do not run the unit tests.

Options for test:
  --jobs N      Run N tests at once (default: the number of CPUs).  With 1,
                the tests run one after another.
  --coverage    Record JaCoCo code coverage of CookCC while the tests run, and
                write the report to target/site/jacoco-it.  Also record
                coverage of the generated lexers and parsers that the tests
                run (CookCC's tests turn the Generated annotation off for
                this) and write one report per test run under
                target/site/jacoco-generated/<test>/ plus
                target/site/jacoco-generated/summary.txt listing generated
                methods that no test grammar executes.  Template coverage
                (which parts of the code generation templates the tests
                generate and execute) goes to
                target/site/jacoco-generated/template.txt, template.md and
                template.lcov.
  --viaxtx      Make every CookCC run send its tables through XTX and read
                them back before it generates Java (the cookcc.viaxtx system
                property).  The output must not change, so this checks that
                XTX holds everything a code generator needs.

Any other arguments to package and full are passed to Maven, for example -o
for an offline build.

Examples:
  ./make.sh package
  ./make.sh package --skip-tests
  ./make.sh package && ./make.sh test
  ./make.sh test --jobs 4
  ./make.sh test --viaxtx
  ./make.sh full -o

Requirements: JDK 8+ and Maven 3.9.0+ for package; Python 3.13+ with the
packages in docs_src/requirements.txt for docs.
EOF
}

# Prints a path in the form the JVM accepts: on Windows (Git Bash) the
# JVM needs C:/... instead of /c/...
native_path ()
{
	if command -v cygpath > /dev/null 2>&1; then
		cygpath -m "$1"
	else
		echo "$1"
	fi
}

# Prints the number of CPUs.
cpu_count ()
{
	nproc 2> /dev/null || getconf _NPROCESSORS_ONLN 2> /dev/null || echo 1
}

error ()
{
	echo "error: $*" >&2
	exit 1
}

build_package ()
{
	command -v mvn > /dev/null 2>&1 || error "mvn was not found on PATH.  Install Maven 3.9.0 or later."

	# Remove jars left over from earlier builds; mvn clean does not touch dist/.
	mkdir -p dist
	rm -f dist/*.jar

	# ${array[@]+...} keeps an empty array from failing with "set -u" in old bash.
	mvn clean package javadoc:aggregate-jar ${mvn_args[@]+"${mvn_args[@]}"}

	# The aggregated javadoc jar is named after the parent project
	# (cookcc-parent-<version>-javadoc.jar); publish it as cookcc-<version>-javadoc.jar.
	local found=0 f name
	for f in target/cookcc-parent-*-javadoc.jar; do
		[ -e "$f" ] || continue
		name=$(basename "$f")
		cp "$f" "dist/${name/cookcc-parent-/cookcc-}"
		found=1
	done
	[ $found -eq 1 ] || error "the aggregated javadoc jar was not found in target/."

	echo
	echo "Package complete.  Output in dist/:"
	ls -1 dist
}

run_tests ()
{
	# The suite runs the jars that package puts in dist/.
	local cookcc="" cookcc_rt="" f
	for f in dist/cookcc-[0-9]*.jar; do
		case "$f" in
			*-sources.jar|*-javadoc.jar) ;;
			*) if [ -e "$f" ]; then cookcc=$(pwd)/$f; fi ;;
		esac
	done
	for f in dist/cookcc-rt-[0-9]*.jar; do
		if [ -e "$f" ]; then cookcc_rt=$(pwd)/$f; fi
	done
	if [ -z "$cookcc" ] || [ -z "$cookcc_rt" ]; then
		error "the CookCC jars were not found in dist/.  Run ./make.sh package first."
	fi

	# The test scripts run $JAVA_HOME/bin/java and javac.
	if [ -z "${JAVA_HOME:-}" ]; then
		local javac
		javac=$(command -v javac) || error "JAVA_HOME is not set and javac was not found on PATH."
		JAVA_HOME=$(dirname "$(dirname "$(readlink -f "$javac")")")
		export JAVA_HOME
	fi

	local exec=""
	if [ "$coverage" = 1 ]; then
		setup_coverage
		exec=$(pwd)/target/jacoco-it.exec
		rm -f "$exec"
		# The test scripts pass this to each JVM that runs CookCC.  Coverage
		# from all of them is appended to the same file.
		# CookCC also records which template parts each run uses (see
		# TemplateCoverage in cookcc-core) in target/template-coverage.
		export COOKCC_JVM_OPTS="-javaagent:$(native_path "$(pwd)/target/jacoco/org.jacoco.agent-runtime.jar")=destfile=$(native_path "$exec"),includes=org.yuanheng.*:freemarker.core.* -Dcookcc.templatecoverage=$(native_path "$(pwd)/target/template-coverage")"
		rm -rf target/jacoco-generated target/site/jacoco-generated target/template-coverage
		mkdir -p target/jacoco-generated target/template-coverage
		export COOKCC_GEN_AGENT="$(pwd)/target/jacoco/org.jacoco.agent-runtime.jar"
		export COOKCC_GEN_COVERAGE_DIR="$(pwd)/target/jacoco-generated"
		export COOKCC_GEN_TESTS_DIR="$(pwd)/tests"
	fi

	if [ "$viaxtx" = 1 ]; then
		export COOKCC_JVM_OPTS="${COOKCC_JVM_OPTS:-} -Dcookcc.viaxtx=true"
	fi

	echo "Running tests/ with $cookcc"
	(cd tests && COOKCC=$cookcc COOKCC_RT=$cookcc_rt COOKCC_TEST_JOBS=$jobs ./test.sh)

	if [ "$coverage" = 1 ]; then
		report_coverage "$exec"
		report_generated_coverage
		report_template_coverage
	fi
}

# Downloads the JaCoCo agent and command line tool into target/jacoco.
setup_coverage ()
{
	case "$(pwd)" in
		*" "*) error "--coverage does not work in a directory whose path contains spaces." ;;
	esac
	command -v mvn > /dev/null 2>&1 || error "mvn was not found on PATH.  It is needed to download JaCoCo."

	# Same JaCoCo version as the unit test coverage in pom.xml.
	local version
	version=$(sed -n 's:.*<jacoco.version>\(.*\)</jacoco.version>.*:\1:p' pom.xml)
	[ -n "$version" ] || error "jacoco.version was not found in pom.xml."

	local artifact
	for artifact in org.jacoco.agent:runtime org.jacoco.cli:nodeps; do
		mvn -q -N dependency:copy -Dartifact="org.jacoco:${artifact%%:*}:$version:jar:${artifact##*:}" \
			-DoutputDirectory=target/jacoco -Dmdep.stripVersion=true
	done
}

# Writes the coverage report for cookcc-core and cookcc-ap.  The classes in
# the tested jar must be the same build as the module target/classes, so run
# package and test together.
report_coverage ()
{
	local exec=$1 module args=()
	[ -f "$exec" ] || error "no coverage data was recorded in $exec."
	for module in cookcc-core cookcc-ap; do
		[ -d "$module/target/classes" ] || error "$module/target/classes was not found.  Run ./make.sh package first."
		args+=(--classfiles "$module/target/classes" --sourcefiles "$module/src/main/java")
	done

	mkdir -p target/site/jacoco-it
	"$JAVA_HOME/bin/java" -jar target/jacoco/org.jacoco.cli-nodeps.jar report "$exec" "${args[@]}" \
		--name "CookCC integration tests" --xml target/site/jacoco-it/jacoco.xml --html target/site/jacoco-it

	echo
	echo "Coverage report: target/site/jacoco-it/index.html (XML: target/site/jacoco-it/jacoco.xml)"
}

# Writes the JaCoCo report of one test run.  report_generated_coverage runs
# this in separate bash processes.
generated_report ()
{
	local id=$1
	local d="target/jacoco-generated/$id"
	mkdir -p "target/site/jacoco-generated/$id"
	"$JAVA_HOME/bin/java" -jar target/jacoco/org.jacoco.cli-nodeps.jar report "$d/jacoco.exec" \
		--classfiles "$d/classes" --sourcefiles "$d/src" --name "$id" \
		--xml "target/site/jacoco-generated/$id/jacoco.xml" \
		--html "target/site/jacoco-generated/$id" > /dev/null
}

# Writes one JaCoCo report per test run for the generated lexers and parsers
# under target/site/jacoco-generated/<test>/, and a summary listing generated
# methods that no test executes.  The reports are written $jobs at a time.
report_generated_coverage ()
{
	local exec_file d id has_class xml
	local ids=() xml_files=()
	while IFS= read -r exec_file; do
		if [ -z "$exec_file" ]; then
			continue
		fi
		d=$(dirname "$exec_file")
		id="${d#target/jacoco-generated/}"
		has_class=""
		if [ -d "$d/classes" ]; then
			has_class=$(find "$d/classes" -name '*.class')
		fi
		if [ -z "$has_class" ]; then
			echo "warning: skipping generated coverage for $id (no .class files in $d/classes)" >&2
			continue
		fi
		ids+=("$id")
		xml_files+=("target/site/jacoco-generated/$id/jacoco.xml")
	done < <(find target/jacoco-generated -name jacoco.exec | sort)

	mkdir -p target/site/jacoco-generated
	if [ ${#ids[@]} -gt 0 ]; then
		export -f generated_report
		printf '%s\0' "${ids[@]}" | xargs -0 -n 1 -P "$jobs" bash -c 'generated_report "$1"' generated_report
	fi
	{
		for xml in ${xml_files[@]+"${xml_files[@]}"}; do
			id="${xml#target/site/jacoco-generated/}"
			id="${id%/jacoco.xml}"
			printf 'TESTID\t%s\n' "$id"
			sed 's/</\n</g' "$xml"
			printf '\n'
		done
	} | awk '
		function attr(line, key,    pat, p, rest, q, val) {
			pat = " " key "=\""
			p = index(line, pat)
			if (p == 0) {
				return ""
			}
			rest = substr(line, p + length(pat))
			q = index(rest, "\"")
			if (q == 0) {
				return ""
			}
			val = substr(rest, 1, q - 1)
			val = replace_all(val, "&lt;", "<")
			val = replace_all(val, "&gt;", ">")
			val = replace_all(val, "&quot;", "\"")
			val = replace_all(val, "&amp;", "&")
			return val
		}
		function dirprefix(s,    i) {
			for (i = length(s); i > 0; i--) {
				if (substr(s, i, 1) == "/") {
					return substr(s, 1, i)
				}
			}
			return ""
		}
		function replace_all(s, old, rep,    out, p, oldlen) {
			if (old == "") {
				return s
			}
			oldlen = length(old)
			out = ""
			while ((p = index(s, old)) > 0) {
				out = out substr(s, 1, p - 1) rep
				s = substr(s, p + oldlen)
			}
			return out s
		}
		/^TESTID\t/ {
			testid = substr($0, 8)
			ntests++
			tests[ntests] = testid
			line_covered[testid] = 0
			line_missed[testid] = 0
			inmethod = 0
			next
		}
		/^<class / {
			cname = attr($0, "name")
			src = attr($0, "sourcefilename")
			sbase = src
			if (length(sbase) > 5 && substr(sbase, length(sbase) - 4) == ".java") {
				sbase = substr(sbase, 1, length(sbase) - 5)
			}
			if (sbase != "") {
				top = dirprefix(cname) sbase
			} else {
				top = cname
			}
			if (top != "" && index(cname, top) == 1) {
				suffix = substr(cname, length(top) + 1)
				classkey = "<generated>" suffix
			} else {
				classkey = cname
			}
			inmethod = 0
			next
		}
		/^<\/class/ {
			inmethod = 0
			next
		}
		/^<method / {
			mname = attr($0, "name")
			mdesc = attr($0, "desc")
			if (top != "") {
				mdesc = replace_all(mdesc, "L" top ";", "L<generated>;")
				mdesc = replace_all(mdesc, "L" top "$", "L<generated>$")
			}
			mline = attr($0, "line")
			mkey = classkey "." mname mdesc
			inmethod = 1
			next
		}
		/^<\/method/ {
			inmethod = 0
			next
		}
		/^<counter / {
			ctype = attr($0, "type")
			cmissed = attr($0, "missed") + 0
			ccovered = attr($0, "covered") + 0
			if (inmethod && ctype == "METHOD") {
				seen[mkey]++
				if (ccovered > 0) {
					hit[mkey]++
				} else if (!(mkey in example)) {
					if (mline != "") {
						example[mkey] = testid " line " mline
					} else {
						example[mkey] = testid
					}
				}
			}
			if (ctype == "LINE") {
				line_missed[testid] = cmissed
				line_covered[testid] = ccovered
			}
			next
		}
		END {
			print "Coverage of generated code in the CookCC integration tests"
			print ""
			print "Test runs: " ntests
			print ""
			maxid = 0
			for (i = 1; i <= ntests; i++) {
				if (length(tests[i]) > maxid) {
					maxid = length(tests[i])
				}
			}
			for (i = 1; i <= ntests; i++) {
				t = tests[i]
				cov = line_covered[t] + 0
				mis = line_missed[t] + 0
				tot = cov + mis
				if (tot > 0) {
					pct = sprintf("%.1f%%", (cov * 100.0) / tot)
				} else {
					pct = "n/a"
				}
				printf "  %-*s  %d/%d lines (%s)\n", maxid, t, cov, tot, pct
			}
			nmethods = 0
			nhit = 0
			nunhit = 0
			for (k in seen) {
				nmethods++
				if (hit[k] + 0 > 0) {
					nhit++
				} else {
					nunhit++
					unhit[nunhit] = k
				}
			}
			for (i = 2; i <= nunhit; i++) {
				val = unhit[i]
				j = i - 1
				while (j >= 1 && unhit[j] > val) {
					unhit[j + 1] = unhit[j]
					j--
				}
				unhit[j + 1] = val
			}
			print ""
			print "Distinct generated methods: " nmethods
			print "Executed by at least one test: " nhit
			print "Executed by none: " nunhit
			print ""
			print "Generated methods that no test executes:"
			print "(Note: methods from a grammar\047s own <code> sections appear here too and usually show in only 1 test.)"
			for (i = 1; i <= nunhit; i++) {
				k = unhit[i]
				n = seen[k]
				if (n == 1) {
					label = "test"
				} else {
					label = "tests"
				}
				printf "  %s  (in %d %s, e.g. %s)\n", k, n, label, example[k]
			}
		}
	' > target/site/jacoco-generated/summary.txt

	echo "Generated code coverage: target/site/jacoco-generated/summary.txt (reports per test in target/site/jacoco-generated/<test>/index.html)"
}

# Writes the template coverage report from the runs recorded in
# target/template-coverage and the per-test reports of the generated code.
report_template_coverage ()
{
	local classes=target/template-coverage-tool
	rm -rf "$classes"
	mkdir -p "$classes"
	"$JAVA_HOME/bin/javac" -nowarn -d "$classes" tests/bin/*.java
	"$JAVA_HOME/bin/java" -cp "$classes" TemplateCoverageJaCoCoReport target/template-coverage \
		target/jacoco-generated target/site/jacoco-generated \
		target/site/jacoco-generated/template.txt target/site/jacoco-generated/template.md \
		target/site/jacoco-generated/template.lcov \
		cookcc-core/src/main/resources cookcc-ap/src/main/resources

	echo "Template coverage: target/site/jacoco-generated/template.txt (LCOV: target/site/jacoco-generated/template.lcov)"
}

build_docs ()
{
	local sphinx
	if command -v sphinx-build > /dev/null 2>&1; then
		sphinx=(sphinx-build)
	elif python3 -m sphinx --version > /dev/null 2>&1; then
		sphinx=(python3 -m sphinx)
	elif python -m sphinx --version > /dev/null 2>&1; then
		sphinx=(python -m sphinx)
	else
		error "Sphinx was not found.  Install it with: pip install -r docs_src/requirements.txt"
	fi

	rm -rf docs_src/_build
	# -W turns warnings into errors, the same as the documentation CI build.
	"${sphinx[@]}" -W --keep-going -b html docs_src docs_src/_build/html

	echo
	echo "Documentation complete.  Open docs_src/_build/html/index.html"
}

command=${1:-help}
[ $# -gt 0 ] && shift

mvn_args=()
for arg in "$@"; do
	case "$arg" in
		--skip-tests)	mvn_args+=(-DskipTests) ;;
		*)				mvn_args+=("$arg") ;;
	esac
done

case "$command" in
	help|-h|--help)
		usage
		;;
	package)
		build_package
		;;
	test)
		coverage=0
		viaxtx=0
		jobs=$(cpu_count)
		while [ $# -gt 0 ]; do
			case "$1" in
				--coverage)	coverage=1 ;;
				--viaxtx)	viaxtx=1 ;;
				--jobs)		shift; jobs=${1:-} ;;
				*)			error "unknown option for test: $1" ;;
			esac
			[ $# -eq 0 ] || shift
		done
		case "$jobs" in
			""|0*|*[!0-9]*)	error "--jobs needs a positive number." ;;
		esac
		run_tests
		;;
	docs)
		[ $# -eq 0 ] || error "docs does not take any options."
		build_docs
		;;
	full)
		build_package
		echo
		build_docs
		;;
	*)
		echo "error: unknown command: $command" >&2
		echo >&2
		usage >&2
		exit 1
		;;
esac
