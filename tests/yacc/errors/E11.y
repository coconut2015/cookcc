/* E11: a token in %ignore cannot be used in a rule */

%token A B SPACE
%ignore SPACE

%%

list : A
     | A SPACE B
     ;
