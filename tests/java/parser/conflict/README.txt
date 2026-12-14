This directory tests how shift/reduce conflicts are resolved.

dangling.xcc: a dangling else with no precedence.  The conflict is counted
and the parser shifts, so ELSE binds to the nearest IF.

nonassoc.xcc: a %nonassoc operator.  "a < b < c" is a syntax error.
