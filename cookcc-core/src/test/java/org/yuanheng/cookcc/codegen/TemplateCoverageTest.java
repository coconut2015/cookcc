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

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import freemarker.template.Configuration;
import freemarker.template.Template;

/**
 * Tests the template markers used to measure template coverage.
 *
 * @author  Heng Yuan
 */
public class TemplateCoverageTest
{
    private final static String TEMPLATE =
        "<#macro item x>[${x}]</#macro>\n" +
        "<#-- a comment\n" +
        "<#if never>\n" +
        "-->\n" +
        "class A\n" +
        "{\n" +
        "<#if flag>\n" +
        "\tint a;<#if flag> // inline</#if>\n" +
        "<#else>\n" +
        "\tint b;\n" +
        "</#if>\n" +
        "<#list items as i>\n" +
        "\t<#if i == \"y\">\n" +
        "\tint <@item x=i/>;\n" +
        "\t</#if>\n" +
        "</#list>\n" +
        "}\n";

    @TempDir
    File m_tempDir;

    @Test
    public void testAddMarkers ()
    {
        TemplateCoverage.MarkedSource marked = TemplateCoverage.addMarkers (TEMPLATE);
        // start, macro line, if, the </#if> that ends line 8, else, /if, list,
        // nested if, nested /if, /list; not the commented-out <#if never>
        Assertions.assertEquals ("[0, 1, 7, 8, 9, 11, 12, 13, 15, 16]",
            Arrays.toString (marked.getMarkers ()));
        Assertions.assertTrue (marked.getSource ().startsWith ("<#assign __ccm = __ccMark(0)>"));
        Assertions.assertTrue (marked.getSource ().contains ("<#if flag><#assign __ccm = __ccMark(7)>\n"));
        Assertions.assertEquals (TEMPLATE.split ("\n").length, marked.getSource ().split ("\n").length);
    }

    private static String process (String source, Map<String, Object> model, boolean markers) throws Exception
    {
        Configuration cfg = new Configuration ();
        if (markers)
        {
            cfg.setSharedVariable (TemplateCoverage.MARK_FUNCTION, TemplateCoverage.getMarkFunction ());
        }
        Template template = new Template ("test.ftl", new StringReader (source), cfg);
        StringWriter sw = new StringWriter ();
        TemplateCoverage.process (template, model, sw);
        return sw.toString ();
    }

    private static Map<String, Object> getModel (boolean flag)
    {
        Map<String, Object> model = new HashMap<String, Object> ();
        model.put ("flag", Boolean.valueOf (flag));
        model.put ("never", Boolean.FALSE);
        model.put ("items", Arrays.asList ("x", "y"));
        return model;
    }

    @Test
    public void testSameOutput () throws Exception
    {
        String marked = TemplateCoverage.readMarked ("test.ftl", new StringReader (TEMPLATE));
        String oldDir = System.getProperty (TemplateCoverage.PROP_DIRECTORY);
        System.setProperty (TemplateCoverage.PROP_DIRECTORY, m_tempDir.getPath ());
        try
        {
            for (boolean flag : new boolean[]{ true, false })
            {
                StringWriter sw = new StringWriter ();
                Template plain = new Template ("test.ftl", new StringReader (TEMPLATE), new Configuration ());
                plain.process (getModel (flag), sw);
                String expected = sw.toString ();
                Assertions.assertEquals (expected, process (marked, getModel (flag), true));
            }
        }
        finally
        {
            if (oldDir == null)
            {
                System.clearProperty (TemplateCoverage.PROP_DIRECTORY);
            }
            else
            {
                System.setProperty (TemplateCoverage.PROP_DIRECTORY, oldDir);
            }
        }

        File[] files = m_tempDir.listFiles ();
        Assertions.assertNotNull (files);
        Assertions.assertEquals (2, files.length);
        Arrays.sort (files);
        boolean sawFlag = false;
        boolean sawNoFlag = false;
        for (File file : files)
        {
            List<String> lines = Files.readAllLines (file.toPath ());
            Assertions.assertEquals ("template test.ftl", lines.get (0));
            Assertions.assertTrue (lines.get (1).startsWith ("hash "));
            Assertions.assertEquals ("markers 0 1 7 8 9 11 12 13 15 16", lines.get (2));
            List<String> hits = new ArrayList<String> (lines.subList (3, lines.size ()));
            if (hits.contains ("hit 7 3"))
            {
                // flag: "class A", "{", then line 3 is "int a;"; the nested <#if>
                // only runs for "y", which is output line 4
                sawFlag = true;
                Assertions.assertEquals (Arrays.asList ("hit 0 1", "hit 1 1", "hit 7 3", "hit 8 3",
                    "hit 11 4", "hit 12 4",
                    "hit 15 4", "hit 12 4", "hit 13 4", "hit 15 5", "hit 16 5"), hits);
            }
            else
            {
                sawNoFlag = true;
                Assertions.assertTrue (hits.contains ("hit 9 3"));
            }
        }
        Assertions.assertTrue (sawFlag && sawNoFlag);
    }

    @Test
    public void testCookCCTemplatesParse () throws Exception
    {
        // registers CookCC's own built-ins that the templates use
        Class.forName (TemplatedCodeGen.class.getName (), true, TemplatedCodeGen.class.getClassLoader ());
        Configuration cfg = new Configuration ();
        cfg.setSharedVariable (TemplateCoverage.MARK_FUNCTION, TemplateCoverage.getMarkFunction ());
        String[] names = { "templates/java/class.ftl", "templates/plain/plain.ftl", "templates/yacc/yacc.ftl" };
        for (String name : names)
        {
            InputStream is = TemplateCoverageTest.class.getClassLoader ().getResourceAsStream (name);
            Assertions.assertNotNull (is, name);
            String marked = TemplateCoverage.readMarked (name, new InputStreamReader (is, "UTF-8"));
            Assertions.assertNotNull (new Template (name, new StringReader (marked), cfg), name);
        }
    }

    @Test
    public void testHash () throws Exception
    {
        Assertions.assertEquals (TemplateCoverage.hash ("a\nb\n"), TemplateCoverage.hash ("a\r\nb\r\n"));
        Assertions.assertEquals ("da39a3ee5e6b4b0d3255bfef95601890afd80709", TemplateCoverage.hash (""));
    }
}
