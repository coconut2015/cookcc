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
package org.yuanheng.cookcc.codegen.java;

import java.util.Properties;

import org.yuanheng.cookcc.codegen.TemplatedCodeGen;

import freemarker.template.Template;

/**
 * The template of {@link JavaCodeGen} and its defaults, which are loaded when they are first used.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class JavaResources
{
    final static Properties defaults = new Properties ();
    static Template template;

    static
    {
        try
        {
            defaults.load (JavaResources.class.getResourceAsStream (JavaCodeGen.DEFAULTS_URI));
            template = TemplatedCodeGen.getTemplate (JavaCodeGen.TEMPLATE_URI);
        }
        catch (Exception ex)
        {
            ex.printStackTrace ();
        }
    }
}
