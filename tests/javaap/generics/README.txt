This test checks @Rule functions with generic parameter types.  The generated
parser casts the values to those types, so yyParse () gets a @SuppressWarnings.
It does not have the type variables of a function, so it casts to List or
Object for those.  An array of a type variable with several bounds is fine if
the first bound has the others.
