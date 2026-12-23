import org.yuanheng.cookcc.*;

public class SameParent
{
    @CookCCOption
    static class First extends Lexer
    {
        @Lex (pattern = "a")
        void a ()
        {
        }
    }

    @CookCCOption
    static class Second extends Lexer
    {
        @Lex (pattern = "b")
        void b ()
        {
        }
    }

    @CookCCOption (start = "s")
    static class Other extends Parser
    {
        @Rule (lhs = "s", rhs = "'c'")
        void c ()
        {
        }
    }
}
