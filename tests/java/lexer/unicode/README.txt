Tests the lexer code paths that depend on the character set:

unicode-*.xcc	character mode (unicode="true") with Latin-1, Greek, CJK,
		U+FFFF, supplementary characters as surrogate pairs, nocase
		above 255, and an XML character reference in a pattern, for
		the ecs and compressed tables.
fulltable.xcc	the same grammar with the full table, which Java code cannot
		use for a Unicode lexer: an error.
wholechars.xcc	characters above U+FFFF as whole characters: ., classes, negated
		classes, nocase, trailing context and named groups, for the
		ecs and compressed tables and both end-of-buffer checks.
bytes-*.xcc	byte mode with bytes 0x80 to 0xff, for all three tables.
include.xcc	-unicode on the command line, yyPushInput / yyPopInput with
		a Reader, and the generated main () and open ().  It and
		linemode.xcc run with a Latin-1 default charset, since open ()
		reads UTF-8 whatever the default charset is.
linemode.xcc	character mode in line mode.

The grammars use escapes and XML character references so that they stay
ASCII.  The inputs are UTF-8 (test.input, include.input, include.txt,
linemode.input, wholechars.input) or raw bytes (bytes.input).
