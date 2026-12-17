import org.yuanheng.cookcc.*;

@CookCCOption
public class BadTokenName extends Parser
{
    @CookCCToken
    enum Token
    {
        NUMBER,
        PLUS$
    }

    @Lex (pattern = "[0-9]", token = "NUMBER")
    void matchNumber ()
    {
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    @Lex (pattern = ".|\\n")
    void ignore ()
    {
    }

    @Rule (lhs = "start", rhs = "NUMBER")
    int parseStart ()
    {
        return 0;
    }
}
