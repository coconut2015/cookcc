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
package org.yuanheng.cookcc.doc;

import java.io.IOException;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Checks how {@link IgnoreDoc} reads its token lists.
 *
 * @author  Heng Yuan
 */
public class IgnoreDocTest
{
    @Test
    public void testLists () throws Exception
    {
        IgnoreDoc ignoreDoc = new IgnoreDoc ();
        ignoreDoc.setList ("SPACE '\\n' COMMENT");
        ignoreDoc.setCapture ("'\\n'");
        Assertions.assertArrayEquals (new String[]{ "'\\n'", "COMMENT", "SPACE" }, ignoreDoc.getList ());
        Assertions.assertArrayEquals (new String[]{ "'\\n'" }, ignoreDoc.getCapture ());
    }

    /**
     * An error in a list is reported.
     */
    @Test
    public void testBadLists ()
    {
        IgnoreDoc ignoreDoc = new IgnoreDoc ();
        IOException ex = Assertions.assertThrows (IOException.class, () -> ignoreDoc.setList ("SPACE #"));
        Assertions.assertEquals ("Invalid character: #", ex.getMessage ());
        ex = Assertions.assertThrows (IOException.class, () -> ignoreDoc.setCapture ("SPACE #"));
        Assertions.assertEquals ("Invalid character: #", ex.getMessage ());
    }

    /**
     * The ignore list cannot be empty, but the capture list can.
     */
    @Test
    public void testEmptyLists () throws Exception
    {
        IgnoreDoc ignoreDoc = new IgnoreDoc ();
        for (String empty : new String[]{ null, " ", "," })
        {
            RuntimeException ex = Assertions.assertThrows (RuntimeException.class, () -> ignoreDoc.setList (empty));
            Assertions.assertEquals ("Ignore list cannot be empty.", ex.getMessage ());
            ignoreDoc.setCapture (empty);
            Assertions.assertNull (ignoreDoc.getCapture ());
        }
    }

    /**
     * Each list can be set only once.
     */
    @Test
    public void testRepeatedLists () throws Exception
    {
        IgnoreDoc ignoreDoc = new IgnoreDoc ();
        ignoreDoc.setList ("A B");
        ignoreDoc.setCapture ("A");
        RuntimeException ex = Assertions.assertThrows (RuntimeException.class, () -> ignoreDoc.setList ("C"));
        Assertions.assertEquals ("Multiple ignore lists.", ex.getMessage ());
        ex = Assertions.assertThrows (RuntimeException.class, () -> ignoreDoc.setCapture ("B"));
        Assertions.assertEquals ("Multiple capture lists.", ex.getMessage ());
        Assertions.assertArrayEquals (new String[]{ "A", "B" }, ignoreDoc.getList ());
        Assertions.assertArrayEquals (new String[]{ "A" }, ignoreDoc.getCapture ());
    }
}
