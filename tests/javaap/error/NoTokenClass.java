import org.yuanheng.cookcc.*;

@CookCCOption (tokenClass = "NoSuchEnum")
public class NoTokenClass extends Parser
{
    @Rule (lhs = "s", rhs = "A")
    void parseS ()
    {
    }
}
