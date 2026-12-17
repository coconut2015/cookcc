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
package org.yuanheng.cookcc.codegen;

import java.util.List;

import freemarker.template.SimpleScalar;
import freemarker.template.TemplateMethodModelEx;
import freemarker.template.TemplateModelException;
import freemarker.template.TemplateNumberModel;

/**
 * The FreeMarker method that a marker calls.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class MarkMethod implements TemplateMethodModelEx
{
    @Override
    public Object exec (List arguments) throws TemplateModelException
    {
        TemplateRecorder recorder = TemplateCoverage.s_recorder.get ();
        if (recorder != null && arguments.size () == 1
            && arguments.get (0) instanceof TemplateNumberModel)
        {
            recorder.hit (((TemplateNumberModel)arguments.get (0)).getAsNumber ().intValue ());
        }
        return new SimpleScalar ("");
    }
}
