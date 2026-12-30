This test checks the yywrap flag and function.

yywrap.xcc	yyWrap () calls setInput () for a second file.
stream.xcc	yyWrap () gives the lexer one text in chunks, some of them empty.  A word
		can go on in the next chunk.
files.xcc	the same texts without yywrap, switched in the <<EOF>> action.  A word
		ends with its text.
