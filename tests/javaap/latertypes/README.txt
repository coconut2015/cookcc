Checks grammars with parameters whose classes do not exist yet when CookCC reads
the grammar, since another annotation processor (LaterTypesProcessor) writes
them, or CookCC itself.  The casts in the generated parser need the full names.
If a method has the same name as another one, they need the type arguments too.
A class that nobody writes is the compiler's error, and its only one.
