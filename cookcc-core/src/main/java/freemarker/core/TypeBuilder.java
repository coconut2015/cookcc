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
import java.util.List;
import java.util.Map;

import org.yuanheng.cookcc.doc.RhsDoc;
import org.yuanheng.cookcc.parser.Production;

import freemarker.ext.beans.BeanModel;
import freemarker.ext.beans.MapModel;
import freemarker.template.*;

/**
 * The method returned by <code>?type</code>.  See the class description
 * for its arguments.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
@SuppressWarnings ("rawtypes")
class TypeBuilder implements TemplateMethodModelEx
{
    /** The production of the rule whose action is being generated. */
    private final Production m_production;

    TypeBuilder (BeanModel str)
    {
        super ();
        m_production = (Production)((RhsDoc)str.getWrappedObject ()).getProperty ("Production");
    }

    @Override
    @SuppressWarnings ("unchecked")
    public TemplateModel exec (List args) throws TemplateModelException
    {
        String t = ((SimpleScalar)args.get (0)).getAsString ();
        int sym;
        if ("$".equals (t))
            sym = m_production.getSymbol ();
        else
            sym = m_production.getProduction ()[Integer.parseInt (t) - 1];

        MessageFormat format = ((Map<Integer, MessageFormat>)((MapModel)args.get (1)).getWrappedObject ()).get (sym);

        if (format == null)
            return (SimpleScalar)args.get (2);

        String text = ((SimpleScalar)args.get (2)).getAsString ();
        return new SimpleScalar (format.format (new Object[]{text}));
    }
}
