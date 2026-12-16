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
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Writes the template coverage report of "make.sh test --coverage".
 * <p>
 * CookCC writes a .tcov file for every template run when the
 * cookcc.templatecoverage system property is set (see
 * org.yuanheng.cookcc.codegen.TemplateCoverage).  A template is split into
 * regions at its markers: a region is the template text after a control
 * directive such as &lt;#if&gt;, &lt;#else&gt; or &lt;/#list&gt;, up to the
 * next one.  This tool reports, for each template:
 * <ul>
 * <li>which regions some test run generated output from, and</li>
 * <li>for the Java template, which regions produced executable code, and
 * whether a test executed that code (from the per-test JaCoCo reports of the
 * generated code).</li>
 * </ul>
 * <p>
 * Usage: TemplateCoverageJaCoCoReport tcovDir generatedDir siteDir textOut
 * markdownOut lcovOut templateRoot...
 *
 * @author  Heng Yuan
 */
public class TemplateCoverageJaCoCoReport
{
    /** one marker hit: the marker's template line and the output line */
    private static class Hit
    {
        final int templateLine;
        final int outputLine;

        Hit (int templateLine, int outputLine)
        {
            this.templateLine = templateLine;
            this.outputLine = outputLine;
        }
    }

    /** one template run */
    private static class Run
    {
        String template;
        String hash;
        final List<Hit> hits = new ArrayList<Hit> ();
    }

    /** the coverage of one template */
    private static class TemplateInfo
    {
        final String name;
        int[] markers = new int[0];
        final TreeSet<Integer> generated = new TreeSet<Integer> ();
        final TreeSet<Integer> withCode = new TreeSet<Integer> ();
        final TreeSet<Integer> executed = new TreeSet<Integer> ();
        int runs;
        int mappedFiles;
        List<String> source;
        String path;

        TemplateInfo (String name)
        {
            this.name = name;
        }
    }

    private final Map<String, TemplateInfo> m_templates = new TreeMap<String, TemplateInfo> ();
    private final Map<String, Run> m_runsByHash = new HashMap<String, Run> ();

    public static void main (String[] args) throws Exception
    {
        if (args.length < 6)
        {
            System.err.println ("usage: TemplateCoverageJaCoCoReport tcovDir generatedDir siteDir textOut markdownOut"
                + " lcovOut templateRoot...");
            System.exit (1);
        }
        TemplateCoverageJaCoCoReport report = new TemplateCoverageJaCoCoReport ();
        report.readRuns (new File (args[0]));
        report.readJaCoCo (new File (args[1]), new File (args[2]));
        List<File> roots = new ArrayList<File> ();
        for (int i = 6; i < args.length; ++i)
        {
            roots.add (new File (args[i]));
        }
        report.readSources (roots);
        report.writeText (new File (args[3]));
        report.writeMarkdown (new File (args[4]));
        report.writeLcov (new File (args[5]), roots);
    }

    private static List<String> readLines (File file) throws IOException
    {
        List<String> lines = new ArrayList<String> ();
        BufferedReader reader = new BufferedReader (
            new InputStreamReader (new FileInputStream (file), "UTF-8"));
        try
        {
            String line;
            while ((line = reader.readLine ()) != null)
            {
                lines.add (line);
            }
        }
        finally
        {
            reader.close ();
        }
        return lines;
    }

    private static String readText (File file) throws IOException
    {
        StringBuilder builder = new StringBuilder ();
        InputStreamReader reader = new InputStreamReader (new FileInputStream (file), "UTF-8");
        try
        {
            char[] buffer = new char[8192];
            int length;
            while ((length = reader.read (buffer)) > 0)
            {
                builder.append (buffer, 0, length);
            }
        }
        finally
        {
            reader.close ();
        }
        return builder.toString ();
    }

    /** the same hash as TemplateCoverage.hash in cookcc-core */
    private static String hash (String text) throws Exception
    {
        MessageDigest digest = MessageDigest.getInstance ("SHA-1");
        byte[] bytes = digest.digest (text.replace ("\r\n", "\n").getBytes ("UTF-8"));
        StringBuilder builder = new StringBuilder ();
        for (byte b : bytes)
        {
            builder.append (String.format ("%02x", b & 0xff));
        }
        return builder.toString ();
    }

    private TemplateInfo getTemplate (String name)
    {
        TemplateInfo info = m_templates.get (name);
        if (info == null)
        {
            info = new TemplateInfo (name);
            m_templates.put (name, info);
        }
        return info;
    }

    private void readRuns (File dir) throws Exception
    {
        File[] files = dir.listFiles ();
        if (files == null)
        {
            return;
        }
        Arrays.sort (files);
        for (File file : files)
        {
            if (!file.getName ().endsWith (".tcov"))
            {
                continue;
            }
            Run run = new Run ();
            int[] markers = null;
            for (String line : readLines (file))
            {
                if (line.startsWith ("template "))
                {
                    run.template = line.substring (9);
                }
                else if (line.startsWith ("hash "))
                {
                    run.hash = line.substring (5);
                }
                else if (line.startsWith ("markers"))
                {
                    String[] parts = line.trim ().split (" ");
                    markers = new int[parts.length - 1];
                    for (int i = 1; i < parts.length; ++i)
                    {
                        markers[i - 1] = Integer.parseInt (parts[i]);
                    }
                }
                else if (line.startsWith ("hit "))
                {
                    String[] parts = line.split (" ");
                    run.hits.add (new Hit (Integer.parseInt (parts[1]), Integer.parseInt (parts[2])));
                }
            }
            if (run.template == null)
            {
                continue;
            }
            TemplateInfo info = getTemplate (run.template);
            ++info.runs;
            if (markers != null && markers.length > info.markers.length)
            {
                info.markers = markers;
            }
            for (Hit hit : run.hits)
            {
                info.generated.add (hit.templateLine);
            }
            if (run.hash != null)
            {
                m_runsByHash.put (run.hash, run);
            }
        }
    }

    private static List<File> findReports (File dir, List<File> list)
    {
        File[] files = dir.listFiles ();
        if (files == null)
        {
            return list;
        }
        Arrays.sort (files);
        for (File file : files)
        {
            if (file.isDirectory ())
            {
                findReports (file, list);
            }
            else if (file.getName ().equals ("jacoco.xml"))
            {
                list.add (file);
            }
        }
        return list;
    }

    /**
     * Maps the line coverage of each test's generated code back to the
     * template regions that produced it.
     */
    private void readJaCoCo (File generatedDir, File siteDir) throws Exception
    {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance ();
        factory.setValidating (false);
        factory.setFeature ("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        DocumentBuilder builder = factory.newDocumentBuilder ();

        String rootPath = siteDir.getCanonicalPath ();
        for (File xml : findReports (siteDir, new ArrayList<File> ()))
        {
            String dirPath = xml.getParentFile ().getCanonicalPath ();
            if (dirPath.length () <= rootPath.length ())
            {
                continue;
            }
            String id = dirPath.substring (rootPath.length () + 1);
            File srcDir = new File (new File (generatedDir, id), "src");

            Document doc = builder.parse (xml);
            NodeList packages = doc.getElementsByTagName ("package");
            for (int p = 0; p < packages.getLength (); ++p)
            {
                Element pkg = (Element)packages.item (p);
                String pkgName = pkg.getAttribute ("name");
                NodeList sources = pkg.getElementsByTagName ("sourcefile");
                for (int s = 0; s < sources.getLength (); ++s)
                {
                    Element source = (Element)sources.item (s);
                    File file = new File (new File (srcDir, pkgName), source.getAttribute ("name"));
                    if (!file.isFile ())
                    {
                        continue;
                    }
                    Run run = m_runsByHash.get (hash (readText (file)));
                    if (run == null)
                    {
                        continue;
                    }
                    TemplateInfo info = getTemplate (run.template);
                    ++info.mappedFiles;
                    NodeList lines = source.getElementsByTagName ("line");
                    for (int l = 0; l < lines.getLength (); ++l)
                    {
                        Element line = (Element)lines.item (l);
                        int nr = Integer.parseInt (line.getAttribute ("nr"));
                        int mi = Integer.parseInt (line.getAttribute ("mi"));
                        int ci = Integer.parseInt (line.getAttribute ("ci"));
                        int region = findRegion (run, nr);
                        if (region < 0 || mi + ci == 0)
                        {
                            continue;
                        }
                        info.withCode.add (region);
                        if (ci > 0)
                        {
                            info.executed.add (region);
                        }
                    }
                }
            }
        }
    }

    /**
     * Finds the marker that ran last before an output line: the region
     * that produced the line.
     */
    private static int findRegion (Run run, int outputLine)
    {
        int region = -1;
        for (Hit hit : run.hits)
        {
            if (hit.outputLine < 0)
            {
                continue;
            }
            if (hit.outputLine > outputLine)
            {
                break;
            }
            region = hit.templateLine;
        }
        return region;
    }

    private void readSources (List<File> roots) throws IOException
    {
        for (TemplateInfo info : m_templates.values ())
        {
            for (File root : roots)
            {
                File file = new File (root, info.name);
                if (file.isFile ())
                {
                    info.source = readLines (file);
                    info.path = toPath (root, info.name);
                    break;
                }
            }
        }
    }

    private static String toPath (File root, String name)
    {
        String path = new File (root, name).getPath ().replace ('\\', '/');
        while (path.startsWith ("./"))
        {
            path = path.substring (2);
        }
        return path;
    }

    private static void findTemplates ( File                        root,
                                        File                        dir,
                                        String                      prefix,
                                        Map<String, TemplateInfo>   byPath) throws IOException
    {
        File[] files = dir.listFiles ();
        if (files == null)
        {
            return;
        }
        Arrays.sort (files);
        for (File file : files)
        {
            String name = prefix + "/" + file.getName ();
            if (file.isDirectory ())
            {
                findTemplates (root, file, name, byPath);
            }
            else if (file.getName ().endsWith (".ftl"))
            {
                String path = toPath (root, name);
                if (!byPath.containsKey (path))
                {
                    TemplateInfo info = new TemplateInfo (name);
                    info.path = path;
                    info.source = readLines (file);
                    byPath.put (path, info);
                }
            }
        }
    }

    /** the first template line of a region */
    private static int regionStart (int marker)
    {
        return marker == 0 ? 1 : marker + 1;
    }

    /** the last template line of a region */
    private static int regionEnd (TemplateInfo info, int index)
    {
        if (index + 1 < info.markers.length)
        {
            return info.markers[index + 1];
        }
        return info.source == null ? regionStart (info.markers[index]) : info.source.size ();
    }

    private static String directive (TemplateInfo info, int marker)
    {
        if (marker == 0)
        {
            return "(start of template)";
        }
        if (info.source == null || marker > info.source.size ())
        {
            return "";
        }
        String text = info.source.get (marker - 1).trim ();
        if (text.length () > 90)
        {
            text = text.substring (0, 87) + "...";
        }
        return text;
    }

    /**
     * Lists the template line ranges of the regions that a check selects,
     * merging adjacent regions.
     */
    private static List<String> ranges (TemplateInfo info, boolean executable)
    {
        List<String> list = new ArrayList<String> ();
        int i = 0;
        while (i < info.markers.length)
        {
            if (!selected (info, info.markers[i], executable))
            {
                ++i;
                continue;
            }
            int first = i;
            while (i + 1 < info.markers.length && selected (info, info.markers[i + 1], executable))
            {
                ++i;
            }
            int start = regionStart (info.markers[first]);
            int end = regionEnd (info, i);
            String lines = start == end ? ("line " + start) : ("lines " + start + "-" + end);
            list.add (lines + "  after  " + directive (info, info.markers[first]));
            ++i;
        }
        return list;
    }

    private static boolean selected (TemplateInfo info, int marker, boolean executable)
    {
        if (executable)
        {
            return info.withCode.contains (marker) && !info.executed.contains (marker);
        }
        return !info.generated.contains (marker);
    }

    private static String percent (int part, int total)
    {
        if (total == 0)
        {
            return "n/a";
        }
        return String.format ("%.1f%%", 100.0 * part / total);
    }

    private static PrintWriter open (File file) throws IOException
    {
        File parent = file.getParentFile ();
        if (parent != null)
        {
            parent.mkdirs ();
        }
        return new PrintWriter (new OutputStreamWriter (new FileOutputStream (file), "UTF-8"));
    }

    private void writeText (File file) throws IOException
    {
        PrintWriter out = open (file);
        try
        {
            out.println ("Template coverage of the CookCC integration tests");
            out.println ();
            out.println ("A region is the template text after a control directive (<#if>, <#else>,");
            out.println ("</#list>, ...) up to the next one.  \"Generated\" means some test generated");
            out.println ("output from the region.  For the Java template, \"executed\" counts the regions");
            out.println ("that produced executable code, and whether a test ran that code.");
            out.println ();
            for (TemplateInfo info : m_templates.values ())
            {
                int total = info.markers.length;
                out.println (info.name + "  (" + info.runs + " runs)");
                out.println ("  regions generated: " + info.generated.size () + "/" + total + " ("
                    + percent (info.generated.size (), total) + ")");
                if (info.mappedFiles > 0)
                {
                    out.println ("  regions with code executed: " + info.executed.size () + "/"
                        + info.withCode.size () + " (" + percent (info.executed.size (), info.withCode.size ())
                        + ", from " + info.mappedFiles + " test runs of generated code)");
                }
                out.println ();
                List<String> notGenerated = ranges (info, false);
                if (!notGenerated.isEmpty ())
                {
                    out.println ("  Never generated:");
                    for (String range : notGenerated)
                    {
                        out.println ("    " + range);
                    }
                    out.println ();
                }
                List<String> notExecuted = ranges (info, true);
                if (!notExecuted.isEmpty ())
                {
                    out.println ("  Generated but never executed:");
                    for (String range : notExecuted)
                    {
                        out.println ("    " + range);
                    }
                    out.println ();
                }
            }
        }
        finally
        {
            out.close ();
        }
    }

    private void writeMarkdown (File file) throws IOException
    {
        PrintWriter out = open (file);
        try
        {
            out.println ("## Template coverage");
            out.println ();
            out.println ("A region is the template text after a control directive (`<#if>`, `<#else>`, "
                + "`</#list>`, ...) up to the next one. *Generated*: some test generated output from it. "
                + "*Executed*: of the regions "
                + "that produced executable Java code, the ones whose code a test ran.");
            out.println ();
            out.println ("| Template | Runs | Regions generated | Regions with code executed |");
            out.println ("|---|---:|---:|---:|");
            for (TemplateInfo info : m_templates.values ())
            {
                int total = info.markers.length;
                String executed = info.mappedFiles > 0
                    ? (info.executed.size () + "/" + info.withCode.size () + " ("
                        + percent (info.executed.size (), info.withCode.size ()) + ")")
                    : "n/a";
                out.println ("| `" + info.name + "` | " + info.runs + " | " + info.generated.size () + "/" + total
                    + " (" + percent (info.generated.size (), total) + ") | " + executed + " |");
            }
            out.println ();
            for (TemplateInfo info : m_templates.values ())
            {
                List<String> notGenerated = ranges (info, false);
                List<String> notExecuted = ranges (info, true);
                if (notGenerated.isEmpty () && notExecuted.isEmpty ())
                {
                    continue;
                }
                out.println ("<details><summary><code>" + info.name + "</code>: " + notGenerated.size ()
                    + " never generated, " + notExecuted.size () + " never executed</summary>");
                out.println ();
                out.println ("```");
                if (!notGenerated.isEmpty ())
                {
                    out.println ("Never generated:");
                    for (String range : notGenerated)
                    {
                        out.println ("  " + range);
                    }
                }
                if (!notExecuted.isEmpty ())
                {
                    out.println ("Generated but never executed:");
                    for (String range : notExecuted)
                    {
                        out.println ("  " + range);
                    }
                }
                out.println ("```");
                out.println ();
                out.println ("</details>");
                out.println ();
            }
        }
        finally
        {
            out.close ();
        }
    }

    private static int regionHits (TemplateInfo info, int marker)
    {
        if (!info.generated.contains (marker))
        {
            return 0;
        }
        if (info.withCode.contains (marker) && !info.executed.contains (marker))
        {
            return 0;
        }
        return 1;
    }

    private static Map<Integer, Integer> lineHits (TemplateInfo info)
    {
        Map<Integer, Integer> hits = new TreeMap<Integer, Integer> ();
        if (info.source == null)
        {
            return hits;
        }
        if (info.markers.length == 0)
        {
            for (int line = 1; line <= info.source.size (); ++line)
            {
                if (info.source.get (line - 1).trim ().length () > 0)
                {
                    hits.put (line, 0);
                }
            }
            return hits;
        }
        for (int i = 0; i < info.markers.length; ++i)
        {
            int marker = info.markers[i];
            int count = regionHits (info, marker);
            int start = regionStart (marker);
            int end = Math.min (regionEnd (info, i), info.source.size ());
            for (int line = start; line <= end; ++line)
            {
                if (line >= 1 && info.source.get (line - 1).trim ().length () > 0
                    && !hits.containsKey (line))
                {
                    hits.put (line, count);
                }
            }
        }
        return hits;
    }

    private void writeLcov (File file, List<File> roots) throws IOException
    {
        Map<String, TemplateInfo> byPath = new TreeMap<String, TemplateInfo> ();
        for (TemplateInfo info : m_templates.values ())
        {
            if (info.path != null && info.source != null)
            {
                byPath.put (info.path, info);
            }
        }
        for (File root : roots)
        {
            File templatesDir = new File (root, "templates");
            if (templatesDir.isDirectory ())
            {
                findTemplates (root, templatesDir, "templates", byPath);
            }
        }

        PrintWriter out = open (file);
        try
        {
            for (Map.Entry<String, TemplateInfo> entry : byPath.entrySet ())
            {
                String path = entry.getKey ();
                Map<Integer, Integer> hits = lineHits (entry.getValue ());
                int hit = 0;
                out.print ("TN:\n");
                out.print ("SF:" + path + "\n");
                for (Map.Entry<Integer, Integer> lineEntry : hits.entrySet ())
                {
                    int count = lineEntry.getValue ();
                    out.print ("DA:" + lineEntry.getKey () + "," + count + "\n");
                    if (count > 0)
                    {
                        ++hit;
                    }
                }
                out.print ("LF:" + hits.size () + "\n");
                out.print ("LH:" + hit + "\n");
                out.print ("end_of_record\n");
            }
        }
        finally
        {
            out.close ();
        }
    }
}
