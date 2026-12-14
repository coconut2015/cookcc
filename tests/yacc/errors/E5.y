/* E5: unknown directive (a warning, not an error) */

%token A
%nosuch B

%%

E : A ;

%%
