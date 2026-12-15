/* E7: type tag that is not closed */

%token NUM
%type <java.util.List<String> list

%%

list : NUM ;
