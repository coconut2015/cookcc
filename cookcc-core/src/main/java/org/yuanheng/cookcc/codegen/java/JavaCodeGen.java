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
package org.yuanheng.cookcc.codegen.java;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.codegen.TemplateCoverage;
import org.yuanheng.cookcc.codegen.TemplatedCodeGen;
import org.yuanheng.cookcc.codegen.options.AbstractOption;
import org.yuanheng.cookcc.codegen.options.ClassOption;
import org.yuanheng.cookcc.codegen.options.OutputDirectoryOption;
import org.yuanheng.cookcc.codegen.xtx.XtxLexerInfo;
import org.yuanheng.cookcc.codegen.xtx.XtxParserInfo;
import org.yuanheng.cookcc.dfa.LexerDFAInfo;
import org.yuanheng.cookcc.dfa.ParserDFAInfo;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.doc.RuleDoc;
import org.yuanheng.cookcc.doc.TypeDoc;
import org.yuanheng.cookcc.interfaces.CodeGen;
import org.yuanheng.cookcc.interfaces.OptionHandler;

import freemarker.core.JavaStringResourceBI;

/**
 * @author  Heng Yuan
 */
public class JavaCodeGen extends TemplatedCodeGen implements CodeGen
{
    public final static String DEFAULTS_URI = "/templates/java/defaults.properties";
    public final static String TEMPLATE_URI = "templates/java/class.ftl";

    public static String OPTION_PUBLIC = "-public";
    public static String OPTION_GENERICS = "-generics";
    public static String OPTION_EXTEND = "-extend";
    public static String OPTION_NOGENERATED = "-nogenerated";

    private final OutputDirectoryOption m_outputDirectoryOption = new OutputDirectoryOption ();

    private final ClassOption m_classOption = new ClassOption ();

    private final OptionHandler m_publicOption = new OptionHandler ()
    {
        @Override
        public String getOption ()
        {
            return OPTION_PUBLIC;
        }

        @Override
        public boolean requireArguments ()
        {
            return false;
        }

        @Override
        public void handleOption (String value) throws Exception
        {
        }

        @Override
        public String toString ()
        {
            return OPTION_PUBLIC + "\t\t\t\tSet class scope to public.";
        }
    };

    private final OptionHandler m_genericsOption = new OptionHandler ()
    {
        @Override
        public String getOption ()
        {
            return OPTION_GENERICS;
        }

        @Override
        public boolean requireArguments ()
        {
            return false;
        }

        @Override
        public void handleOption (String value) throws Exception
        {
        }

        @Override
        public String toString ()
        {
            return OPTION_GENERICS + "\t\t\tGenerate Java code with generics.";
        }
    };

    private final OptionHandler m_extendOption = new OptionHandler ()
    {
        @Override
        public String getOption ()
        {
            return OPTION_EXTEND;
        }

        @Override
        public boolean requireArguments ()
        {
            return true;
        }

        @Override
        public void handleOption (String value) throws Exception
        {
        }

        @Override
        public String toString ()
        {
            return OPTION_EXTEND + "\t\t\t\tSet the parent class of the generated class.";
        }
    };

    private final OptionHandler m_noGeneratedOption = new OptionHandler ()
    {
        @Override
        public String getOption ()
        {
            return OPTION_NOGENERATED;
        }

        @Override
        public boolean requireArguments ()
        {
            return false;
        }

        @Override
        public void handleOption (String value) throws Exception
        {
        }

        @Override
        public String toString ()
        {
            return OPTION_NOGENERATED + "\t\t\tDo not mark generated classes with a Generated annotation.";
        }
    };

    private final OptionHandler m_abstractOption = new AbstractOption ();

    private final OptionMap m_options = new OptionMap ();

    private String m_generatedAnnotation;

    {
        m_options.registerOptionHandler (m_outputDirectoryOption);
        m_options.registerOptionHandler (m_classOption);
        m_options.registerOptionHandler (m_publicOption);
        m_options.registerOptionHandler (m_genericsOption);
        m_options.registerOptionHandler (m_abstractOption);
        m_options.registerOptionHandler (m_extendOption);
        m_options.registerOptionHandler (m_noGeneratedOption);
    }

    /**
     * Rejects the full lexer table for a Unicode lexer.  It has 65537 entries
     * for each state, so even small grammars give megabytes of Java code, and
     * larger ones exceed the limits of a class file.  ecs is about as fast in Java.
     */
    @Override
    protected void checkLexerTable (String table, boolean unicode)
    {
        if (unicode && "full".equals (table))
        {
            throw new IllegalArgumentException ("invalid lexer table: full.  A Unicode lexer in Java cannot use the full table; use ecs or compressed.");
        }
    }

    /**
     * Prepares the actions that the template writes.  Tests can send the rules
     * through XTX.
     */
    private static ParserActions getActions (Object parser, String prolog, TypeDoc[] types)
    {
        if (parser instanceof XtxParserInfo)
        {
            XtxParserInfo info = (XtxParserInfo)parser;
            return new ParserActions (info.getCases (), prolog, types, info.getRules (), info.getFormats ());
        }
        ParserDFAInfo info = (ParserDFAInfo)parser;
        return new ParserActions (info.getCases (), prolog, types, info.getRules (), info.getFormats ());
    }

    /**
     * Prepares the actions of the lexer, in the same way.
     */
    private static LexerActions getLexerActions (Object lexer, String prolog)
    {
        RuleDoc[] rules = lexer instanceof XtxLexerInfo ? ((XtxLexerInfo)lexer).getCases () : ((LexerDFAInfo)lexer).getCases ();
        return new LexerActions (rules, prolog);
    }

    private void generateTemplateOutput (Document doc, File file) throws Exception
    {
        if (doc.getLexer () == null && doc.getParser () == null)
            return;

        Map<String, Object> map = new HashMap<String, Object> ();
        for (Object key : JavaResources.defaults.keySet ())
            map.put (key.toString (), JavaResources.defaults.getProperty (key.toString ()));

        // check if user specifically set the main function flag
        if (doc.getMain () != null)
            map.put ("main", doc.getMain ());

        String cl = m_classOption.getClassName ();

        if (cl != null && cl.length () > 0)
        {
            String packageName = getPackageName (cl);
            String className = getClassName (cl);
            map.put ("ccclass", className);
            if (packageName.length () > 0)
                map.put ("package", packageName);
        }
        if (m_options.hasOption (OPTION_PUBLIC))
            map.put ("public", Boolean.TRUE);
        if (m_options.hasOption (OPTION_GENERICS))
            map.put ("generics", Boolean.TRUE);
        if (m_options.hasOption (AbstractOption.OPTION_ABSTRACT))
        {
            map.put ("abstract", Boolean.TRUE);
            map.put ("main", Boolean.FALSE);        // force disable output main since we can't instantiate the class
        }
        if (m_options.hasOption (OPTION_EXTEND))
        {
            String parentClass = m_options.getArgument (OPTION_EXTEND);
            if (parentClass != null && (parentClass = parentClass.trim ()).length () > 0)
                map.put ("extend", parentClass);
        }
        if (!m_options.hasOption (OPTION_NOGENERATED))
        {
            if (m_generatedAnnotation != null)
            {
                map.put ("generated", "@" + m_generatedAnnotation);
            }
            else
            {
                // a nested class cannot have the name of its outer class.  JaCoCo
                // looks for "Generated" anywhere in the name.
                String name = "Generated".equals (map.get ("ccclass")) ? "YYGenerated" : "Generated";
                map.put ("generated", "@" + map.get ("ccclass") + "." + name);
                map.put ("generateddecl", name);
            }
        }
        setup (map, doc);
        if (map.get ("lexer") != null)
        {
            map.put ("lexerActions", getLexerActions (map.get ("lexer"), doc.getCode ().get ("lexerprolog")));
        }
        if (map.get ("parser") != null)
        {
            String prolog = doc.getCode ().get ("parserprolog");
            map.put ("actions", getActions (map.get ("parser"), prolog, doc.getParser ().getTypes ()));
        }
        new JavaChecker (doc).check ();
        StringWriter sw = new StringWriter ();
        // String resource field names (s_s1, s_s2, ...) are numbered per class.
        JavaStringResourceBI.reset ();
        try
        {
            TemplateCoverage.process (JavaResources.template, map, sw);
        }
        finally
        {
            // don't keep the arrays on this thread after the class is generated
            JavaStringResourceBI.reset ();
        }
        Writer fw = new OutputStreamWriter (new FileOutputStream (file), "US-ASCII");
        try
        {
            fw.write (toAscii (sw.toString ()));
        }
        finally
        {
            fw.close ();
        }
    }

    @Override
    public void generateOutput (Document doc) throws Exception
    {
        String cl = m_classOption.getClassName ();
        String className = cl == null ? JavaResources.defaults.getProperty ("ccclass") : cl;
        String packageName = getPackageName (className);
        className = getClassName (className);

        // now we check if we can create the directories of the package name
        File dir = m_outputDirectoryOption.getOutputDirectory ();
        if (packageName.length () > 0)
        {
            String[] subDirs = packageName.split ("\\.");
            for (String d : subDirs)
            {
                File subDir = new File (dir, d);
                if (subDir.isDirectory () && subDir.exists ())
                {
                    dir = subDir;
                    continue;
                }
                if (!subDir.mkdir ())
                    throw new IllegalArgumentException ("Unable to create directories for " + cl);
                dir = subDir;
            }
        }

        generateTemplateOutput (doc, new File (dir, className + ".java"));
    }

    @Override
    protected boolean isXtxRoundTrip ()
    {
        return true;
    }

    @Override
    public OptionMap getOptions ()
    {
        return m_options;
    }

    /**
     * Sets the fully qualified name of the annotation type used to mark the
     * generated classes.  {@code null} (the default) means the generated class
     * declares its own nested annotation type named {@code Generated}, so the
     * output needs no extra library.  The annotation processor sets this to
     * {@code org.yuanheng.cookcc.Generated}.
     *
     * @param   annotationClass
     *          the fully qualified name of the annotation type, or {@code null} to declare a nested
     *          {@code Generated} annotation ({@code YYGenerated} if the class is named {@code Generated}).
     */
    public void setGeneratedAnnotation (String annotationClass)
    {
        m_generatedAnnotation = annotationClass;
    }

    /**
     * Gets the fully qualified name of the annotation type used to mark the
     * generated classes.  {@code null} (the default) means the generated class
     * declares its own nested annotation type named {@code Generated}, so the
     * output needs no extra library.  The annotation processor sets this to
     * {@code org.yuanheng.cookcc.Generated}.
     *
     * @return  the fully qualified name of the annotation type, or {@code null}.
     */
    public String getGeneratedAnnotation ()
    {
        return m_generatedAnnotation;
    }

    /**
     * Replaces every non-ASCII character with a Java unicode escape (a
     * backslash, the letter u and four hex digits), so that the generated
     * file compiles the same whatever source encoding javac uses.
     *
     * @param   code
     *          the generated Java code.
     * @return  the code with only ASCII characters.
     */
    static String toAscii (String code)
    {
        StringBuilder builder = null;
        int length = code.length ();
        for (int i = 0; i < length; ++i)
        {
            char ch = code.charAt (i);
            if (ch < 0x80)
            {
                if (builder != null)
                {
                    builder.append (ch);
                }
                continue;
            }
            if (builder == null)
            {
                builder = new StringBuilder (length + 64);
                builder.append (code, 0, i);
            }
            builder.append (String.format ("\\u%04x", (int)ch));
        }
        return builder == null ? code : builder.toString ();
    }

    private static String getClassName (String className)
    {
        int index = className.lastIndexOf ('.');
        if (index < 0)
            return className;
        else
            return className.substring (index + 1);
    }

    private static String getPackageName (String className)
    {
        int index = className.lastIndexOf ('.');
        if (index < 0)
            return "";
        else
            return className.substring (0, index);
    }
}
