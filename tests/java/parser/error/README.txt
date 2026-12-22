This directory tests several behaviors of error recovery, including token
values from yyLex that the grammar does not know (error4).

error5.xcc: a rule that is reduced before the error token, in a place where the
error token does not fit.

error6.xcc: the values 1 to 4 from yyLex, which the parser uses itself.
