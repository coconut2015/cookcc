Checks the command line: the help text, and the errors for bad options,
unknown file types, a .xcc file that is not well-formed XML, a .xcc file
with a tag that CookCC does not know, missing input files, a class name
that Java does not allow and a grammar error.  Errors are reported without
a stack trace, even with -quiet, and table names are accepted in any letter
case.
