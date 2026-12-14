Tests -lang yacc export by round-tripping test grammars through CookCC's yacc
reader and verifying that cookcc -analysis produces the same parser tables as
the original .xcc grammar (after mapping generated cc_ebnf_N rule names back to
@N).  For calc.xcc, or4.xcc, optionallist2.xcc and calc3.xcc, the exported .y
file is also compared against a checked-in .y.expected file.
