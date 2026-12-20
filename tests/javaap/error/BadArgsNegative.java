import org.yuanheng.cookcc.*;

@CookCCOption
public class BadArgsNegative extends Parser
{
    @CookCCToken
    static enum Token { A }

    @Rule (lhs = "s", rhs = "A", args = "-1")
    void parseS (Object a)
    {
    }
}
