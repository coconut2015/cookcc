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

import java.util.Random;

/** Writes the SQL that the parsers read.  It is the same each time. */
public class Inputs
{
    /** One statement, for the measurements with many small inputs. */
    public final static String SMALL =
        "select id, customer_name from orders where total >= 12.5 and status <> 'it''s ok' order by id; -- done\n";

    private final static String[] TABLES =
    {
        "customers", "orders", "order_items", "products", "invoices", "payments", "employees", "departments",
        "suppliers", "shipments"
    };

    private final static String[] COLUMNS =
    {
        "id", "customer_id", "order_id", "product_id", "first_name", "last_name", "email", "created_at", "updated_at",
        "status", "total", "quantity", "unit_price", "discount", "description", "country", "city", "zip", "phone",
        "due_date", "paid", "salary", "manager_id", "weight", "notes"
    };

    private final static String[] ALIASES = { "a", "b", "c", "o", "p", "t1", "t2", "x" };

    private final static String[] FUNCTIONS = { "lower", "upper", "abs", "round", "length", "substr", "total_of", "nvl" };

    private final static String[] STRINGS =
    {
        "'open'", "'closed'", "'New York'", "'it''s late'", "'%smith%'", "'2026-12-23'", "''", "'a longer note about the order'"
    };

    private final static String[] COMPARISONS = { " = ", " = ", " = ", " <> ", " < ", " > ", " <= ", " >= " };

    private final static String[] OPERATORS = { " + ", " - ", " * ", " / ", " % ", " || " };

    private final static String[] TYPES =
    {
        "integer", "bigint", "boolean", "text", "date", "timestamp", "varchar (40)", "varchar(255)", "decimal (12, 2)"
    };

    private final static String[] CONSTRAINTS = { " not null", " null", " unique", " default 0", " default 'none'" };

    private final Random m_random;
    private final StringBuilder m_text = new StringBuilder ();

    private Inputs (long seed)
    {
        m_random = new Random (seed);
    }

    /**
     * @param   count
     *          the number of scripts.
     * @param   size
     *          the least number of characters in each one.
     */
    public static String[] scripts (int count, int size)
    {
        String[] scripts = new String[count];
        for (int i = 0; i < count; ++i)
        {
            Inputs writer = new Inputs (i + 1);
            while (writer.m_text.length () < size)
            {
                writer.statement ();
            }
            scripts[i] = writer.m_text.toString ();
        }
        return scripts;
    }

    private boolean chance (int percent)
    {
        return m_random.nextInt (100) < percent;
    }

    private Inputs add (String text)
    {
        m_text.append (text);
        return this;
    }

    private Inputs any (String[] words)
    {
        return add (words[m_random.nextInt (words.length)]);
    }

    private void statement ()
    {
        if (chance (15))
        {
            add ("-- the ").any (TABLES).add (" that changed since the last report\n");
        }
        int kind = m_random.nextInt (100);
        if (kind < 55)
        {
            query ("", 3);
        }
        else if (kind < 75)
        {
            insert ();
        }
        else if (kind < 88)
        {
            update ();
        }
        else if (kind < 94)
        {
            add ("delete from ").any (TABLES);
            where ("", 2);
        }
        else
        {
            create ();
        }
        add (";\n\n");
    }

    private void query (String indent, int depth)
    {
        select (indent, depth);
        if (chance (5))
        {
            add ("\n").add (indent).add (chance (50) ? "union all\n" : "union\n").add (indent);
            select (indent, depth);
        }
        if (chance (35))
        {
            add ("\n").add (indent).add ("order by ");
            for (int i = m_random.nextInt (2); i >= 0; --i)
            {
                column ();
                add (chance (30) ? " desc" : chance (15) ? " asc" : "").add (i > 0 ? ", " : "");
            }
        }
        if (chance (15))
        {
            add ("\n").add (indent).add ("limit ").add (String.valueOf (10 * (1 + m_random.nextInt (10))));
            add (chance (30) ? " offset 20" : "");
        }
    }

    private void select (String indent, int depth)
    {
        add (chance (8) ? "select distinct " : "select ");
        if (chance (12))
        {
            add (chance (50) ? "*" : "o.*");
        }
        else
        {
            for (int i = m_random.nextInt (6); i >= 0; --i)
            {
                if (chance (60))
                {
                    column ();
                }
                else
                {
                    sum (depth);
                }
                if (chance (25))
                {
                    add (chance (80) ? " as " : " ").any (COLUMNS);
                }
                add (i > 0 ? ", " : "");
            }
        }
        add ("\n").add (indent).add ("from ");
        source (indent, depth);
        while (chance (35))
        {
            if (chance (15))
            {
                add (", ");
                source (indent, depth);
                continue;
            }
            add ("\n").add (indent).add (chance (50) ? "join " : chance (60) ? "left join " : chance (50) ? "inner join " : "right outer join ");
            source (indent, depth);
            add (" on ");
            column ();
            add (" = ");
            column ();
        }
        if (chance (70))
        {
            where (indent, depth);
        }
        if (chance (15))
        {
            add ("\n").add (indent).add ("group by ");
            column ();
            if (chance (40))
            {
                add ("\n").add (indent).add ("having count(*) > ").add (String.valueOf (m_random.nextInt (20)));
            }
        }
    }

    private void source (String indent, int depth)
    {
        if (depth > 1 && chance (6))
        {
            add ("(");
            query (indent + "    ", depth - 2);
            add (") ").any (ALIASES);
            return;
        }
        any (TABLES);
        if (chance (60))
        {
            add (chance (20) ? " as " : " ").any (ALIASES);
        }
    }

    private void where (String indent, int depth)
    {
        add ("\n").add (indent).add ("where ");
        condition (indent, depth);
        while (chance (45))
        {
            add ("\n").add (indent).add (chance (80) ? "  and " : "   or ");
            condition (indent, depth);
        }
    }

    private void condition (String indent, int depth)
    {
        int kind = m_random.nextInt (100);
        if (depth > 0 && kind < 10)
        {
            add (chance (30) ? "not (" : "(");
            condition (indent, depth - 1);
            add (chance (50) ? " or " : " and ");
            condition (indent, depth - 1);
            add (")");
            return;
        }
        if (depth > 1 && kind < 13)
        {
            add ("exists (");
            query (indent + "    ", depth - 2);
            add (")");
            return;
        }
        column ();
        String not = chance (25) ? " not" : "";
        if (kind < 70)
        {
            any (COMPARISONS);
            sum (depth);
        }
        else if (kind < 78)
        {
            add (" is").add (not).add (" null");
        }
        else if (kind < 86)
        {
            add (not).add (" like ").any (STRINGS);
        }
        else if (kind < 92)
        {
            add (not).add (" between ");
            sum (0);
            add (" and ");
            sum (0);
        }
        else
        {
            add (not).add (" in (");
            if (depth > 1 && chance (30))
            {
                query (indent + "    ", depth - 2);
            }
            else
            {
                list ();
            }
            add (")");
        }
    }

    private void list ()
    {
        for (int i = m_random.nextInt (5); i >= 0; --i)
        {
            literal ();
            add (i > 0 ? ", " : "");
        }
    }

    private void sum (int depth)
    {
        operand (depth);
        while (depth > 0 && chance (30))
        {
            any (OPERATORS);
            operand (depth);
        }
    }

    private void operand (int depth)
    {
        int kind = m_random.nextInt (100);
        if (kind < 40 || depth == 0)
        {
            if (chance (50))
            {
                column ();
            }
            else
            {
                literal ();
            }
        }
        else if (kind < 65)
        {
            literal ();
        }
        else if (kind < 80)
        {
            any (FUNCTIONS).add (chance (50) ? " (" : "(");
            sum (depth - 1);
            while (chance (30))
            {
                add (", ");
                sum (depth - 1);
            }
            add (")");
        }
        else if (kind < 90)
        {
            add ("(");
            sum (depth - 1);
            add (")");
        }
        else if (kind < 94)
        {
            add (chance (50) ? "count(*)" : "count(id)");
        }
        else if (kind < 97)
        {
            add ("case when ");
            condition ("", 0);
            add (" then ");
            sum (0);
            add (" else ");
            sum (0);
            add (" end");
        }
        else
        {
            add ("cast (");
            sum (depth - 1);
            add (" as ").any (TYPES).add (")");
        }
    }

    private void column ()
    {
        if (chance (45))
        {
            any (ALIASES).add (".");
        }
        any (COLUMNS);
    }

    private void literal ()
    {
        int kind = m_random.nextInt (100);
        if (kind < 45)
        {
            add (chance (6) ? "-" : "").add (String.valueOf (m_random.nextInt (chance (50) ? 10 : 100000)));
        }
        else if (kind < 60)
        {
            add (m_random.nextInt (1000) + "." + m_random.nextInt (100));
        }
        else if (kind < 92)
        {
            any (STRINGS);
        }
        else
        {
            add (kind < 96 ? "null" : kind < 98 ? "true" : "false");
        }
    }

    private void insert ()
    {
        add ("insert into ").any (TABLES);
        int columns = 2 + m_random.nextInt (6);
        if (chance (85))
        {
            add (" (");
            for (int i = 0; i < columns; ++i)
            {
                add (i > 0 ? ", " : "").any (COLUMNS);
            }
            add (")");
        }
        if (chance (10))
        {
            add ("\n");
            query ("", 1);
            return;
        }
        add ("\nvalues ");
        for (int row = m_random.nextInt (4); row >= 0; --row)
        {
            add ("(");
            for (int i = 0; i < columns; ++i)
            {
                add (i > 0 ? ", " : "");
                literal ();
            }
            add (row > 0 ? "),\n       " : ")");
        }
    }

    private void update ()
    {
        add ("update ").any (TABLES).add ("\nset ");
        for (int i = m_random.nextInt (4); i >= 0; --i)
        {
            any (COLUMNS).add (" = ");
            sum (2);
            add (i > 0 ? ",\n    " : "");
        }
        if (chance (90))
        {
            where ("", 2);
        }
    }

    private void create ()
    {
        add ("create table ").any (TABLES).add (" (\n    id integer primary key");
        for (int i = 2 + m_random.nextInt (8); i >= 0; --i)
        {
            add (",\n    ").any (COLUMNS).add (" ").any (TYPES);
            if (chance (50))
            {
                any (CONSTRAINTS);
            }
            if (chance (10))
            {
                add (" references ").any (TABLES).add (" (id)");
            }
        }
        add ("\n)");
    }
}
