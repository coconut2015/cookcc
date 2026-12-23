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
package org.yuanheng.cookcc.input.xml;

import java.io.File;
import java.util.*;

import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.yuanheng.cookcc.exception.FatalErrorException;

/**
 * Checks that each tag of an .xcc file is inside a tag that it belongs to.
 * The order of the tags, and the text between them, are not checked.
 *
 * @author  Heng Yuan
 */
class TagChecker
{
    private final static String ROOT = "cookcc";

    // the tags that each tag can be in
    private final static Map<String, List<String>> s_parents = new HashMap<String, List<String>> ();

    static
    {
        for (String tag : new String[]{ "code", "tokens", "lexer", "parser" })
        {
            s_parents.put (tag, Arrays.asList (ROOT));
        }
        for (String tag : new String[]{ "shortcut", "state" })
        {
            s_parents.put (tag, Arrays.asList ("lexer"));
        }
        s_parents.put ("rule", Arrays.asList ("lexer", "state"));
        s_parents.put ("pattern", Arrays.asList ("rule"));
        s_parents.put ("action", Arrays.asList ("rule", "grammar"));
        for (String tag : new String[]{ "grammar", "ignore", "treerule", "type" })
        {
            s_parents.put (tag, Arrays.asList ("parser"));
        }
        s_parents.put ("rhs", Arrays.asList ("grammar"));
        s_parents.put (ROOT, Collections.<String>emptyList ());
    }

    private TagChecker ()
    {
    }

    /**
     * Checks the tags of a file, up to the first tag that is not known.  The
     * decoder reports that one.
     *
     * @param   file
     *          the file, for the error message.
     * @param   root
     *          the outermost tag.
     * @throws  FatalErrorException
     *          if a tag is in the wrong place.
     */
    static void check (File file, Element root)
    {
        String tag = root.getNodeName ();
        if (!s_parents.containsKey (tag))
        {
            return;
        }
        if (!ROOT.equals (tag))
        {
            error (file, root, "the outermost tag must be <" + ROOT + ">, not <" + tag + ">");
        }
        checkChildren (file, root);
    }

    // Returns false at a tag that is not known.  The recursion is not deep,
    // since no tag can be inside itself.
    private static boolean checkChildren (File file, Element parent)
    {
        for (Node node = parent.getFirstChild (); node != null; node = node.getNextSibling ())
        {
            if (!(node instanceof Element))
            {
                continue;
            }
            List<String> parents = s_parents.get (node.getNodeName ());
            if (parents == null)
            {
                return false;
            }
            if (!parents.contains (parent.getNodeName ()))
            {
                error (file, (Element)node, "<" + node.getNodeName () + "> cannot be in <" + parent.getNodeName () + ">");
            }
            if (!checkChildren (file, (Element)node))
            {
                return false;
            }
        }
        return true;
    }

    private static void error (File file, Element element, String message)
    {
        Object line = element.getUserData ("line");
        throw new FatalErrorException (file.getPath () + (line == null ? "" : ":" + line) + ": " + message);
    }
}
