This directory tests a lexer from annotations whose actions do not fit into
yyLex (), so that CookCC puts them into methods of their own.

test.input has a word for each pattern.  A third of them have a token, a third
have a method that returns the token, and the others have none.
