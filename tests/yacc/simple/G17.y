/* G17: character tokens written as escapes */

%token A '\n' B
%left '\\' '\''
%left '\x41'

%%

s : A '\n' B | s '\\' s | s '\'' s | s 'A' s ;
