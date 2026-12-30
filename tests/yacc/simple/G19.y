/* form feeds and vertical tabs between the parts */
%token A B

%%

s : AB
  | A
  ;

%%

