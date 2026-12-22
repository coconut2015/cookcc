/*
 * Copyright (c) 2008-2013, Heng Yuan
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

import java.text.MessageFormat;

import org.yuanheng.cookcc.doc.RhsDoc;
import org.yuanheng.cookcc.parser.Production;

import freemarker.ext.beans.BeanModel;
import freemarker.template.TemplateException;
import freemarker.template.TemplateModel;

/**
 * The <code>?type</code> FreeMarker built-in, which casts a value reference
 * in a parser action to the type declared for its grammar symbol.  For
 * example, in a template:
 * <pre>
 * ${rhs?type(a, parser.formats, "yyGetValue (" + a + ")")}
 * </pre>
 * The target is the {@link RhsDoc} of the rule, whose <code>Production</code>
 * property holds the {@link Production}.  The arguments are:
 * <ol>
 * <li>the value reference from {@link ActionCodeBI}: <code>"$"</code> for the
 * left-hand side symbol, or a 1-based position in the right-hand side;</li>
 * <li>the map from each symbol to the {@link MessageFormat} for its type;</li>
 * <li>the expression that gets the value.</li>
 * </ol>
 * The result is the expression formatted with the symbol's format, such as
 * <code>((Integer)yyGetValue (1))</code>, or the expression unchanged if the
 * symbol has no type.
 *
 * @author  Heng Yuan
 */
public class TypeBI extends BuiltIn
{
    @SuppressWarnings ("unchecked")
    public static void init ()
    {
        BuiltIn.BUILT_INS_BY_NAME.put ("type", new TypeBI ());
    }

    @Override
    TemplateModel _eval (Environment env) throws TemplateException
    {
        TemplateModel model = target.eval (env);
        if (!(model instanceof BeanModel))
            throw new UnexpectedTypeException (target, model, "bean", new Class[] { BeanModel.class }, env);
        BeanModel seq = (BeanModel)model;
        return new TypeBuilder (seq);
    }
}
