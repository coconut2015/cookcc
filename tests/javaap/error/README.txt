This test checks that grammar errors in annotations make javac fail, with the
error reported on the annotation that has it, instead of only being printed
while javac exits with 0.
