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
import java.io.IOException;
import java.io.Writer;
import java.util.Set;

import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.TypeElement;

/**
 * Writes the classes later.First, later.Second and Same in the first round.
 *
 * @author  Heng Yuan
 */
@SupportedAnnotationTypes ("*")
public class LaterTypesProcessor extends AbstractProcessor
{
    private boolean m_done;

    @Override
    public SourceVersion getSupportedSourceVersion ()
    {
        return SourceVersion.latestSupported ();
    }

    @Override
    public boolean process (Set<? extends TypeElement> annotations, RoundEnvironment roundEnv)
    {
        if (!m_done)
        {
            m_done = true;
            write ("later", "First");
            write ("later", "Second");
            write ("", "Same");
            write ("pkg", "Stack");
            write ("pkg", "Collection");
        }
        return false;
    }

    private void write (String pkg, String name)
    {
        try
        {
            Writer writer = processingEnv.getFiler ().createSourceFile (pkg.isEmpty () ? name : pkg + "." + name).openWriter ();
            try
            {
                writer.write ((pkg.isEmpty () ? "" : "package " + pkg + ";\n\n") + "public class " + name + "<T>\n{\n    public static class Nested<U>\n    {\n    }\n\n    public static int java;\n\n    public static int Stack;\n\n    public final T value;\n\n");
                writer.write ("    public " + name + " (T v)\n    {\n        value = v;\n    }\n}\n");
            }
            finally
            {
                writer.close ();
            }
        }
        catch (IOException ex)
        {
            throw new RuntimeException (ex);
        }
    }
}
