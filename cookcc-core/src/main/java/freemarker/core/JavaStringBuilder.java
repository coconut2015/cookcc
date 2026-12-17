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
 * The method returned by <code>?javastring</code>.  Calling it, with no
 * arguments, returns the Java expression for the array.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class JavaStringBuilder implements TemplateMethodModelEx
{
    /** The maximum UTF-8 length, in bytes, of each string literal generated. */
    private final static int MAX_ARRAY_LEN = 16383;
    /**
     * Follows each piece of a split string, so that javac does not fold the
     * pieces back into one constant that is too long.
     */
    private final static String PIECE_END = ".toString ()";

    /** The array of numbers to convert. */
    private final ArrayModel m_seq;

    JavaStringBuilder (ArrayModel seq)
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
        String combinedString = JavaStringResourceBI.getStringResource (m_seq.getWrappedObject ());
        if (combinedString != null)
        {
            return new SimpleScalar ("(" + combinedString + ").toCharArray ()");
        }
        StringBuffer buffer = new StringBuffer ();
        buffer.append ("(\"");
        boolean split = false;
        int size = m_seq.size ();
        int utf8Size = 0;
        for (int i = 0; i < size; ++i)
        {
            TemplateNumberModel model = (TemplateNumberModel)m_seq.get (i);
            int value = model.getAsNumber ().shortValue () & 0xffff;
            utf8Size += getUTF8Length(value);
            if (utf8Size > MAX_ARRAY_LEN)
            {
                buffer.append ("\"" + PIECE_END + " + \"");
                utf8Size = getUTF8Length(value);
                split = true;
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

        buffer.append ('\"');
        if (split)
        {
            buffer.append (PIECE_END);
        }
        buffer.append (").toCharArray ()");

        return new SimpleScalar (buffer.toString ());
    }
}
