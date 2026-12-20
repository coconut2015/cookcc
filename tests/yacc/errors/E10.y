/* E10: the extended grammar is not for yacc files */

%token A B

%%

list : A
     | A (B)
     ;
