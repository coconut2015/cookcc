This test checks the position option: yyLine, yyColumn, yyOffset, the matching
methods for the end of the token, and yyInputName.

position.xcc	tokens that span lines, trailing context, yyLess () and an
		include with a name, for each lexer table, with and without the
		end-of-buffer marker, for byte and Unicode input.
linemode.xcc	positions together with line mode, where getLineNumber () counts
		the lines of all inputs and yyLine () those of the current one.
