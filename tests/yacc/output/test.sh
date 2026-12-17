#!/bin/bash

source ../../bin/settings.sh

# Checks the grammars given as arguments, or all of them if there are none.
if [ $# -eq 0 ]; then
	set -- $(./parts.sh)
fi

# Several copies of this script can run at once, so each has its own folder.
work=$(mktemp -d work.XXXXXX) || error cannot create a work folder
trap 'rm -rf "$work"' EXIT

for grammar in "$@"
do
	echo "testing $grammar"
	base=$(basename "$grammar")
	name="${base%.xcc}"

	rm -rf "$work/orig" "$work/yacc"
	mkdir -p "$work/orig" "$work/yacc"

	yacc_file="$work/${name}.y"
	"$java" $COOKCC_JVM_OPTS -jar "${COOKCC}" -lang yacc -o "$yacc_file" "../../$grammar" > /dev/null 2> "$work/err" || { cat "$work/err"; testerror "$grammar"; }

	case "$grammar" in
		java/parser/calc/calc.xcc|java/parser/ext/or4.xcc|java/parser/ext/optionallist2.xcc|java/parser/ignore/calc3.xcc)
			diff -u "${name}.y.expected" "$yacc_file" || testerror "$grammar"
			;;
	esac

	(cd "$work/orig" && "$java" $COOKCC_JVM_OPTS -jar "${COOKCC}" -analysis "../../../../$grammar" > /dev/null 2> err) || { cat "$work/orig/err"; testerror "$grammar"; }
	(cd "$work/yacc" && "$java" $COOKCC_JVM_OPTS -jar "${COOKCC}" -analysis "../${name}.y" > /dev/null 2> err) || { cat "$work/yacc/err"; testerror "$grammar"; }

	# the rules are on different lines in the two files
	sed 's/  (line [0-9]*)$//' "$work/orig/cookcc_parser_analysis.txt" > "$work/orig/analysis.norm"
	sed -e 's/cc_ebnf_\([0-9][0-9]*\)/@\1/g' -e 's/  (line [0-9]*)$//' "$work/yacc/cookcc_parser_analysis.txt" > "$work/yacc/analysis.norm"
	diff -u "$work/orig/analysis.norm" "$work/yacc/analysis.norm" || testerror "$grammar"
done
