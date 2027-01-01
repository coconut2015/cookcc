/*
 * Copyright (c) 2017-2026, Heng Yuan
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.yuanheng.cookcc.parser.ast;

import java.io.IOException;
import java.util.ArrayList;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import org.yuanheng.cookcc.exception.ParserException;

/**
 * @author  Heng Yuan
 */
public class ProductionParserTest
{
    private void testCase (ProductionParser parser, String rule, String output) throws IOException
    {
        SymbolLibrary lib = new DummySymbolLib ();
        ArrayList<Symbol> symbols = parser.parse (lib, 1, rule);
        Assertions.assertEquals (output, AbstractSymbol.toString (symbols));
    }

    private void testErrorCase (ProductionParser parser, String rule, String message)
    {
        SymbolLibrary lib = new DummySymbolLib ();
        ParserException ex = Assertions.assertThrows (ParserException.class, () -> parser.parse (lib, 1, rule), rule);
        Assertions.assertEquals ("Error on line 1: " + message + ".", ex.toString ());
    }

    @Test
    public void test () throws IOException
    {
        ProductionParser parser = new ProductionParser ();
        testCase (parser, "a b", "a b");
        testCase (parser, "a (b) c (d)", "a b c d");
        testCase (parser, "a b +", "a b+");
        testCase (parser, "a ( b ) +", "a b+");
        testCase (parser, "(a b)", "a b");
        testCase (parser, "(a b)+", "(a b)+");
        testCase (parser, "(a b)*", "(a b)*");
        testCase (parser, "(a b)?", "(a b)?");
        testCase (parser, "a ( b c d ) +", "a (b c d)+");
        testCase (parser, "a ( b c d ) *", "a (b c d)*");
        testCase (parser, "a ( b c d ) ?", "a (b c d)?");
        testCase (parser, "a ( b c d ) * (e f g)", "a (b c d)* e f g");
    }

    @Test
    public void testChar () throws IOException
    {
        ProductionParser parser = new ProductionParser ();
        testCase (parser, "'a' b", "'a' b");
        testCase (parser, "'\\t' b", "'\\t' b");
        testCase (parser, "'\\\\' b", "'\\\\' b");
        testCase (parser, "'-' b", "'-' b");
        testCase (parser, "('-')+", "'-'+");
    }

    /**
     * The rule is read as characters, not as platform-encoded bytes, so a
     * non-ASCII character terminal is one character.  The escapes keep this
     * file ASCII.
     */
    @Test
    public void testNonAsciiChar () throws IOException
    {
        ProductionParser parser = new ProductionParser ();
        testCase (parser, "'\u00e9' b", "'\u00e9' b");
        testCase (parser, "'\u00ff'+", "'\u00ff'+");
    }

    /**
     * Character terminals above 255 would clash with the named tokens.
     */
    @Test
    public void testCharOutOfRange () throws IOException
    {
        ProductionParser parser = new ProductionParser ();
        SymbolLibrary lib = new DummySymbolLib ();
        ParserException ex = Assertions.assertThrows (ParserException.class, () -> parser.parse (lib, 3, "a '\u03b1'"));
        Assertions.assertEquals ("Error on line 3: terminal '\u03b1' is out of range.", ex.toString ());
        ex = Assertions.assertThrows (ParserException.class, () -> new ProductionParser ().parse (lib, 4, "'\\777'"));
        Assertions.assertEquals ("Error on line 4: terminal '\\777' is out of range.", ex.toString ());
    }

    /**
     * The message has the whole character, also when it is two chars.
     */
    @Test
    public void testUnexpectedCharacter ()
    {
        SymbolLibrary lib = new DummySymbolLib ();
        for (String ch : new String[]{ "#", "\u03b1", "\ud83d\ude00", "\ud83d", "\ude00" })
        {
            for (String rule : new String[]{ ch, "a " + ch, ch + "b", ch + ch })
            {
                ParserException ex = Assertions.assertThrows (ParserException.class, () -> new ProductionParser ().parse (lib, 5, rule), rule);
                Assertions.assertEquals ("Error on line 5: Unexpected character: " + ch + ".", ex.toString (), rule);
            }
        }
    }

    /**
     * Escapes in character terminals.  More than one escape is an error.
     */
    @Test
    public void testCharEscape () throws IOException
    {
        ProductionParser parser = new ProductionParser ();
        testCase (parser, "'\\a' '\\v' '\\x4f'", "'\\x7' '\\xb' 'O'");
        testCase (parser, "'\\u0041' '\\u004F'", "'A' 'O'");
        SymbolLibrary lib = new DummySymbolLib ();
        ParserException ex = Assertions.assertThrows (ParserException.class, () -> new ProductionParser ().parse (lib, 5, "'\\x4g'"));
        Assertions.assertEquals ("Error on line 5: Unexpected character: '.", ex.toString ());
        for (String rule : new String[]{ "'\\u41'", "'\\u00411'", "'\\u004g'" })
        {
            ex = Assertions.assertThrows (ParserException.class, () -> new ProductionParser ().parse (lib, 5, rule), rule);
            Assertions.assertEquals ("Error on line 5: Unexpected character: '.", ex.toString (), rule);
        }
        ex = Assertions.assertThrows (ParserException.class, () -> new ProductionParser ().parse (lib, 5, "'\\u0141'"));
        Assertions.assertEquals ("Error on line 5: terminal '\\u0141' is out of range.", ex.toString ());
    }

    @Test
    public void testOr () throws IOException
    {
        ProductionParser parser = new ProductionParser ();
        testCase (parser, "a | b", "(a | b)");
        // without parentheses, the choice is the whole rule
        testCase (parser, "a b | c", "(a b | c)");
        testCase (parser, "a | b c | d+", "(a | b c | d+)");
        testCase (parser, "a (b | c) | d", "(a (b | c) | d)");
        testCase (parser, "a (a | b)", "a (a | b)");
        testCase (parser, "a (a | b) c", "a (a | b) c");
        testCase (parser, "a (a|b c| d)c", "a (a | b c | d) c");
        testCase (parser, "a (a|b c| d)?c", "a (a | b c | d)? c");
        testCase (parser, "(a | b)", "(a | b)");
        testCase (parser, "(a | b | c | d)", "(a | b | c | d)");
        testCase (parser, "(a | b) +", "(a | b)+");
        testCase (parser, "(a | b | c | d) *", "(a | b | c | d)*");
        testCase (parser, "(a | b* | c+ d+) +", "(a | b* | c+ d+)+");
        testCase (parser, "(a | b (c d)+)", "(a | b (c d)+)");
    }

    /**
     * Parentheses without an operator change nothing, wherever they are.
     */
    @Test
    public void testPlainGroup () throws IOException
    {
        ProductionParser parser = new ProductionParser ();
        testCase (parser, "(a)", "a");
        testCase (parser, "((a b))", "a b");
        testCase (parser, "(a b) c", "a b c");
        testCase (parser, "a (b c)", "a b c");
        testCase (parser, "a (b c) d", "a b c d");
        testCase (parser, "(a b) (c d)", "a b c d");
        testCase (parser, "((a b) c) d", "a b c d");
        testCase (parser, "a (b (c d))", "a b c d");
        testCase (parser, "(a+) (b c)", "a+ b c");
        // in an alternative and in a group with an operator
        testCase (parser, "a (b c) | (d)", "(a b c | d)");
        testCase (parser, "a (b | (c d) e)", "a (b | c d e)");
        testCase (parser, "(a (b c))+", "(a b c)+");
        testCase (parser, "a ((b) c)* d", "a (b c)* d");
        testCase (parser, "((a b))?", "(a b)?");
        testCase (parser, "a ((b))? c", "a b? c");
        testCase (parser, "(a (b c))*", "(a b c)*");
    }

    /**
     * Groups with an operator and alternatives are still one symbol.
     */
    @Test
    public void testGroupWithOperator () throws IOException
    {
        ProductionParser parser = new ProductionParser ();
        testCase (parser, "(a b)+ c", "(a b)+ c");
        testCase (parser, "(a b)? (c d)?", "(a b)? (c d)?");
        testCase (parser, "(a | b) c", "(a | b) c");
        testCase (parser, "a (b | c) (d | e)", "a (b | c) (d | e)");
        testCase (parser, "((a b)?) c", "(a b)? c");
    }

    @Test
    public void testHasParentheses () throws IOException
    {
        ProductionParser parser = new ProductionParser ();
        SymbolLibrary lib = new DummySymbolLib ();
        parser.parse (lib, 1, "a (b c)");
        Assertions.assertTrue (parser.hasParentheses ());
        parser.parse (lib, 1, "(a) b");
        Assertions.assertTrue (parser.hasParentheses ());
        parser.parse (lib, 1, "(a | b)");
        Assertions.assertTrue (parser.hasParentheses ());
        parser.parse (lib, 1, "a b+ | c");
        Assertions.assertFalse (parser.hasParentheses ());
        // the terminals '(' and ')' are not parentheses, and neither are
        // those of the last rule
        parser.parse (lib, 1, "'(' a ')'");
        Assertions.assertFalse (parser.hasParentheses ());
        parser.parse (lib, 1, "");
        Assertions.assertFalse (parser.hasParentheses ());
    }

    @Test
    public void testError () throws IOException
    {
        ProductionParser parser = new ProductionParser ();
        testErrorCase (parser, "a (b", "Unexpected end of the rule: a (b");
        testErrorCase (parser, "a ) b", "Unexpected ) in the rule: a ) b");
        testErrorCase (parser, "a ( b ) + *", "Unexpected * in the rule: a ( b ) + *");

        testErrorCase (parser, "(a | b | )", "Unexpected ) in the rule: (a | b | )");

        testErrorCase (parser, "() a", "Unexpected ) in the rule: () a");
        testErrorCase (parser, "a ()", "Unexpected ) in the rule: a ()");
        testErrorCase (parser, "(a b c", "Unexpected end of the rule: (a b c");
        testErrorCase (parser, "(a b)) c", "Unexpected ) in the rule: (a b)) c");
        testErrorCase (parser, "(a b) + * c", "Unexpected * in the rule: (a b) + * c");

        testErrorCase (parser, "| a", "Unexpected | in the rule: | a");
        testErrorCase (parser, "?", "Unexpected ? in the rule: ?");
        testErrorCase (parser, "a '(' ) b", "Unexpected ) in the rule: a '(' ) b");
        testErrorCase (parser, "a |", "Unexpected end of the rule: a |");
        testErrorCase (parser, "a | b |", "Unexpected end of the rule: a | b |");
        testErrorCase (parser, "(| a)", "Unexpected | in the rule: (| a)");
        testErrorCase (parser, "(+ a)", "Unexpected + in the rule: (+ a)");
        testErrorCase (parser, "a + *", "Unexpected * in the rule: a + *");
        testErrorCase (parser, "a ? ?", "Unexpected ? in the rule: a ? ?");
        testErrorCase (parser, "a | * b", "Unexpected * in the rule: a | * b");
        testErrorCase (parser, "'\t'  )", "Unexpected ) in the rule: '\t'  )");
    }

    /**
     * The parser can be used again after an error.  The line is that of the
     * error, and the rule is shown on one line.
     */
    @Test
    public void testAfterError () throws IOException
    {
        ProductionParser parser = new ProductionParser ();
        SymbolLibrary lib = new DummySymbolLib ();
        ParserException ex = Assertions.assertThrows (ParserException.class, () -> parser.parse (lib, 3, "a\r\n\t(b ) )\n c"));
        Assertions.assertEquals ("Error on line 4: Unexpected ) in the rule: a (b ) ) c.", ex.toString ());
        // 0 is an unknown line
        ex = Assertions.assertThrows (ParserException.class, () -> parser.parse (lib, 0, "a\n(b"));
        Assertions.assertEquals ("Error: Unexpected end of the rule: a (b.", ex.toString ());
        testCase (parser, "a (b c)+", "a (b c)+");
    }
}
