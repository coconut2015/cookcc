import org.yuanheng.cookcc.*;

@CookCCOption
public class BadToken extends Parser
{
    @CookCCToken
    enum Token
    {
        NUMBER, PLUS, MINUS
    }

    @Lex (pattern = "[ ]+")
    @Lex (pattern = "<<EOF>>", token = "$")
    @Lex (pattern = "[!]", token = "error")
    @Lex (pattern = ";", token = "';'")
    @Lex (pattern = "[+]", token = " PLUS ")
    void matchGood ()
    {
    }

    @Lex (pattern = "[0-9]+", token = "NUMBR")
    void matchSingle ()
    {
    }

    @Lex (pattern = "\\-", token = "MINUS")
    @Lex (pattern = "_", token = "MINUSS")
    void matchStacked ()
    {
    }

    @Lexs (patterns = { @Lex (pattern = "a", token = "PLUS"),
        @Lex (pattern = "b", token = "plus") })
    void matchNested ()
    {
    }

    @Rule (lhs = "start", rhs = "NUMBER PLUS NUMBER MINUS ';'")
    int parseStart ()
    {
        return 0;
    }
}
