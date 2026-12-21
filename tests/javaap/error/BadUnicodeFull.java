import org.yuanheng.cookcc.*;

@CookCCOption (unicode = true, lexerTable = "full")
public class BadUnicodeFull extends Lexer
{
    @CookCCToken
    static enum Token { WORD }

    @Lex (pattern = "[a-z]+", token = "WORD")
    void matchWord ()
    {
    }
}
