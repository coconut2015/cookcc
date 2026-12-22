import org.yuanheng.cookcc.*;

@CookCCOption (start = "stmt")
public class Unfinished extends Parser
{
    @CookCCToken
    enum Token
    {
        ID, COMMA
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    void matchEOF ()
    {
    }

    @Lex (pattern = ".|\\n")
    void matchOther ()
    {
    }

    @Rule (lhs = "stmt", rhs = "ID")
    void parseId ()
    {
    }

    @Rule (lhs = "stmt", rhs = "ID COMMA list")
    void parseList ()
    {
    }

    // the base case "list : ID" is missing
    @Rule (lhs = "list", rhs = "list COMMA ID")
    void parseMore ()
    {
    }
}
