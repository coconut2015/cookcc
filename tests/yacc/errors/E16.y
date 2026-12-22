/* E16: the start symbol must be able to finish */

%token A

%%

list : list A ;
