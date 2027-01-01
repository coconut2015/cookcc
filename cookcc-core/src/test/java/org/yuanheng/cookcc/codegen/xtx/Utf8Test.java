/*
 * Copyright (c) 2026-2027, Heng Yuan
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
package org.yuanheng.cookcc.codegen.xtx;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.*;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Element;

import org.yuanheng.cookcc.Main;
import org.yuanheng.cookcc.exception.FatalErrorException;

/**
 * Tests lexers that match UTF-8 bytes (<code>-utf8</code>).  Only XTX has
 * them, so {@link XtxLexer} runs the tables.  A UTF-8 lexer and a Unicode
 * lexer with the same patterns must split valid text the same way.
 *
 * @author  Heng Yuan
 */
public class Utf8Test
{
    private final static String[][] TABLES = {
        { "-lexertable", "ecs", "-eob", "off" }, { "-lexertable", "ecs", "-eob", "on" }, { "-lexertable", "full" },
        { "-lexertable", "compressed", "-eob", "off" }, { "-lexertable", "compressed", "-eob", "on" }
    };
    /** The first and the last characters of each row of the UTF-8 table, and characters with case partners. */
    private final static int[] CHARS = {
        0, 'a', 'b', 'k', 'K', 's', 'S', 't', 'x', '1', ' ', '\n', '=', 0x7f, 0x80, 0xe9, 0xc9, 0xff, 0x100, 0x17f, 0x178,
        0x23a, 0x2c65, 0x430, 0x44f, 0x451, 0x42f, 0x7ff, 0x800, 0xfff, 0x1000, 0x212a, 0x4e2d, 0xcfff, 0xd000, 0xd7ff,
        0xe000, 0xfeff, 0xffff, 0x10000, 0x10400, 0x10428, 0x1f600, 0x3ffff, 0x40000, 0xfffff, 0x100000, 0x10ffff
    };

    @TempDir
    File m_folder;

    private File write (String attributes, String lexerAttributes, String... patterns) throws IOException
    {
        StringBuilder b = new StringBuilder ("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<cookcc" + attributes + "><lexer" +
                                             lexerAttributes + ">\n");
        for (int i = 0; i < patterns.length; ++i)
        {
            b.append ("<rule><pattern id=\"p").append (i).append ("\"><![CDATA[").append (patterns[i]).append ("]]></pattern></rule>\n");
        }
        b.append ("</lexer></cookcc>\n");
        File file = new File (m_folder, "grammar.xcc");
        OutputStream os = new FileOutputStream (file);
        try
        {
            os.write (b.toString ().getBytes (StandardCharsets.UTF_8));
        }
        finally
        {
            os.close ();
        }
        return file;
    }

    private String run (String lang, File grammar, String... options) throws Exception
    {
        File out = new File (m_folder, "out.txt");
        List<String> args = new ArrayList<String> (Arrays.asList ("-quiet", "-lang", lang, "-o", out.getPath ()));
        args.addAll (Arrays.asList (options));
        args.add (grammar.getPath ());
        try
        {
            Main.run (args.toArray (new String[args.size ()]));
        }
        catch (FatalErrorException ex)
        {
            // with -lang xtx the message is in the output
            if (!ex.isReported () || !"xtx".equals (lang))
            {
                throw ex;
            }
        }
        return new String (java.nio.file.Files.readAllBytes (out.toPath ()), StandardCharsets.UTF_8);
    }

    private XtxLexer lexer (String mode, String[] table, String... patterns) throws Exception
    {
        String[] options = Arrays.copyOf (table, table.length + 1);
        options[table.length] = mode;
        return new XtxLexer (run ("xtx", write ("", "", patterns), options));
    }

    private static String text (int... chars)
    {
        return new String (chars, 0, chars.length);
    }

    private static List<String> scan (XtxLexer lexer, String text)
    {
        return lexer.scan (lexer.getSymbols (text));
    }

    /**
     * Checks that a UTF-8 lexer and a Unicode lexer split texts the same way.
     */
    private void compare (long seed, String... patterns) throws Exception
    {
        for (String[] table : TABLES)
        {
            XtxLexer utf8 = lexer ("-utf8", table, patterns);
            XtxLexer unicode = lexer ("-unicode", table, patterns);
            Random random = new Random (seed);
            for (int i = 0; i < 400; ++i)
            {
                // a few characters at a time, so that patterns match more than one
                int[] some = new int[1 + random.nextInt (6)];
                for (int j = 0; j < some.length; ++j)
                {
                    some[j] = CHARS[random.nextInt (CHARS.length)];
                }
                int[] chars = new int[1 + random.nextInt (16)];
                for (int j = 0; j < chars.length; ++j)
                {
                    chars[j] = random.nextInt (3) == 0 ? "ab 1=xkst\n".charAt (random.nextInt (10)) : some[random.nextInt (some.length)];
                }
                String text = text (chars);
                Assertions.assertEquals (scan (unicode, text), scan (utf8, text),
                                         () -> Arrays.toString (patterns) + " " + Arrays.toString (table) + " " + Arrays.toString (chars));
            }
        }
    }

    @Test
    public void testSameTokensAsUnicode () throws Exception
    {
        compare (1, "[a-z]+", "\u00e9+", "a.b", "[^a-z\\n]{2}", "[\u0430-\u044f]+");
        compare (2, "[\\u{800}-\\ud7ff\\ue000-\\uffff]+", "[\\u{10000}-\\u{10ffff}]", "[\\x80-\\u07ff]+", "[^\\x00-\\u{fffff}]x");
        compare (3, "^.", "\\W+", "\\w+$", "[^[:alpha:]]b", "\\xe9\\xff|\\u{100}");
        compare (4, "(?s:.)", "(\u4e2d|\ud83d\ude00|a)+", "[\u0451\u4e2d\\x7f]{1,3}b", "\"\u044f\"\\ud83d\\ude00");
    }

    @Test
    public void testNocase () throws Exception
    {
        compare (5, "(?i:k+)", "(?i:task)", "(?i:[s-t])x", "(?i:\u00e9)", "(?i:[^k])b");
        compare (6, "(?i:\\u{23a})+", "(?i:\\u{10400})", "(?i:\u044f(?-i:\u0451))", "(?i:\\xff)");
        XtxLexer lexer = lexer ("-utf8", TABLES[0], "(?i:k)", "(?i:\\u{23a})", "(?i:s)a");
        // partners with 1 and 3 bytes, 2 and 3, and 1 and 2
        Assertions.assertEquals (Arrays.asList ("p0:k", "p0:K", "p0:\u212a", "p1:\u023a", "p1:\u2c65", "p2:sa", "p2:\u017fa", "p2:Sa", "default:s"),
                                 scan (lexer, "kK\u212a\u023a\u2c65sa\u017faSas"));
        // one character never matches two
        lexer = lexer ("-utf8", TABLES[0], "(?i:\u00df)", "(?i:=ss)", "(?i:\ufb01)", "(?i:\u03c3)");
        Assertions.assertEquals (Arrays.asList ("p0:\u00df", "p0:\u1e9e", "p1:=SS", "p1:=\u017fs", "default:=", "p0:\u00df", "default:=", "p0:\u1e9e", "p2:\ufb01", "default:f", "default:i",
                                                "p3:\u03c3", "p3:\u03a3", "p3:\u03c2"),
                                 scan (lexer, "\u00df\u1e9e=SS=\u017fs=\u00df=\u1e9e\ufb01fi\u03c3\u03a3\u03c2"));
        // a named class has ASCII letters, and with nocase what matches them
        lexer = lexer ("-utf8", TABLES[0], "(?i:a[[:alpha:]])", "b[[:alpha:]]", "(?i:c\\w)", "d\\w");
        Assertions.assertEquals (Arrays.asList ("p0:a\u212a", "default:a", "default:\u00e9", "default:b", "default:\u212a", "p2:c\u017f", "default:d", "default:\u017f"),
                                 scan (lexer, "a\u212aa\u00e9b\u212ac\u017fd\u017f"));
    }

    @Test
    public void testTrailingContext () throws Exception
    {
        // fixed in bytes, fixed in characters, and not fixed
        compare (7, "\u00e9\u044f/x+", "..?/\u4e2d", "a./x+", "[^x]+/x.");
        compare (8, "(?i:kat)/[a-z]+", "[a-z]+/(?i:s)", "x+/(?i:k\u0451)", "\u4e2d/[^a]*b");
        compare (9, "[ab\u00e9]+/[\u00e9\ud83d\ude00]+b", "\u044f*x/\u4e2d*", "[k\u212a]+/(?i:k+)x", "a.*$");
    }

    /**
     * A class without characters matches nothing, and the rest of a pattern
     * only matches without it.
     */
    @Test
    public void testEmptyClass () throws Exception
    {
        String empty = "[^\\x00-\\u{10ffff}]";
        compare (10, "a" + empty, "\u00e9" + empty + "?x", "b" + empty + "*/\u4e2d", empty);
        XtxLexer lexer = lexer ("-utf8", TABLES[0], "a" + empty, "\u00e9" + empty + "?x", "b" + empty + "*/\u4e2d", empty);
        Assertions.assertEquals (Arrays.asList ("default:a", "p1:\u00e9x", "p2:b", "default:\u4e2d", "default:b"),
                                 scan (lexer, "a\u00e9xb\u4e2db"));
    }

    @Test
    public void testLengths () throws Exception
    {
        checkTrail ("(?i:task)/[a-z]+", "start", "4", "true");
        checkTrail ("(?i:date)/[a-z]+", "start", "4", "false");
        checkTrail ("task/[a-z]+", "start", "4", "false");
        checkTrail ("(?i:ta(?-i:sk))/[a-z]+", "start", "4", "false");
        checkTrail ("\u00e9\u4e2d\ud83d\ude00/x+", "start", "9", "false");
        checkTrail ("./x+", "start", "1", "true");
        checkTrail ("[\u0430-\u044f]{3}/x+", "start", "6", "false");
        checkTrail ("(\u00e9|ab)/x+", "start", "2", "false");
        checkTrail ("x+/[\u00e9\u4e2d]", "end", "1", "true");
        checkTrail ("x+/(?i:[t\u4e2d])", "end", "1", "true");
        checkTrail ("x+$", "end", "1", "false");
    }

    private void checkTrail (String pattern, String from, String length, String wholeChars) throws Exception
    {
        Element root = XtxReader.parse (run ("xtx", write (" utf8=\"true\"", "", pattern)));
        Element trail = XtxReader.child (XtxReader.child (XtxReader.child (root, "lexer"), "case"), "trail");
        Assertions.assertEquals (from + length + wholeChars,
                                 trail.getAttribute ("from") + trail.getAttribute ("length") + trail.getAttribute ("wholechars"), pattern);
    }

    @Test
    public void testGroups () throws Exception
    {
        compare (10, "(?<one>.)(?<rest>[^=\\n]*)=(?<last>.)", "(?<k>(?i:k))(?<s>(?i:s))x*");
        compare (11, "(?<a>[\u0430-\u044f]+)(?<b>=+)(?<c>[\u4e2d\ud83d\ude00]+)", "(?<n>[ab]+)(?<m>\u4e2d.)");
    }

    /**
     * The next group can be empty, so no character tells where it starts.
     * The position is then the end of the match, even if the input goes on
     * with a character that the group can start with.
     */
    @Test
    public void testEmptyGroupAtEnd () throws Exception
    {
        String[] patterns = { "(?<g>[a-c\u4e2d]*)(?<h>x*)", "(?<i>1+)(?<j>x*)/=x", "(?<k>[d-f]+)(?<l>-?)(?<m>y*)" };
        for (String mode : new String[] { "-utf8", "-unicode" })
        {
            for (String[] table : TABLES)
            {
                XtxLexer lexer = lexer (mode, table, patterns);
                Assertions.assertEquals (Arrays.asList ("p0:abc|g=abc|h="), scan (lexer, "abc"));
                Assertions.assertEquals (Arrays.asList ("p0:a\u4e2d|g=a\u4e2d|h=", "default:!", "p0:axx|g=a|h=xx"), scan (lexer, "a\u4e2d!axx"));
                Assertions.assertEquals (Arrays.asList ("p0:xx|g=|h=xx"), scan (lexer, "xx"));
                // the x after = is not in the text of the token
                Assertions.assertEquals (Arrays.asList ("p1:11|i=11|j=", "default:=", "p0:x|g=|h=x"), scan (lexer, "11=x"));
                Assertions.assertEquals (Arrays.asList ("p2:de|k=de|l=|m=", "p0:a|g=a|h=", "p2:d-y|k=d|l=-|m=y"), scan (lexer, "dead-y"));
            }
        }
        compare (12, "(?<g>[a-c\u4e2d]*)(?<h>x*)", "(?<k>[\u0430-\u044f]+)(?<l>=?)(?<m>\ud83d\ude00*)");
    }

    @Test
    public void testGroupWithSharedFirstByte () throws Exception
    {
        // different letters, but the second group can start with the first byte of a letter in the first
        String pattern = "(?<a>[\u0440-\u0447]+)(?<b>[\u0448-\u044f]+)";
        lexer ("-unicode", TABLES[0], pattern);
        String xtx = run ("xtx", write ("", "", pattern), "-utf8");
        Assertions.assertTrue (xtx.contains ("cannot tell where group a ends"), xtx);
    }

    private int[] utf8 (String hex)
    {
        String[] parts = hex.split (" ");
        int[] bytes = new int[parts.length];
        for (int i = 0; i < bytes.length; ++i)
        {
            bytes[i] = Integer.parseInt (parts[i], 16);
        }
        return bytes;
    }

    @Test
    public void testAllCharacters () throws Exception
    {
        // . and \n accept each character, and there are no other ways to accept
        XtxLexer lexer = lexer ("-utf8", TABLES[0], ".|\\n");
        int count = 0;
        for (int ch = 0; ch <= Character.MAX_CODE_POINT; ++ch)
        {
            if (ch >= Character.MIN_SURROGATE && ch <= Character.MAX_SURROGATE)
            {
                continue;
            }
            int state = 0;
            for (int symbol : lexer.getSymbols (text (ch)))
            {
                state = lexer.move (state, symbol);
                Assertions.assertNotEquals (0, state, Integer.toHexString (ch));
            }
            Assertions.assertEquals (1, lexer.getAccept (state), Integer.toHexString (ch));
            ++count;
        }
        Assertions.assertEquals (count, countPaths (lexer, 0, 0));
    }

    private static int countPaths (XtxLexer lexer, int state, int depth)
    {
        Assertions.assertTrue (depth <= 4);
        int count = 0;
        for (int symbol = 0; symbol < 256; ++symbol)
        {
            int next = lexer.move (state, symbol);
            if (next != 0)
            {
                count += (lexer.getAccept (next) == 1 ? 1 : 0) + countPaths (lexer, next, depth + 1);
            }
        }
        return count;
    }

    @Test
    public void testSingleCharacters () throws Exception
    {
        // a class with only one character matches it and not its neighbors
        for (int ch : CHARS)
        {
            XtxLexer lexer = lexer ("-utf8", TABLES[0], String.format ("[\\u{%x}]", ch), String.format ("\\u{%x}x", ch));
            Assertions.assertEquals (Arrays.asList ("p0:" + text (ch)), scan (lexer, text (ch)));
            Assertions.assertEquals (Arrays.asList ("p1:" + text (ch, 'x')), scan (lexer, text (ch, 'x')));
            for (int other : new int[]{ ch - 1, ch + 1 })
            {
                if (other >= 0 && other <= Character.MAX_CODE_POINT && (other < Character.MIN_SURROGATE || other > Character.MAX_SURROGATE))
                {
                    Assertions.assertEquals (Arrays.asList ("default:" + text (other)), scan (lexer, text (other)));
                }
            }
        }
    }

    @Test
    public void testMalformed () throws Exception
    {
        // bytes that never start a character, overlong forms, surrogates, too large, and cut off
        for (String hex : new String[]{ "80", "bf", "c0 80", "c1 bf", "f5 80 80 80", "ff", "e0 80 80", "e0 9f bf", "f0 80 80 80",
                                        "f0 8f bf bf", "ed a0 80", "ed bf bf", "f4 90 80 80", "c3", "e4 b8", "f0 9f 98", "e4", "f0" })
        {
            int[] bytes = utf8 (hex);
            for (String[] table : TABLES)
            {
                XtxLexer lexer = lexer ("-utf8", table, "[^a]", "a.b", "a");
                List<String> expected = new ArrayList<String> ();
                for (String part : hex.split (" "))
                {
                    expected.add ("malformed:" + part);
                }
                Assertions.assertEquals (expected, lexer.scan (bytes), hex);
                // between characters
                int[] around = new int[bytes.length + 2];
                around[0] = 'a';
                System.arraycopy (bytes, 0, around, 1, bytes.length);
                around[around.length - 1] = 'b';
                expected.add (0, "p2:a");
                expected.add ("p0:b");
                Assertions.assertEquals (expected, lexer.scan (around), hex);
            }
        }
    }

    @Test
    public void testRandomBytes () throws Exception
    {
        int[] some = { 'a', 0x80, 0x8f, 0x90, 0x9f, 0xa0, 0xbf, 0xc0, 0xc2, 0xdf, 0xe0, 0xe1, 0xed, 0xee, 0xef, 0xf0, 0xf1, 0xf4, 0xf5 };
        for (String[] table : TABLES)
        {
            XtxLexer lexer = lexer ("-utf8", table, ".|\\n");
            Random random = new Random (12);
            for (int i = 0; i < 5000; ++i)
            {
                byte[] bytes = new byte[1 + random.nextInt (8)];
                for (int j = 0; j < bytes.length; ++j)
                {
                    bytes[j] = (byte)some[random.nextInt (some.length)];
                }
                Assertions.assertEquals (decode (bytes), lexer.scan (XtxLexer.getSymbols (bytes)), Arrays.toString (bytes));
            }
        }
    }

    // splits bytes with Java's own decoder
    private static List<String> decode (byte[] bytes)
    {
        List<String> tokens = new ArrayList<String> ();
        for (int pos = 0; pos < bytes.length;)
        {
            int length = 0;
            for (int n = 1; n <= 4 && pos + n <= bytes.length && length == 0; ++n)
            {
                try
                {
                    String text = StandardCharsets.UTF_8.newDecoder ().decode (ByteBuffer.wrap (bytes, pos, n)).toString ();
                    tokens.add ("p0:" + text);
                    length = n;
                }
                catch (CharacterCodingException ex)
                {
                    // try more bytes
                }
            }
            if (length == 0)
            {
                tokens.add ("malformed:" + Integer.toHexString (bytes[pos] & 0xff));
                length = 1;
            }
            pos += length;
        }
        return tokens;
    }

    private static List<String> warnings (String xtx) throws Exception
    {
        List<String> types = new ArrayList<String> ();
        for (Element elm : XtxReader.children (XtxReader.child (XtxReader.parse (xtx), "messages"), "warning"))
        {
            types.add (elm.getAttribute ("type") + ":" + elm.getAttribute ("id"));
        }
        return types;
    }

    private String runWithWarnings (File grammar) throws Exception
    {
        File out = new File (m_folder, "out.txt");
        Main.run (new String[]{ "-lang", "xtx", "-o", out.getPath (), grammar.getPath () });
        return new String (java.nio.file.Files.readAllBytes (out.toPath ()), StandardCharsets.UTF_8);
    }

    @Test
    public void testWarnings () throws Exception
    {
        String attributes = " warnbackup=\"true\"";
        // all characters are covered; the bytes that are not characters do not count
        Assertions.assertEquals (Collections.emptyList (),
                                 warnings (runWithWarnings (write (" utf8=\"true\"", attributes, ".|\\n", "\u4e2d+", "<<EOF>>"))));
        Assertions.assertEquals (Arrays.asList ("incomplete-state:"),
                                 warnings (runWithWarnings (write (" utf8=\"true\"", attributes, ".", "<<EOF>>"))));
        // backup between two characters is still worth a warning
        Assertions.assertEquals (Arrays.asList ("backup:p1"),
                                 warnings (runWithWarnings (write (" utf8=\"true\"", attributes, ".|\\n", "\u4e2dabc", "<<EOF>>"))));
        Assertions.assertEquals (Arrays.asList ("unreachable:p1"),
                                 warnings (runWithWarnings (write (" utf8=\"true\"", attributes, ".|\\n", "\u4e2d", "<<EOF>>"))));
    }

    @Test
    public void testSurrogates () throws Exception
    {
        for (String pattern : new String[]{ "\\ud800", "[\\ud800-\\udfff]", "[a\\udc00]", "\"\\udfff\"", "\\u{d83d}", "[\\ud83d\\ude00]" })
        {
            String xtx = run ("xtx", write (" utf8=\"true\"", "", pattern));
            Assertions.assertTrue (xtx.contains ("is half of a surrogate pair, which is not a character in UTF-8"), xtx);
            Assertions.assertTrue (xtx.contains ("id=\"p0\" offset=\""), xtx);
        }
        // a range over them is fine, and so is a pair.  Unlike in a Unicode
        // lexer, the range does not match a pair as two halves.
        XtxLexer lexer = lexer ("-utf8", TABLES[0], "[\\u0000-\\uffff]", "\\ud83d\\ude00");
        Assertions.assertEquals (Arrays.asList ("p0:\ud7ff", "p0:\ue000", "p1:\ud83d\ude00"), scan (lexer, "\ud7ff\ue000\ud83d\ude00"));
        Assertions.assertEquals (Arrays.asList ("malformed:ed", "malformed:a0", "malformed:80"), lexer.scan (utf8 ("ed a0 80")));
    }

    @Test
    public void testOutOfRange () throws Exception
    {
        String xtx = run ("xtx", write (" utf8=\"true\"", "", "\\u{110000}"));
        Assertions.assertTrue (xtx.contains ("out of range"), xtx);
    }

    @Test
    public void testNotAllowed () throws Exception
    {
        for (String lang : new String[]{ "java", "plain" })
        {
            IllegalArgumentException ex = Assertions.assertThrows (IllegalArgumentException.class, () -> generate (lang, write (" utf8=\"true\"", "", "a")));
            Assertions.assertEquals ("utf8 can only be used with -lang xtx.  For other output, use unicode instead.", ex.getMessage ());
            ex = Assertions.assertThrows (IllegalArgumentException.class, () -> generate (lang, write ("", "", "a"), "-utf8"));
            Assertions.assertTrue (ex.getMessage ().startsWith ("utf8 can only"), ex.getMessage ());
        }
        String both = "utf8 and unicode cannot be used together.";
        Assertions.assertTrue (run ("xtx", write (" utf8=\"true\" unicode=\"true\"", "", "a")).contains (both));
        Assertions.assertTrue (run ("xtx", write (" unicode=\"true\"", "", "a"), "-utf8").contains (both));
        Assertions.assertTrue (run ("xtx", write (" utf8=\"true\"", "", "a"), "-unicode").contains (both));
    }

    private void generate (String lang, File grammar, String... options)
    {
        List<String> args = new ArrayList<String> (Arrays.asList ("-quiet", "-lang", lang));
        if ("plain".equals (lang))
        {
            args.addAll (Arrays.asList ("-o", new File (m_folder, "plain.txt").getPath ()));
        }
        else
        {
            args.addAll (Arrays.asList ("-d", m_folder.getPath ()));
        }
        args.addAll (Arrays.asList (options));
        args.add (grammar.getPath ());
        try
        {
            Main.run (args.toArray (new String[args.size ()]));
        }
        catch (RuntimeException ex)
        {
            throw ex.getCause () instanceof IllegalArgumentException ? (IllegalArgumentException)ex.getCause () : ex;
        }
        catch (Exception ex)
        {
            throw new AssertionError (ex);
        }
    }

    @Test
    public void testAttribute () throws Exception
    {
        XtxLexer lexer = lexer ("-utf8", TABLES[0], "a");
        Assertions.assertEquals ("true", lexer.getAttribute ("utf8"));
        Assertions.assertEquals ("false", lexer.getAttribute ("unicode"));
        Assertions.assertEquals ("", lexer ("-unicode", TABLES[0], "a").getAttribute ("utf8"));
        Assertions.assertFalse (run ("xtx", write (" utf8=\"false\"", "", "a")).contains ("utf8"));
        // the grammar keeps it, but not the option
        Assertions.assertTrue (run ("xcc", write (" utf8=\"true\"", "", "a")).contains ("<cookcc utf8=\"true\">"));
        Assertions.assertFalse (run ("xcc", write ("", "", "a"), "-utf8").contains ("utf8"));
    }

    @Test
    public void testSharedStates () throws Exception
    {
        // many characters, but few states: the last bytes are shared
        XtxLexer lexer = lexer ("-utf8", TABLES[0], ".{20}");
        Assertions.assertTrue (lexer.getStateCount () < 220, "" + lexer.getStateCount ());
    }
}
