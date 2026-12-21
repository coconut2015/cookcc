/* E15: a symbol cannot have two different types */

%token <Integer> NUM
%token PLUS
%type <String> NUM

%%

expr : NUM | expr PLUS NUM ;
