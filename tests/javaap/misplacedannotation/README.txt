This test checks the errors for annotations in places where CookCC does not
read them: in a class without @CookCCOption, or not on a method, class, enum or
enum constant.  A class without @CookCCOption has only one error.  Nothing is
generated, and -Aquiet does not turn the errors off.  Words.java is correct.
