/* G18: braces, quotes and comment markers in a text block of Java 15 */

%token A B

%%

s : A b { s = """
        { " /* $5.00
        """; } ;
b : B { s = "{"; } ;
