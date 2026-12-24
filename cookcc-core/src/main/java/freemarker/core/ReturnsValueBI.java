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
package freemarker.core;

import freemarker.ext.beans.StringModel;
import freemarker.template.TemplateBooleanModel;
import freemarker.template.TemplateException;
import freemarker.template.TemplateModel;

/**
 * The <code>?returnsvalue</code> FreeMarker built-in, which is true for an
 * action that has a return statement with a value.  For example, in a template:
 * <pre>
 * &lt;#if p.action?returnsvalue&gt;...&lt;/#if&gt;
 * </pre>
 * The target must be a beans-wrapped string.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 * @see     ActionCodeBI#returnsValue(String)
 */
public class ReturnsValueBI extends BuiltIn
{
    @SuppressWarnings ("unchecked")
    public static void init ()
    {
        BuiltIn.BUILT_INS_BY_NAME.put ("returnsvalue", new ReturnsValueBI ());
    }

    @Override
    TemplateModel _eval (Environment env) throws TemplateException
    {
        TemplateModel model = target.eval (env);
        if (!(model instanceof StringModel))
        {
            throw new UnexpectedTypeException (target, model, "string", new Class[] { StringModel.class }, env);
        }
        boolean returns = ActionCodeBI.returnsValue (((StringModel)model).getAsString ());
        return returns ? TemplateBooleanModel.TRUE : TemplateBooleanModel.FALSE;
    }
}
