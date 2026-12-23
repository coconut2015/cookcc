import org.yuanheng.cookcc.*;

public class NestedParent
{
    static abstract class Generated extends CookCCByte
    {
    }

    @CookCCOption
    static class Grammar extends NestedParent.Generated
    {
        @Lex (pattern = "a")
        void a ()
        {
        }
    }
}
