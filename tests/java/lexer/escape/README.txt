Test octal and hex escapes at the top of the byte range, nocase on \xff
(whose upper case U+0178 is outside the byte range and is skipped, as in
flex), and a shortcut used more than once in one pattern.
