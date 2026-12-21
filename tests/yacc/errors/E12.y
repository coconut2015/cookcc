/* E12: only one %start is allowed */

%token A B
%start a
%start b

%%

a : A ;
b : B ;
