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

import freemarker.ext.beans.ArrayModel;
import freemarker.template.TemplateException;
import freemarker.template.TemplateModel;

/**
 * The <code>?stringresource</code> FreeMarker built-in, which declares string
 * fields holding the data of a large number array.  It works with
 * {@link JavaStringBI} (<code>?javastring</code>) for arrays too long to fit in
 * a single string literal.
 * <p>
 * If the array fits in one literal (at most 16383 bytes in UTF-8), the result
 * is empty and <code>?javastring</code> later generates an inline string.
 * Otherwise the array is split into pieces, and the result declares one field
 * per piece:
 * <pre>
 *      private final static String s_s1 = "...";
 *      private final static String s_s2 = "...";
 * </pre>
 * The expression that joins them (<code>s_s1.toString () + s_s2.toString ()</code>)
 * is remembered for the array, by identity, so that a later
 * <code>?javastring</code> on the same array refers to the fields.  Field
 * numbers continue across arrays, so each field name is unique within the
 * generated class; call {@link #reset} before generating the next class.
 * <p>
 * Characters are escaped the same way as in <code>?javastring</code>: octal for
 * values smaller than 128, since Java cannot handle certain \\u00XX values such
 * as \r \n \" correctly, and \\u notation for the rest.
 *
 * @author  Heng Yuan
 */
public class JavaStringResourceBI extends BuiltIn
{
    private final static ThreadLocal<JavaStringResourceState> s_state = new ThreadLocal<JavaStringResourceState> ();

    static JavaStringResourceState getState ()
    {
        JavaStringResourceState state = s_state.get ();
        if (state == null)
        {
            state = new JavaStringResourceState ();
            s_state.set (state);
        }
        return state;
    }

    @SuppressWarnings ("unchecked")
    public static void init ()
    {
        BuiltIn.BUILT_INS_BY_NAME.put ("stringresource", new JavaStringResourceBI ());
    }

    @Override
    TemplateModel _eval (Environment env) throws TemplateException
    {
        TemplateModel model = target.eval (env);
        if (!(model instanceof ArrayModel))
            throw new UnexpectedTypeException (target, model, "array", new Class[] { ArrayModel.class }, env);
        ArrayModel seq = (ArrayModel)model;
        return new JavaStringResourceBuilder (seq);
    }

    /**
     * Forgets the string resources declared so far and restarts the field
     * numbering at s_s1.  Call this before generating each class, so that
     * the output does not depend on what was generated earlier in the same
     * JVM (for example, several classes in one annotation processing run).
     * Only the current thread's state is reset, and the thread no longer
     * keeps it.
     */
    public static void reset ()
    {
        s_state.remove ();
    }

    /**
     * Gets the expression that joins the string fields declared for an array.
     *
     * @param   key the array, which must be the same instance passed to
     *              <code>?stringresource</code>.
     * @return  the expression, such as <code>s_s1.toString () + s_s2.toString ()</code>,
     *          or null if no fields were declared for the array.
     */
    public static String getStringResource (Object key)
    {
        return getState ().stringResources.get (key);
    }
}
