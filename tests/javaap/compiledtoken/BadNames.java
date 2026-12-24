import org.yuanheng.cookcc.*;

@CookCCOption (tokenClass = "Token")
public class BadNames extends Lexer
{
    @Lex (pattern = "<<EOF>>", token = "$")
    void scanEOF ()
    {
    }

    @Lex (pattern = "[a-z]+", token = "WORD")
    void scanWord ()
    {
    }
}
