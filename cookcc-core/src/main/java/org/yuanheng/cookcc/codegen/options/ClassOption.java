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
package org.yuanheng.cookcc.codegen.options;

import javax.lang.model.SourceVersion;

import org.yuanheng.cookcc.interfaces.OptionHandler;

/**
 * @author  Heng Yuan
 */
public class ClassOption implements OptionHandler
{
    public static String OPTION_CLASS = "-class";

    private String m_class;

    public String getOption ()
    {
        return OPTION_CLASS;
    }

    public boolean requireArguments ()
    {
        return true;
    }

    public void handleOption (String className) throws Exception
    {
        if (className == null || !SourceVersion.isName (className))
        {
            throw new IllegalArgumentException ("invalid class name: " + className + ".  It must be a Java class name, such as Calc or org.example.Calc.");
        }
        m_class = className;
    }

    public String toString ()
    {
        return OPTION_CLASS + "\t\t\t\tSet class name.";
    }

    public String getClassName ()
    {
        return m_class;
    }

    public void setClassName (String className)
    {
        m_class = className;
    }
}
