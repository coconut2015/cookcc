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

import static freemarker.core.TemplateTestHelper.*;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests the built-in.  ActionCodeBITest tests which actions return a value.
 *
 * @author  Heng Yuan
 */
public class ReturnsValueBITest
{
    private final static String TEMPLATE = "<#if a?returnsvalue>yes<#else>no</#if>";

    @Test
    public void testAction () throws Exception
    {
        Assertions.assertEquals ("yes", render (TEMPLATE, model ("a", "return 0;")));
        Assertions.assertEquals ("no", render (TEMPLATE, model ("a", "return;")));
        Assertions.assertEquals ("no", render (TEMPLATE, model ("a", "")));
    }

    @Test
    public void testNotAnAction () throws Exception
    {
        assertContains ("Expected a string", renderError (TEMPLATE, model ("a", Integer.valueOf (1))));
        renderError (TEMPLATE, model ());
    }
}
