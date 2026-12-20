import java.io.*;

import org.yuanheng.cookcc.*;

@CookCCOption
public class Plain extends Parser
{
    /** the only enum has the tokens, with or without @CookCCToken */
    static enum Token { NUMBER }

    @Lex (pattern = "[0-9]+", token = "NUMBER")
    Object number ()
    {
        return Integer.valueOf (yyText ());
    }

    @Lex (pattern = "[ \\n]+")
    void skip ()
    {
    }

    @Lex (pattern = ".")
    void other ()
    {
        throw new IllegalStateException (yyText ());
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    void end ()
    {
    }

    @Rule (lhs = "s", rhs = "NUMBER NUMBER", args = "2,\n 1")
    void parseS (int a, Object b)
    {
        System.out.println (a + " " + b);
    }

    public static void main (String[] args) throws Exception
    {
        Plain parser = new Plain ();
        parser.setInput (new FileInputStream (args[0]));
        System.out.println (parser.yyParse ());
    }
}
