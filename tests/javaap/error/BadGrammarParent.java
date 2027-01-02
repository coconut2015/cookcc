import org.yuanheng.cookcc.*;

@CookCCOption
public class BadGrammarParent extends BadParent
{
    @Lex (pattern = "c")
    void c ()
    {
    }
}
