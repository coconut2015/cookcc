These tests check the line number and ^ after a token that ends in \n, when
the actions return each token instead of scanning the whole input in one yyLex ()
call.

newline1.xcc tests line mode with ^ patterns.

newline2.xcc tests ^ patterns without line mode.

newline3.xcc tests the line number in line mode without ^ patterns.
