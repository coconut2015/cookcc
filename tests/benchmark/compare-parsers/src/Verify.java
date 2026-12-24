/*
 * Copyright (c) 2026, Heng Yuan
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
package bench;

import java.util.ArrayList;

/**
 * Checks that all of the parsers build the same trees, and that they reject the
 * same texts.
 */
public class Verify
{
    /** Valid statements, each followed by one with parentheses that has the same tree, or by null. */
    private final static String[][] VALID =
    {
        { "", null },
        { " -- only a comment", null },
        { "select 1;", null },
        { "select 1 - 2 - 3;", "select (1 - 2) - 3;" },
        { "select 1 + 2 * 3 - 4;", "select (1 + (2 * 3)) - 4;" },
        { "select 8 / 4 * 2 % 3;", "select ((8 / 4) * 2) % 3;" },
        { "select - 1 * 2;", "select (- 1) * 2;" },
        { "select 1 * - - 2 + 3;", "select (1 * (-(-2))) + 3;" },
        { "select a || b + c;", "select (a || b) + c;" },
        { "select a or b and c or d;", "select (a or (b and c)) or d;" },
        { "select not a = b and not not c;", "select (not (a = b)) and (not (not c));" },
        { "select a between b + 1 and c and d;", "select (a between (b + 1) and c) and d;" },
        { "select a.b * 2, a.*, *, f(x) + 1 y, f (), g (1, a.b) as z from t;", null },
        { "select a from (select 1) b, c left outer join d as e on e.f = c.g and 1 = 1 inner join h on true;", null },
        { "select a union select b union all select c order by a desc, b asc, c limit 1 offset 2;", null },
        { "select a union all select b union select c;", null },
        { "select distinct count (*), count (a + 1) from t where a in (1) and b not in (select 1) group by a, b having a > 1;", null },
        { "select case when a then 1 when b then 2 end, case when a then b else c end, cast (a + 1 as decimal (1, 2));", null },
        { "select a is null, a is not null, a not like 'b''c', a not between 1 and 2, exists (select 1), (select 1) + 1;", null },
        { "insert into t values (1, 'a'), (null, 1.5e+3); insert into t (a, b) select 1, 2; insert into t select *;", null },
        { "update t set a = 1, b = c = d where e; update t set a = b; delete from t; delete from t where a;", null },
        { "create table t (a integer, b varchar (10) not null unique default (1 + 2) not null references u (v) null);", null },
    };

    private final static String[] INVALID =
    {
        ";", "select", "select 1", "select ;", "select 1;;", "select 1 select 2;", "select a b c;", "select a. ;", "select 1 = 2 = 3;",
        "select (1;", "select 1);", "select () ;", "select a, ;", "select , a;", "select 1 +;", "select * 1;", "select a not b;",
        "select a between 1;", "select a between b or c and d;", "select a in ();", "select a in 1;", "select a is 1;",
        "select a from;", "select a from b join c;", "select a from b join c on;", "select a from b left c on 1;",
        "select a from (b);", "select a where;", "select a group a;", "select a having;", "select a order b;", "select a limit b;",
        "select a limit 1 union select b;", "select a offset 1;", "select case end;", "select case when a end;", "select cast (a);",
        "select count ();", "select exists (1);", "select f (,);", "select f (*);", "select a.b.c;", "select 'a;", "select #;",
        "insert into t;", "insert t values (1);", "insert into t values ();", "insert into t values (1;", "insert into t () values (1);",
        "insert into t (1) values (1);", "update t;", "update t set;", "update t set a;", "update t set a = 1,;", "update set a = 1;",
        "delete t;", "delete from;", "create table t;", "create table t ();", "create table t (a);", "create table t (a integer,);",
        "create table t (a b);", "create table t (a integer not);", "create table t (a varchar);", "create table t (a integer primary);",
        "drop table t;", "select select;", "access;", "a;", "select a from select;"
    };

    public static void main (String[] args) throws Exception
    {
        ArrayList<String> texts = new ArrayList<String> ();
        for (String[] entry : VALID)
        {
            texts.add (entry[0]);
        }
        texts.add (Inputs.SMALL);
        int count = texts.size ();
        for (String script : Inputs.scripts (CompareBench.COUNT, CompareBench.SIZE))
        {
            texts.add (script);
        }
        int statements = 0;
        int tokens = 0;
        long characters = 0;
        boolean same = true;
        String[] expected = new String[texts.size ()];
        for (String name : Parsers.NAMES)
        {
            BenchParser parser = Parsers.create (name);
            for (int i = 0; i < expected.length; ++i)
            {
                Script script = new Script (texts.get (i), parser.numbers ());
                parser.none (script.types, script.values);
                String tree = tree (parser, script, false);
                if (expected[i] == null)
                {
                    expected[i] = tree;
                    if (i >= count)
                    {
                        statements += Tree.s_all.size ();
                        tokens += script.count;
                        characters += script.text.length ();
                    }
                }
                same &= equal (name + " tokens", script.text, expected[i], tree);
                same &= equal (name + " text", script.text, expected[i], tree (parser, script, true));
                if (i < VALID.length && VALID[i][1] != null)
                {
                    same &= equal (name + " parentheses", script.text, tree,
                                   tree (parser, new Script (VALID[i][1], parser.numbers ()), true));
                }
            }
            for (String text : INVALID)
            {
                Script script = new Script (text, parser.numbers ());
                same &= rejects (name + " none", text, () -> parser.none (script.types, script.values));
                same &= rejects (name + " tree", text, () -> parser.tree (script.types, script.values));
                same &= rejects (name + " text", text, () -> parser.text (script.text));
            }
        }
        if (!same)
        {
            System.exit (1);
        }
        System.out.println (statements + " statements, " + tokens + " tokens, " + characters + " characters: the same trees from all "
                            + Parsers.NAMES.length + " parsers, which also reject the same " + INVALID.length + " texts");
    }

    private static String tree (BenchParser parser, Script script, boolean text) throws Exception
    {
        Tree.s_all = new ArrayList<Node> ();
        if (text)
        {
            parser.text (script.text);
        }
        else
        {
            parser.tree (script.types, script.values);
        }
        return Tree.s_all.toString ();
    }

    private static boolean equal (String name, String text, String expected, String actual)
    {
        if (expected.equals (actual))
        {
            return true;
        }
        int i = 0;
        while (i < expected.length () && i < actual.length () && expected.charAt (i) == actual.charAt (i))
        {
            ++i;
        }
        System.out.println ("MISMATCH " + name + " in " + part (text, 0) + ": " + part (actual, i) + " instead of " + part (expected, i));
        return false;
    }

    private static String part (String text, int start)
    {
        return "\"" + text.substring (start, Math.min (start + 80, text.length ())) + "\"";
    }

    private static boolean rejects (String name, String text, Run run)
    {
        try
        {
            run.run ();
        }
        catch (Throwable ex)
        {
            // such as a NullPointerException in the code around the parser
            if (ex instanceof RuntimeException && !(ex instanceof IllegalArgumentException))
            {
                System.out.println ("MISMATCH " + name + " fails with " + ex + " for " + part (text, 0));
                return false;
            }
            // each tool has its own exceptions, and JavaCC throws an Error for
            // a character that starts no token
            return true;
        }
        System.out.println ("MISMATCH " + name + " accepts " + part (text, 0));
        return false;
    }
}
