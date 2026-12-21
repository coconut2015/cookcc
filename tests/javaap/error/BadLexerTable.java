import org.yuanheng.cookcc.*;

@CookCCOption (lexerTable = "bad")
public class BadLexerTable extends Lexer
{
    @CookCCToken
    static enum Token { WORD }

    @Lex (pattern = "[a-z]+", token = "WORD")
    void matchWord ()
    {
    }
}
