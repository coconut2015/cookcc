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
package org.yuanheng.cookcc;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.TreeMap;

/**
 * Reads the size of the methods from a class file.
 *
 * @author  Heng Yuan
 */
public class MethodSizes
{
    /**
     * @param   file
     *          a class file.
     * @return  the number of bytes of bytecode of each method.  Methods with the
     *          same name have the size of the largest one.
     */
    public static TreeMap<String, Integer> read (File file) throws IOException
    {
        DataInputStream input = new DataInputStream (new FileInputStream (file));
        try
        {
            return read (input);
        }
        finally
        {
            input.close ();
        }
    }

    private static TreeMap<String, Integer> read (DataInputStream input) throws IOException
    {
        input.readFully (new byte[8]);      // the magic number and the version
        String[] names = readConstants (input);
        input.readFully (new byte[6]);      // the flags, the class and its parent
        input.readFully (new byte[2 * input.readUnsignedShort ()]);
        TreeMap<String, Integer> sizes = new TreeMap<String, Integer> ();
        // the fields, then the methods
        for (int part = 0; part < 2; ++part)
        {
            int count = input.readUnsignedShort ();
            for (int i = 0; i < count; ++i)
            {
                input.readUnsignedShort ();
                String name = names[input.readUnsignedShort ()];
                input.readUnsignedShort ();
                int attributes = input.readUnsignedShort ();
                for (int j = 0; j < attributes; ++j)
                {
                    String attribute = names[input.readUnsignedShort ()];
                    byte[] data = new byte[input.readInt ()];
                    input.readFully (data);
                    if ("Code".equals (attribute))
                    {
                        // after the sizes of the stack and the local variables
                        int size = (data[4] & 0xff) << 24 | (data[5] & 0xff) << 16 | (data[6] & 0xff) << 8 | (data[7] & 0xff);
                        Integer other = sizes.get (name);
                        sizes.put (name, Integer.valueOf (other == null ? size : Math.max (size, other.intValue ())));
                    }
                }
            }
        }
        return sizes;
    }

    private static String[] readConstants (DataInputStream input) throws IOException
    {
        String[] names = new String[input.readUnsignedShort ()];
        for (int i = 1; i < names.length; ++i)
        {
            int tag = input.readUnsignedByte ();
            switch (tag)
            {
                case 1:                     // Utf8
                    names[i] = input.readUTF ();
                    break;
                case 5:                     // Long and Double use two entries
                case 6:
                    input.readFully (new byte[8]);
                    ++i;
                    break;
                case 7:                     // Class, String, MethodType, Module and Package
                case 8:
                case 16:
                case 19:
                case 20:
                    input.readFully (new byte[2]);
                    break;
                case 15:                    // MethodHandle
                    input.readFully (new byte[3]);
                    break;
                default:
                    input.readFully (new byte[4]);
                    break;
            }
        }
        return names;
    }
}
