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
 * This code dumps a number array to Java character string.  This is function is
 * necessary because of the fact that Java cannot handle certain \\u00XX values
 * correctly.  Namely \r \n \" and their corresponding values.  Thus it is
 * necessary to use octal representation (which Java does handle correctly)
 * for numbers smaller than 128, and the rest using \\u notation.
 * <p>
 * This is the <code>?javastring</code> FreeMarker built-in.  The target must be
 * a beans-wrapped array of numbers, and the result is a Java expression that
 * creates the equivalent <code>char[]</code>, such as
 * <code>("\001ሴ").toCharArray ()</code>.  Long arrays are split into
 * several string literals, so that each stays within the class file limit on
 * constant length.  Each piece is then written as <code>"...".toString ()</code>
 * and joined with <code>+</code>, because javac folds a plain
 * <code>"..." + "..."</code> back into one constant, which fails with
 * "constant string too long" once the total passes 65535 bytes (for example, a
 * row of a full table for a Unicode lexer, which has 65537 entries).
 * <p>
 * If {@link JavaStringResourceBI} already declared string fields for the same
 * array, the expression uses those fields instead of repeating the data.
 *
 * @author  Heng Yuan
 */
public class JavaStringBI extends BuiltIn
{
    @SuppressWarnings ("unchecked")
    public static void init ()
    {
        BuiltIn.BUILT_INS_BY_NAME.put ("javastring", new JavaStringBI ());
    }

    @Override
    TemplateModel _eval (Environment env) throws TemplateException
    {
        TemplateModel model = target.eval (env);
        if (!(model instanceof ArrayModel))
            throw new UnexpectedTypeException (target, model, "array", new Class[] { ArrayModel.class }, env);
        ArrayModel seq = (ArrayModel)model;
        return new JavaStringBuilder (seq);
    }

}
