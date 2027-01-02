import org.yuanheng.cookcc.*;

public class BadNestedGrammar extends CookCCByte
{
    // it extends the class that it is in
    @CookCCOption
    public static class Inner extends BadNestedGrammar
    {
        @Lex (pattern = "a")
        void a ()
        {
        }
    }
}
