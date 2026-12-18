Trailing context where neither the pattern nor the trailing context has a
fixed length, r/s.  The lexer finds where r ends with a DFA for r that reads
forward and a DFA for s that reads backward: at the end of the longest r whose
rest matches s.
