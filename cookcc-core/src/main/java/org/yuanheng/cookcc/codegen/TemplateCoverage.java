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
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.net.URL;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import freemarker.core.Environment;
import freemarker.template.SimpleScalar;
import freemarker.template.Template;
import freemarker.template.TemplateException;
import freemarker.template.TemplateMethodModelEx;
import freemarker.template.TemplateModelException;
import freemarker.template.TemplateNumberModel;

/**
 * Records which parts of the FreeMarker templates a code generation run
 * uses, so that the integration tests can report template coverage.
 * <p>
 * It is off unless the <code>cookcc.templatecoverage</code> system property
 * names a directory.  When it is on, every template is loaded with a marker
 * after each line that ends with a control directive such as
 * <code>&lt;#if&gt;</code>, <code>&lt;#else&gt;</code> or
 * <code>&lt;/#list&gt;</code>.  A marker is an <code>&lt;#assign&gt;</code>
 * that calls back into this class and outputs nothing, so the generated code
 * stays the same.  Each run writes a <code>.tcov</code> file to the directory
 * with the template name, a hash of the output, the template lines of all
 * markers, and the markers that ran with the output line they ran at.  The
 * report step in <code>make.sh test --coverage</code> combines these files
 * with the JaCoCo coverage of the generated code.
 *
 * @author  Heng Yuan
 * @since   0.4.3
 */
public class TemplateCoverage
{
    /** the system property that names the output directory */
    public final static String PROP_DIRECTORY = "cookcc.templatecoverage";

    /** the name of the FreeMarker method that a marker calls */
    public final static String MARK_FUNCTION = "__ccMark";

    private final static Pattern s_directive = Pattern.compile (
        "</?#(if|elseif|else|list|items|sep|switch|case|default|on|macro|function|attempt|recover)\\b");

    private final static ThreadLocal<Recorder> s_recorder = new ThreadLocal<Recorder> ();

    private final static Map<String, int[]> s_markers = new HashMap<String, int[]> ();

    /**
     * The template source with markers, and the template lines of the
     * markers.
     */
    public static class MarkedSource
    {
        private final String m_source;
        private final int[] m_markers;

        MarkedSource (String source, int[] markers)
        {
            m_source = source;
            m_markers = markers;
        }

        public String getSource ()
        {
            return m_source;
        }

        /**
         * Gets the template lines of the markers.  0 is the marker at the
         * start of the template, any other value is the line of the
         * directive that the marker follows.
         *
         * @return  the marker lines in ascending order.
         */
        public int[] getMarkers ()
        {
            return m_markers;
        }
    }

    /**
     * Counts the output lines and keeps the output text of one run.
     */
    private static class CountingWriter extends Writer
    {
        private final Writer m_out;
        private final StringBuilder m_text = new StringBuilder ();
        private int m_line = 1;

        CountingWriter (Writer out)
        {
            m_out = out;
        }

        @Override
        public void write (char[] buffer, int offset, int length) throws IOException
        {
            for (int i = offset; i < offset + length; ++i)
            {
                if (buffer[i] == '\n')
                {
                    ++m_line;
                }
            }
            m_text.append (buffer, offset, length);
            m_out.write (buffer, offset, length);
        }

        @Override
        public void flush () throws IOException
        {
            m_out.flush ();
        }

        @Override
        public void close () throws IOException
        {
            m_out.close ();
        }
    }

    /**
     * The markers that one run has passed.
     */
    private static class Recorder
    {
        private final CountingWriter m_writer;
        private final StringBuilder m_hits = new StringBuilder ();

        Recorder (CountingWriter writer)
        {
            m_writer = writer;
        }

        void hit (int templateLine)
        {
            int outputLine = -1;
            Environment env = Environment.getCurrentEnvironment ();
            // output captured elsewhere (for example in a variable) has no line
            if (env != null && env.getOut () == m_writer)
            {
                outputLine = m_writer.m_line;
            }
            m_hits.append ("hit ").append (templateLine).append (' ').append (outputLine).append ('\n');
        }
    }

    /**
     * The FreeMarker method that a marker calls.
     */
    private static class MarkMethod implements TemplateMethodModelEx
    {
        @Override
        public Object exec (List arguments) throws TemplateModelException
        {
            Recorder recorder = s_recorder.get ();
            if (recorder != null && arguments.size () == 1
                && arguments.get (0) instanceof TemplateNumberModel)
            {
                recorder.hit (((TemplateNumberModel)arguments.get (0)).getAsNumber ().intValue ());
            }
            return new SimpleScalar ("");
        }
    }

    /**
     * Gets the output directory.
     *
     * @return  the directory, or null if template coverage is off.
     */
    public static File getDirectory ()
    {
        String dir = System.getProperty (PROP_DIRECTORY);
        if (dir == null || dir.length () == 0)
        {
            return null;
        }
        return new File (dir);
    }

    /**
     * Gets the FreeMarker method that markers call.
     *
     * @return  the method model.
     */
    public static TemplateMethodModelEx getMarkFunction ()
    {
        return new MarkMethod ();
    }

    /**
     * Adds the markers to a template source.
     *
     * @param   source  the template source.
     * @return  the source with markers, and the marker lines.
     */
    public static MarkedSource addMarkers (String source)
    {
        List<Integer> markers = new ArrayList<Integer> ();
        StringBuilder builder = new StringBuilder ();
        markers.add (0);
        builder.append (marker (0));

        boolean inComment = false;
        int lineNumber = 0;
        int start = 0;
        while (start < source.length ())
        {
            ++lineNumber;
            int end = source.indexOf ('\n', start);
            if (end < 0)
            {
                end = source.length ();
            }
            String line = source.substring (start, end);

            // lines inside a multi-line FTL comment get no marker
            boolean wasInComment = inComment;
            int commentStart = wasInComment ? 0 : line.lastIndexOf ("<#--");
            if (commentStart >= 0 && line.indexOf ("-->", commentStart) < 0)
            {
                inComment = true;
            }
            else if (wasInComment && line.contains ("-->"))
            {
                inComment = false;
            }

            int contentEnd = line.length ();
            while (contentEnd > 0 && Character.isWhitespace (line.charAt (contentEnd - 1)))
            {
                --contentEnd;
            }
            String content = line.substring (0, contentEnd);
            if (!wasInComment && !inComment && endsWithDirective (content))
            {
                markers.add (lineNumber);
                builder.append (content).append (marker (lineNumber)).append (line.substring (contentEnd));
            }
            else
            {
                builder.append (line);
            }
            if (end < source.length ())
            {
                builder.append ('\n');
            }
            start = end + 1;
        }

        int[] array = new int[markers.size ()];
        for (int i = 0; i < array.length; ++i)
        {
            array[i] = markers.get (i);
        }
        return new MarkedSource (builder.toString (), array);
    }

    /**
     * Checks if a line ends with a single control directive tag, such as
     * <code>&lt;#if x&gt;</code> or <code>&lt;/#list&gt;</code>.
     */
    private static boolean endsWithDirective (String content)
    {
        if (!content.endsWith (">"))
        {
            return false;
        }
        int tagStart = Math.max (content.lastIndexOf ("<#"), content.lastIndexOf ("</#"));
        if (tagStart < 0)
        {
            return false;
        }
        String tag = content.substring (tagStart);
        if (tag.startsWith ("<#--") || tag.indexOf ('>') != tag.length () - 1)
        {
            return false;
        }
        Matcher matcher = s_directive.matcher (tag);
        return matcher.lookingAt ();
    }

    private static String marker (int line)
    {
        return "<#assign __ccm = " + MARK_FUNCTION + "(" + line + ")>";
    }

    /**
     * Reads a template and adds the markers.
     *
     * @param   name        the template name.
     * @param   reader      the template source.
     * @return  a reader of the source with markers.
     * @throws  IOException if the source cannot be read.
     */
    static String readMarked (String name, Reader reader) throws IOException
    {
        StringBuilder builder = new StringBuilder ();
        char[] buffer = new char[4096];
        int length;
        while ((length = reader.read (buffer)) > 0)
        {
            builder.append (buffer, 0, length);
        }
        reader.close ();
        MarkedSource marked = addMarkers (builder.toString ());
        synchronized (s_markers)
        {
            s_markers.put (name, marked.getMarkers ());
        }
        return marked.getSource ();
    }

    private static int[] getMarkers (Template template) throws IOException
    {
        String name = template.getName ();
        synchronized (s_markers)
        {
            int[] markers = s_markers.get (name);
            if (markers != null)
            {
                return markers;
            }
        }
        // the template was loaded some other way; read its source again
        URL url = TemplateCoverage.class.getClassLoader ().getResource (name);
        if (url == null)
        {
            return new int[0];
        }
        InputStream is = url.openStream ();
        readMarked (name, new InputStreamReader (is, "UTF-8"));
        synchronized (s_markers)
        {
            return s_markers.get (name);
        }
    }

    /**
     * Processes a template.  When template coverage is on, it also writes a
     * <code>.tcov</code> file for this run.
     *
     * @param   template            the template.
     * @param   model               the data model.
     * @param   out                 the output.
     * @throws  TemplateException   if the template fails.
     * @throws  IOException         if the output cannot be written.
     */
    public static void process (Template template, Object model, Writer out)
        throws TemplateException, IOException
    {
        File dir = getDirectory ();
        if (dir == null)
        {
            template.process (model, out);
            return;
        }
        CountingWriter writer = new CountingWriter (out);
        Recorder recorder = new Recorder (writer);
        Recorder previous = s_recorder.get ();
        s_recorder.set (recorder);
        try
        {
            template.process (model, writer);
            writer.flush ();
        }
        finally
        {
            s_recorder.set (previous);
        }
        write (dir, template, writer.m_text.toString (), recorder);
    }

    private static void write (File dir, Template template, String text, Recorder recorder)
        throws IOException
    {
        if (!dir.isDirectory () && !dir.mkdirs ())
        {
            throw new IOException ("unable to create " + dir);
        }
        StringBuilder builder = new StringBuilder ();
        builder.append ("template ").append (template.getName ()).append ('\n');
        builder.append ("hash ").append (hash (text)).append ('\n');
        builder.append ("markers");
        for (int line : getMarkers (template))
        {
            builder.append (' ').append (line);
        }
        builder.append ('\n');
        builder.append (recorder.m_hits);

        File file = File.createTempFile ("run-", ".tcov", dir);
        Writer fw = new OutputStreamWriter (new FileOutputStream (file), "UTF-8");
        try
        {
            fw.write (builder.toString ());
        }
        finally
        {
            fw.close ();
        }
    }

    /**
     * Computes the hash that a <code>.tcov</code> file uses to identify its
     * output: SHA-1 of the UTF-8 text, with line endings normalized to LF.
     *
     * @param   text    the output text.
     * @return  the hash in lowercase hexadecimal.
     */
    public static String hash (String text)
    {
        try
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
        catch (NoSuchAlgorithmException ex)
        {
            throw new IllegalStateException (ex);
        }
        catch (IOException ex)
        {
            throw new IllegalStateException (ex);
        }
    }
}
