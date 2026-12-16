These tests check that a literal \0 in the input is matched like any other
character, although the lexer also uses \0 as the end-of-buffer sentinel.
The tiny buffer puts \0 at the end of the buffer many times.  The input and
output for all tests should be the same.
