import org.yuanheng.cookcc.*;

@CookCCOption
public class BadArgsRange extends Parser
{
    @CookCCToken
    static enum Token { A }

    @Rule (lhs = "s", rhs = "A", args = "2")
    void parseS (Object a)
    {
    }
}
