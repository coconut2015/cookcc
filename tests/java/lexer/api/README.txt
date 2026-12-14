Tests lexer API methods: getInput (), reset (), yyLess (int), yyResetBuffer (),
yyPushLexerState (int), yyPopLexerState (), and setBOL (boolean). Because test.input
fits in the default buffer, yyResetBuffer () in STOP discards all remaining input.
