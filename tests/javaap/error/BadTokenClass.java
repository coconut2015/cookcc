import org.yuanheng.cookcc.*;

@CookCCOption (tokenClass = "SharedToken")
public class BadTokenClass extends Lexer
{
    @Lex (pattern = "[0-9]+", token = "NUMBR")
    void matchNumber ()
    {
    }
}

@CookCCToken
enum SharedToken
{
    NUMBER
}
