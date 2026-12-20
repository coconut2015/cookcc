This test checks that parentheses without an operator in a @Rule are
flattened: the args and the parameters are those of the symbols inside.  It
runs without cookcc-rt, since such parentheses need no ASTNode.
