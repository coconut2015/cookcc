This test checks functions whose types have annotations, such as @Nullable.  The
casts in the generated parser must not have them, and the result of a @Rule
function with an annotated int is still the result of yyParse ().
