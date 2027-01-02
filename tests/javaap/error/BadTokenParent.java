import org.yuanheng.cookcc.*;

@CookCCOption
public class BadTokenParent extends TokenParent
{
    @Lex (pattern = "a", token = "A")
    void a ()
    {
    }
}
