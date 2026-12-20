import org.yuanheng.cookcc.*;

@CookCCOption
public class BadArgsZero extends Parser
{
    @CookCCToken
    static enum Token { A }

    @Rule (lhs = "s", rhs = "A", args = "0")
    void parseS (Object a)
    {
    }
}
