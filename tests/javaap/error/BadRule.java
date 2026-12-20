import org.yuanheng.cookcc.*;

@CookCCOption
public class BadRule extends Parser
{
    @CookCCToken
    static enum Token { A, B }

    @Rule (lhs = "s", rhs = "A s")
    void parseS ()
    {
    }

    @Rule (lhs = "s", rhs = "A (B")
    void parseLast ()
    {
    }
}
