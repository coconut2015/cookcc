This test checks the yyPushInput, yyPopInput and yyInputStackSize functions.

pushinput.xcc	nested includes, with yyWrap () calling yyPopInput ().
linemode.xcc	the same grammar in line mode, where an included file that
		ends with a new line reaches EOF at the start of a token.  The
		input after the include must not be lost (linemode.input).
popinput.xcc	yyPopInput () called from an action while the buffer is smaller
		than the restored characters, so the buffer is replaced in the
		middle of yyLex () (popinput.input).
pushfirst.xcc	yyPushInput () before the first yyLex (), then yyPopInput ()
		through yyWrap () (pushfirst.input, pushfirst.txt).
setbol.xcc	(also with setbol2.txt, where the lexer looks past the end of the
		included file and leaves text of it)
		setBOL () after yyPushInput (), and from yyWrap () after
		yyPopInput (), decides whether ^ matches at the start of the
		included file and after it (setbol.input, setbol.txt).
eofpop.xcc	yyPopInput () in the <<EOF>> action: the last token of the included
		file decides whether ^ matches after it (eofpop.input, eofpop.txt,
		which ends with a new line, and eofpop2.txt, which does not).
wrappush.xcc	yyPushInput () in yyWrap () while a token is being matched, which is
		matched after the pushed input (wrappush.input).
