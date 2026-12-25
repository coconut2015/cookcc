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

import java.io.File;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/**
 * Checks the poms that cookcc and cookcc-rt are published with.  They are not
 * the poms of the build, so nothing else notices when they are wrong.
 *
 * @author  Heng Yuan
 */
public class ReleasePomTest
{
    private static Element read (String name) throws Exception
    {
        // the tests run in the directory of the module
        File file = new File ("..", name);
        return DocumentBuilderFactory.newInstance ().newDocumentBuilder ().parse (file).getDocumentElement ();
    }

    private static String child (Element root, String name)
    {
        for (Node node = root.getFirstChild (); node != null; node = node.getNextSibling ())
        {
            if (name.equals (node.getNodeName ()))
            {
                return node.getTextContent ().trim ();
            }
        }
        return null;
    }

    private static void check (String name, String artifactId) throws Exception
    {
        Element build = read ("pom.xml");
        Element pom = read (name);
        Assertions.assertEquals (child (build, "groupId"), child (pom, "groupId"), name);
        Assertions.assertEquals (artifactId, child (pom, "artifactId"), name);
        Assertions.assertEquals (child (build, "version"), child (pom, "version"), name);
        // the parent and the other modules are not published, so a pom that needs them cannot be used
        Assertions.assertNull (child (pom, "parent"), name);
        Assertions.assertNull (child (pom, "dependencies"), name);
        // Maven Central requires these
        for (String required : new String[]{ "name", "description", "url", "licenses", "developers", "scm" })
        {
            String value = child (pom, required);
            Assertions.assertTrue (value != null && !value.isEmpty (), name + ": " + required);
        }
    }

    @Test
    public void testCookCC () throws Exception
    {
        check ("cookcc.pom", "cookcc");
    }

    @Test
    public void testRuntime () throws Exception
    {
        check ("cookcc-rt.pom", "cookcc-rt");
    }
}
