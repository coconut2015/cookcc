These tests check that a literal \0 in the input is matched like any other
character, both with the end-of-buffer marker on (-eob on), where the lexer
also uses \0 to mark the end of the buffer, and with it off.  The tiny buffer
puts \0 at the end of the buffer many times.  The input and output for all
tests should be the same.
