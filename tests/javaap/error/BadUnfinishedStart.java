import org.yuanheng.cookcc.*;

@CookCCOption
public class BadUnfinishedStart extends Parser
{
    @CookCCToken
    static enum Token { NUMBER }

    // the base case "list : NUMBER" is missing
    @Rule (lhs = "list", rhs = "list NUMBER")
    void parseList ()
    {
    }
}
