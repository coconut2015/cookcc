/*
 * Copyright (c) 2027, Heng Yuan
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
package org.yuanheng.cookcc.input.ap;

import java.util.Collections;
import java.util.Set;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.util.ElementFilter;

/**
 * Prints the names of the parameter types in the class <code>Test</code>, one
 * per line, followed by a tab and the name that the compiler gives.
 *
 * @author  Heng Yuan
 */
public class TypeNamesProcessor extends AbstractProcessor
{
    @Override
    public Set<String> getSupportedAnnotationTypes ()
    {
        return Collections.singleton ("*");
    }

    @Override
    public SourceVersion getSupportedSourceVersion ()
    {
        return SourceVersion.latestSupported ();
    }

    @Override
    public boolean process (Set<? extends TypeElement> annotations, RoundEnvironment env)
    {
        for (Element type : env.getRootElements ())
        {
            if (!type.getSimpleName ().contentEquals ("Test"))
            {
                continue;
            }
            for (ExecutableElement method : ElementFilter.methodsIn (type.getEnclosedElements ()))
            {
                for (VariableElement parameter : method.getParameters ())
                {
                    System.out.println (TypeNames.get (parameter.asType ()) + "\t" + parameter.asType ());
                }
            }
        }
        return false;
    }
}
