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
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.util.Set;
import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.TypeElement;

/**
 * Generates one source file in the first round, so that javac runs a second
 * round of annotation processing, as it does when another processor generates
 * code.  In the second round, it appends a marker comment to Parser.java,
 * which CookCC generated in the first round.  If CookCC generates Parser.java
 * again in the second round, the marker is gone.
 *
 * @author  Heng Yuan
 */
@SupportedAnnotationTypes ("*")
public class ExtraRoundProcessor extends AbstractProcessor
{
    private int m_round;

    @Override
    public SourceVersion getSupportedSourceVersion ()
    {
        return SourceVersion.latestSupported ();
    }

    @Override
    public boolean process (Set<? extends TypeElement> annotations, RoundEnvironment roundEnv)
    {
        ++m_round;
        try
        {
            if (m_round == 1)
            {
                Writer writer = processingEnv.getFiler ().createSourceFile ("ExtraRound").openWriter ();
                try
                {
                    writer.write ("public class ExtraRound\n{\n}\n");
                }
                finally
                {
                    writer.close ();
                }
            }
            else if (m_round == 2)
            {
                Writer writer = new FileWriter ("Parser.java", true);
                try
                {
                    writer.write ("// second round\n");
                }
                finally
                {
                    writer.close ();
                }
            }
        }
        catch (IOException ex)
        {
            throw new RuntimeException (ex);
        }
        return false;
    }
}
