/* E13: %start given twice, even for the same symbol on one line */

%token A
%start a %start a

%%

a : A ;
