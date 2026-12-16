import org.yuanheng.cookcc.*;

@CookCCOption
public class BadStacked extends Lexer
{
    @Lex (pattern = "abc")
    void matchAbc ()
    {
    }

    @Lex (pattern = "x")
    @Lex (pattern = "[a-")
    void matchBad ()
    {
    }
}
