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

import java.util.List;

import freemarker.ext.beans.StringModel;
import freemarker.template.TemplateMethodModelEx;
import freemarker.template.TemplateModel;
import freemarker.template.TemplateModelException;

/**
 * The method returned by <code>?actioncode</code>.  Calling it, with no
 * arguments, returns the split action code as a sequence of strings.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class ActionCodeBuilder implements TemplateMethodModelEx
{
    /** The action code to split. */
    private final StringModel m_str;

    ActionCodeBuilder (StringModel str)
    {
        super ();
        m_str = str;
    }

    @SuppressWarnings ("rawtypes")
    public TemplateModel exec (List args) throws TemplateModelException
    {
        return new StringArraySequence (ActionCodeBI.parseActionCode (m_str.getAsString ()));
    }
}
