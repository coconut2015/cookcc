This test checks included files in an annotation grammar with a parser.  The
<<EOF>> action goes back to the file before and calls yyLex () for the next
token.  inner.txt and outer.txt end without a new line and at the same place,
and empty.txt has no text.
