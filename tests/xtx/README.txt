Tests -lang xtx (XML Table Exchange): the tables of the calculator grammar with
each kind of table, lexer features (states, trailing context, named groups,
ids), a parser without a lexer, a rule that can never be finished, and errors.
Each .xtx file is the expected output, without the generator attribute.
Warnings and errors go into the XTX, never to stderr.
