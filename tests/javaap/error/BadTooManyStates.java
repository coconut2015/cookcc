import org.yuanheng.cookcc.*;

@CookCCOption
public class BadTooManyStates extends Lexer
{
    @Lex (pattern = "[a-z]+")
    void matchWord ()
    {
    }

    @Lex (pattern = "x{500}{500}")
    void matchLong ()
    {
    }
}
