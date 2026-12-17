import org.yuanheng.cookcc.*;

@CookCCOption (start = "stmt")
public class Conflicts extends Parser
{
    @CookCCToken
    enum Token
    {
        IF, THEN, ELSE, ID
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    void matchEOF ()
    {
    }

    @Lex (pattern = ".|\\n")
    void matchOther ()
    {
    }

    @Rule (lhs = "stmt", rhs = "IF ID THEN stmt")
    void parseIf ()
    {
    }

    @Rules (rules = {
        @Rule (lhs = "stmt", rhs = "IF ID THEN stmt ELSE stmt"),
        @Rule (lhs = "stmt", rhs = "call"),
        @Rule (lhs = "stmt", rhs = "name")
    })
    void parseStmt ()
    {
    }

    @Rule (lhs = "call", rhs = "ID")
    void parseCall ()
    {
    }

    @Rule (lhs = "name", rhs = "ID")
    void parseName ()
    {
    }
}
