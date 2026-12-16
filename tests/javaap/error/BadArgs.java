import org.yuanheng.cookcc.*;

@CookCCOption
public class BadArgs extends Parser
{
    @CookCCToken
    static enum Token { A }

    @Rule (lhs = "s", rhs = "A", args = "1 2")
    void parseS (Object a)
    {
    }
}
