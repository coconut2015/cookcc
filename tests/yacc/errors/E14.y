/* E14: a name in %type must be a token or a rule */

%token <Integer> NUM
%token PLUS
%type <Integer> exprr

%%

expr : NUM | expr PLUS NUM ;
