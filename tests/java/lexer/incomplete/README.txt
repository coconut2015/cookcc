This test checks generated code for dealing with incomplete states to see
if warnings are generated correctly.

incomplete1.xcc misses characters but has an <<EOF>> rule, so it gets only
the warning about character sets.  incomplete2.xcc matches every character
but has no <<EOF>> rule, so it gets only the warning about <<EOF>>.
