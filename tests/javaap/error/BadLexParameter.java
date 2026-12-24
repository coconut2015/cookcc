import org.yuanheng.cookcc.*;

@CookCCOption
public class BadLexParameter extends Lexer
{
    void scan ()
    {
    }

    @Lex (pattern = "a")
    void scan (String text)
    {
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    void scanEOF ()
    {
    }
}
