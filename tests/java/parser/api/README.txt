Tests generated parser API methods: yySetValue (Object), yyClearError (),
and getStateString (Collection) with error recovery.

reset.xcc parses twice with the same parser, with reset () in between.  It also
uses parserprolog, and getCapturedTerminals (int) in a grammar that captures none.
