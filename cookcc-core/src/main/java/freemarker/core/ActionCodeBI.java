/*
 * Copyright (c) 2008-2026, Heng Yuan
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
package freemarker.core;

import java.util.ArrayList;

import freemarker.ext.beans.StringModel;
import freemarker.template.TemplateException;
import freemarker.template.TemplateModel;

/**
 * The <code>?actioncode</code> FreeMarker built-in, which splits a parser
 * action into code and value references so that the template can substitute
 * them.  For example, in a template:
 * <pre>
 * &lt;#list p.action?actioncode() as a&gt;&lt;#if a_index % 2 == 0&gt;${a}&lt;#else&gt;...&lt;/#if&gt;&lt;/#list&gt;
 * </pre>
 * Elements at even indexes are code; elements at odd indexes are the value
 * references with the <code>$</code> removed: <code>"$"</code> for
 * <code>$$</code>, or the position (<code>"1"</code>, <code>"2"</code>, ...)
 * for <code>$1</code>, <code>$2</code>, ....  Those in literals and comments are
 * code.  See {@link #parseActionCode}.
 * <p>
 * The target must be a beans-wrapped string.
 *
 * @author  Heng Yuan
 */
public class ActionCodeBI extends BuiltIn
{
    @SuppressWarnings ("unchecked")
    public static void init ()
    {
        BuiltIn.BUILT_INS_BY_NAME.put ("actioncode", new ActionCodeBI ());
    }

    @Override
    TemplateModel _eval (Environment env) throws TemplateException
    {
        TemplateModel model = target.eval (env);
        if (!(model instanceof StringModel))
            throw new UnexpectedTypeException (target, model, "string", new Class[] { StringModel.class }, env);
        StringModel seq = (StringModel)model;
        return new ActionCodeBuilder (seq);
    }

    /**
     * A very simple utility function that splits user action code based on
     * $$ and $[0-9]+ deliminators.  This is useful for substitution purposes
     * in the generated code.  Those in string and character literals and in
     * comments stay part of the code, as in bison.
     * <p>
     * The reason why the parser didn't do this step automatically is to allow
     * customizable deliminator patterns.
     * <p>
     * An example:
     * <p>
     * parseAction ("abc$$def$1hij")
     * <p>
     * would return {"abc", "$", "def", "1", "hij"}.
     * <p>
     * The first version was written by gloomyturkey on mitbbs.
     *
     * @param   input
     *          the user action code.
     * @return  the splitted strings
     */
    public static String[] parseActionCode (String input)
    {
        ArrayList<String> list = new ArrayList<String> ();
        int length = input.length ();
        int start = 0;
        int i = 0;
        while (i < length)
        {
            int end = skipText (input, i);
            if (end > i)
            {
                i = end;
                continue;
            }
            if (input.charAt (i) == '$' && i + 1 < length)
            {
                end = i + 1;
                if (input.charAt (end) == '$')
                {
                    ++end;
                }
                else
                {
                    while (end < length && isDigit (input.charAt (end)))
                    {
                        ++end;
                    }
                }
                if (end > i + 1)
                {
                    list.add (input.substring (start, i));
                    // a number that starts with 0 would be octal in the generated code
                    list.add (input.substring (i + 1, end).replaceFirst ("^0+(?=[0-9])", ""));
                    start = end;
                    i = end;
                    continue;
                }
            }
            ++i;
        }
        if (start < length)
        {
            list.add (input.substring (start));
        }
        return list.toArray (new String[list.size ()]);
    }

    /**
     * Checks if an action has a return statement with a value.  Those in
     * literals and comments do not count.
     *
     * @param   input
     *          the user action code.
     * @return  true if there is a return that is not followed by a semicolon.
     */
    public static boolean returnsValue (String input)
    {
        int length = input.length ();
        int i = 0;
        // whether the last word was a return
        boolean found = false;
        while (i < length)
        {
            int end = skipText (input, i);
            char ch = input.charAt (i);
            if (end > i && ch == '/')
            {
                // a comment can be between the return and the value
                i = end;
                continue;
            }
            if (Character.isWhitespace (ch))
            {
                ++i;
                continue;
            }
            if (found && ch != ';')
            {
                return true;
            }
            found = false;
            if (end == i)
            {
                while (end < length && Character.isJavaIdentifierPart (input.charAt (end)))
                {
                    ++end;
                }
                found = input.substring (i, end).equals ("return");
                end = Math.max (end, i + 1);
            }
            i = end;
        }
        return false;
    }

    private static boolean isDigit (char ch)
    {
        return ch >= '0' && ch <= '9';
    }

    /**
     * Finds the end of a string literal, a character literal or a comment.
     *
     * @param   input
     *          the action code.
     * @param   start
     *          where the literal or comment could start.
     * @return  the position after it, or start if there is none.  A literal
     *          that does not end on its line and a comment that does not end
     *          are none.
     */
    private static int skipText (String input, int start)
    {
        char quote = input.charAt (start);
        if (quote == '/')
        {
            if (input.startsWith ("//", start))
            {
                int end = input.indexOf ('\n', start);
                return end < 0 ? input.length () : end;
            }
            if (input.startsWith ("/*", start))
            {
                int end = input.indexOf ("*/", start + 2);
                return end < 0 ? start : end + 2;
            }
            return start;
        }
        if (quote != '"' && quote != '\'')
        {
            return start;
        }
        for (int i = start + 1; i < input.length (); ++i)
        {
            char ch = input.charAt (i);
            if (ch == quote)
            {
                return i + 1;
            }
            if (ch == '\n')
            {
                break;
            }
            if (ch == '\\')
            {
                ++i;
            }
        }
        return start;
    }
}
