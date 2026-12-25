This directory tests a parser from annotations whose actions do not fit into
yyParse (), so that CookCC puts them into methods of their own.

test.input has a word for each rule.  In stop.input, a rule in the middle of the
input ends the parser: its method returns an int.
