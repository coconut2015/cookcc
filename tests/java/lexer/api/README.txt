Tests lexer API methods: getInput (), reset (), yyLess (int), yyResetBuffer (),
yyPushLexerState (int), yyPopLexerState (), and setBOL (boolean). Because test.input
fits in the default buffer, yyResetBuffer () in STOP discards all remaining input.

badstate.xcc checks that yyLex () throws an IOException when begin (int) is called
with a number that is not one of the lexer states.
