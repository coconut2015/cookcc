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
package freemarker.core;

import java.util.List;

import freemarker.ext.beans.ArrayModel;
import freemarker.template.*;

/**
 * The method returned by <code>?stringresource</code>.  Calling it, with no
 * arguments, returns the field declarations, or an empty string if none
 * are needed.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class JavaStringResourceBuilder implements TemplateMethodModelEx
{
    /** The start of each field declaration; the field number follows. */
    private final static String s_header = "\t\tprivate final static String s_s";
    /** The maximum UTF-8 length, in bytes, of each string field. */
    private final static int MAX_ARRAY_LEN = 16383;

    /** The array of numbers to convert. */
    private final ArrayModel m_seq;

    JavaStringResourceBuilder (ArrayModel seq)
    {
        super ();
        m_seq = seq;
    }

    private static int getUTF8Length (int value)
    {
        if (value < 0x80)
        {
            return 1;
        }
        if (value < 0x800)
        {
            return 2;
        }
        return 3;
    }

    @SuppressWarnings ("rawtypes")
    public TemplateModel exec (List args) throws TemplateModelException
    {
        JavaStringResourceState state = JavaStringResourceBI.getState ();
        StringBuffer buffer = new StringBuffer ();
        String combinedString = null;
        int counter = state.stringCounter;
        buffer.append (s_header + (++counter) + " = \"");
        int size = m_seq.size ();
        int utf8Size = 0;
        for (int i = 0; i < size; ++i)
        {
            TemplateNumberModel model = (TemplateNumberModel)m_seq.get (i);
            int value = model.getAsNumber ().shortValue () & 0xffff;
            utf8Size += getUTF8Length(value);
            if (utf8Size > MAX_ARRAY_LEN)
            {
                if (combinedString == null)
                    combinedString = "s_s" + counter + ".toString ()";
                buffer.append ("\";\n");
                buffer.append (s_header + (++counter) + " = \"");
                combinedString += " + s_s" + counter + ".toString ()";
                utf8Size = getUTF8Length(value);
            }
            if (value < 128)
            {
                buffer.append ('\\');
                String oct = Integer.toOctalString (value);
                if (oct.length () < 3)
                    buffer.append ("000".substring (oct.length ()));
                buffer.append (oct);
            }
            else
            {
                buffer.append ("\\u");
                String hex = Integer.toHexString (value);
                if (hex.length () < 4)
                    buffer.append ("0000".substring (hex.length ()));
                buffer.append (hex);
            }
        }

        if ((counter - state.stringCounter) == 1)
        {
            // no need to generate the string resource;
            return new SimpleScalar ("");
        }
        else
        {
            state.stringCounter = counter;
        }

        buffer.append ("\";\n");

        // we put the "s_s1 + s_s2" as the key
        state.stringResources.put (m_seq.getWrappedObject (), combinedString);

        return new SimpleScalar (buffer.toString ());
    }
}
