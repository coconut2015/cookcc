This directory tests how shift/reduce conflicts are resolved.

dangling.xcc: a dangling else with no precedence.  The conflict is counted
and the parser shifts, so ELSE binds to the nearest IF.

nonassoc.xcc: a %nonassoc operator.  "a < b < c" is a syntax error.

lookahead.xcc: precedence comes from the lookahead token, as in yacc, not
from the rule being shifted into.  "a + b[c]" is "a + (b[c])".

precedence.xcc: the first <tokens> group has a type, so it has a precedence
like any other group.

reduces.xcc: a shift or one of two reductions.  The precedence of the token is
compared with both rules, so there is no conflict.
