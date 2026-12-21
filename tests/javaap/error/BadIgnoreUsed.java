import org.yuanheng.cookcc.*;

@CookCCOption
public class BadIgnoreUsed extends Parser
{
    @CookCCToken
    static enum Token { NUMBER, SPACE }

    @Ignore (list = "SPACE")
    @Rule (lhs = "start", rhs = "NUMBER")
    int parseStart ()
    {
        return 0;
    }

    @Rule (lhs = "start", rhs = "NUMBER SPACE NUMBER")
    int parsePair ()
    {
        return 0;
    }
}
