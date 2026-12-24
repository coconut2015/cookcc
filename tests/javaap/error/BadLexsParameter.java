import org.yuanheng.cookcc.*;

@CookCCOption
public class BadLexsParameter extends Lexer
{
    @Lexs (patterns = {
        @Lex (pattern = "a", token = "$"),
        @Lex (pattern = "b", token = "$")
    })
    void scan (int count, String... text)
    {
    }
}
