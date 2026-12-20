import org.yuanheng.cookcc.*;

@CookCCOption
public class BadArgsWord extends Parser
{
    @CookCCToken
    static enum Token { A }

    @Rule (lhs = "s", rhs = "A", args = "a")
    void parseS (Object a)
    {
    }
}
