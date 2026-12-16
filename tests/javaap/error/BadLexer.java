import org.yuanheng.cookcc.*;

@CookCCOption
public class BadLexer extends Lexer
{
    @Lex (pattern = "abc")
    void matchAbc ()
    {
    }

    @Lexs (patterns = {
        @Lex (pattern = "x"),
        @Lex (pattern = "[a-")
    })
    void matchBad ()
    {
    }
}
