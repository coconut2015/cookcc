import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;

import org.yuanheng.cookcc.*;

@CookCCOption (start = "all")
public class Dollar extends Parser
{
    static class Leaf$2
    {
        public String toString ()
        {
            return "leaf";
        }
    }

    enum Token
    {
        A, B
    }

    @Lex (pattern = "a", token = "A")
    Leaf$2 match$1 ()
    {
        return new Leaf$2 ();
    }

    @Lex (pattern = "b", token = "B")
    String match$$ ()
    {
        return yyText ();
    }

    @Lex (pattern = ".|\\n")
    void ignore ()
    {
    }

    @Lex (pattern = "<<EOF>>", token = "$")
    void matchEOF ()
    {
    }

    @Rule (lhs = "all", rhs = "pair", args = "1")
    void parse$ (List<Leaf$2[]> list)
    {
        System.out.println ("list " + list.get (0).length);
        System.out.println ("$: ab");
    }

    @Rule (lhs = "pair", rhs = "node B", args = "2 1")
    List<Leaf$2[]> parse$1 (String b, Leaf$2 leaf)
    {
        System.out.println (leaf + " " + b);
        System.out.println ("node " + leaf);
        List<Leaf$2[]> list = new ArrayList<Leaf$2[]> ();
        list.add (new Leaf$2[]{ leaf, leaf });
        return list;
    }

    @Rule (lhs = "node", rhs = "A")
    Leaf$2 parse$$2 (Leaf$2 leaf)
    {
        return leaf;
    }

    public static void main (String[] args) throws Exception
    {
        Dollar parser = new Dollar ();
        parser.setInput (new FileInputStream (args[0]));
        if (parser.yyParse () != 0)
        {
            System.out.println ("errors");
        }
    }
}
