/* E17: a warning for a rule that can never be finished */

%token A B

%%

start : A
      | A x
      ;
x : B x ;
