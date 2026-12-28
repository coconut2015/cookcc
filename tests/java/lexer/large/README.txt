This directory tests a lexer whose actions do not fit into yyLex (), so that they
are in methods of their own.

large.xcc: 420 words, whose actions return a token, leave with break or continue,
or do neither.  Two actions use a variable of lexerprolog.  large.input has each
word once.
