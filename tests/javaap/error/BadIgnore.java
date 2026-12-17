import org.yuanheng.cookcc.*;

@CookCCOption
public class BadIgnore extends Parser
{
    @CookCCToken
    enum Token
    {
        NUMBER, SPACE
    }

    @Lex (pattern = "[0-9]+", token = "NUMBER")
    void matchNumber ()
    {
    }

    @Ignore (list = "SPACE #")
    @Rule (lhs = "start", rhs = "NUMBER")
    int parseStart ()
    {
        return 0;
    }
}
