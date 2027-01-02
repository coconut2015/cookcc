/*
 * CookCC Copyright (c) 2008-2027, Heng Yuan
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

package org.yuanheng.cookcc.input.ap;

import java.io.IOException;
import java.util.*;
import java.util.regex.Pattern;

import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;

import org.yuanheng.cookcc.*;
import org.yuanheng.cookcc.codegen.java.JavaCodeGen;
import org.yuanheng.cookcc.doc.*;
import org.yuanheng.cookcc.util.FileHeaderScanner;

import com.sun.source.util.TreePath;

/**
 * @author  Heng Yuan
 */
class ClassVisitor
{
    private final static String PROP_OUTPUT = "outputClass";
    private final static String PROP_INPUT = "inputClass";
    private final static String PROP_TOKEN = "tokenClass";
    private final static String PROP_PUBLIC = "publicClass";
    private final static String PROP_SUPPRESSING_UNCHECK_WARNING = "SuppressUnCheckWarning";

    // javac reads the Unicode escapes of the two characters as the characters
    private final static Pattern COMMENT_END = Pattern.compile ("(\\*|\\\\u+002[aA])(/|\\\\u+002[fF])");
    private final static Pattern LEADING_SLASH = Pattern.compile ("/|\\\\u+002[fF]");

    private static String THIS_STR = "m_this.";

    static String getOutputClass (Document doc)
    {
        return (String)doc.getProperty (PROP_OUTPUT);
    }

    static String getInputClass (Document doc)
    {
        return (String)doc.getProperty (PROP_INPUT);
    }

    static String getTokenClass (Document doc)
    {
        return (String)doc.getProperty (PROP_TOKEN);
    }

    static boolean isPublic (Document doc)
    {
        return doc.getProperty (PROP_PUBLIC) == Boolean.TRUE;
    }

    /**
     * Gets the positions in the args of a @Rule.
     *
     * @param   args
     *          the positions, separated by white space or commas.
     * @return  the positions.
     * @throws  IllegalArgumentException
     *          if there is something other than a number above 0.
     */
    static int[] getArgs (String args)
    {
        String[] argv = args.split ("[\\s,]+");
        ArrayList<Integer> list = new ArrayList<Integer> ();
        for (String s : argv)
        {
            if (s == null || s.length () == 0)
                continue;
            int position;
            try
            {
                position = Integer.parseInt (s);
            }
            catch (NumberFormatException ex)
            {
                position = 0;
            }
            if (position < 1)
            {
                throw new IllegalArgumentException ("Invalid args in @Rule: " + s + " is not the position of a symbol.  The first one is 1.");
            }
            list.add (position);
        }
        int[] returnArgv = new int[list.size ()];
        for (int i = 0; i < returnArgv.length; ++i)
            returnArgv[i] = list.get (i);
        return returnArgv;
    }

    /**
     * Writes the comments at the start of a source file as one block comment.
     * A space is added where the text would end the comment.
     *
     * @param   docComment
     *          the text of the comments.
     * @return  the block comment, or an empty string if there is no text.
     */
    static String generateFileHeader (String docComment)
    {
        if (docComment == null || docComment.length () == 0)
            return "";
        String[] lines = docComment.split ("\n");
        if (lines.length == 0)
            return "";
        StringBuffer buffer = new StringBuffer ();
        boolean firstLine = true;
        for (String line : lines)
        {
            if (firstLine)
            {
                buffer.append ("/*");
                firstLine = false;
            }
            else
            {
                buffer.append (" *");
                if (LEADING_SLASH.matcher (line).lookingAt ())
                {
                    // such as a line of slashes, which would end the comment
                    buffer.append (' ');
                }
            }
            buffer.append (COMMENT_END.matcher (line).replaceAll ("$1 $2")).append ("\n");
        }
        buffer.append (" */");
        return buffer.toString ();
    }

    static String generateClassHeader (String docComment)
    {
        if (docComment == null)
            return "";
        String[] lines = docComment.split ("\n");
        StringBuffer buffer = new StringBuffer ();
        buffer.append ("/**\n");
        for (String line : lines)
        {
            buffer.append (" *");
            if (LEADING_SLASH.matcher (line).lookingAt ())
            {
                // it would end the comment
                buffer.append (' ');
            }
            // the text can have a Unicode escape that is read as * or / only now
            buffer.append (COMMENT_END.matcher (line).replaceAll ("$1 $2")).append ("\n");
        }
        buffer.append (" */");
        return buffer.toString ();
    }

    /**
     * Finds an annotation of an element, such as a method.
     *
     * @param   elem
     *          the element.
     * @param   className
     *          the annotation class name.
     * @return  the annotation, or null if the element does not have it.
     */
    static AnnotationMirror getAnnotationMirror (Element elem, String className)
    {
        for (AnnotationMirror mirror : elem.getAnnotationMirrors ())
        {
            TypeElement type = (TypeElement)mirror.getAnnotationType ().asElement ();
            if (type.getQualifiedName ().contentEquals (className))
            {
                return mirror;
            }
        }
        return null;
    }

    /**
     * Gets the annotations nested in an array attribute of a method's annotation, such as the
     * {@code @Lex} annotations of {@code @Lexs (patterns = {...})}.
     *
     * @param   method
     *          the method.
     * @param   className
     *          the class name of the outer annotation.
     * @param   attr
     *          the array attribute.
     * @return  the nested annotations in order, or null if not found.
     */
    private static List<AnnotationMirror> getNestedAnnotations (ExecutableElement method, String className, String attr)
    {
        AnnotationMirror mirror = getAnnotationMirror (method, className);
        if (mirror == null)
        {
            return null;
        }
        Map<? extends ExecutableElement, ? extends AnnotationValue> map = mirror.getElementValues ();
        for (ExecutableElement key : map.keySet ())
        {
            if (!key.getSimpleName ().contentEquals (attr))
            {
                continue;
            }
            Object value = map.get (key).getValue ();
            if (!(value instanceof List))
            {
                return null;
            }
            List<AnnotationMirror> nested = new ArrayList<AnnotationMirror> ();
            for (Object v : (List<?>)value)
            {
                nested.add ((AnnotationMirror)((AnnotationValue)v).getValue ());
            }
            return nested;
        }
        return null;
    }

    /** the current document being worked on */
    private final Document m_doc = new Document ();
    private String m_start;
    private final CookCCProcessor m_parent;
    private CookCCOption m_option;
    /** the class being visited */
    private SourceLocation m_classLocation;
    /** the method being visited, or the class */
    private SourceLocation m_currentLocation;
    /** the annotation that each grammar line number came from */
    private final Map<Long, SourceLocation> m_locations = new HashMap<Long, SourceLocation> ();
    /** the token names that the lexer patterns return, in source order */
    private final List<TokenReference> m_tokenReferences = new ArrayList<TokenReference> ();

    ClassVisitor (CookCCProcessor parent)
    {
        m_parent = parent;
    }

    private LexerDoc getLexer ()
    {
        LexerDoc lexer = m_doc.getLexer ();
        if (lexer == null)
        {
            lexer = new LexerDoc ();
            lexer.setLineMode (m_option.lineMode ());
            lexer.setPosition (m_option.position ());
            lexer.setTable (m_option.lexerTable ());
            lexer.setWarnBackup (m_option.warnBackup ());
            lexer.setYywrap (true);
            m_doc.setLexer (lexer);
        }
        return lexer;
    }

    private ParserDoc getParser ()
    {
        ParserDoc parser = m_doc.getParser ();
        if (parser == null)
        {
            parser = new ParserDoc ();
            parser.setTable (m_option.parserTable ());
            m_doc.setParser (parser);
            parser.setStart (m_start);
        }
        return parser;
    }

    private void parseShortcuts (Shortcuts shortcuts)
    {
        if (shortcuts == null)
            return;

        for (Shortcut shortcut : shortcuts.shortcuts ())
            parseShortcut (shortcut);
    }

    private void parseShortcut (Shortcut shortcut)
    {
        if (shortcut == null)
            return;

        ShortcutDoc shortcutDoc = new ShortcutDoc ();
        shortcutDoc.setName (shortcut.name ());
        shortcutDoc.setPattern (shortcut.pattern ());
        getLexer ().addShortcut (shortcutDoc);
    }

    private void parseLexs (Lexs lexs, ExecutableElement method)
    {
        if (lexs == null)
        {
            return;
        }
        parseLexs (lexs.patterns (), method, Lexs.class.getName (), "patterns");
    }

    /**
     * Parses the {@code @Lex} annotations stacked on a method, which the compiler has
     * packed into a {@link LexContainer}.
     *
     * @param   container
     *          the container, or null if the method does not have stacked {@code @Lex}.
     * @param   method
     *          the method.
     */
    private void parseLexContainer (LexContainer container, ExecutableElement method)
    {
        if (container == null)
        {
            return;
        }
        List<TreePath> paths = m_parent.getAnnotationPaths (method, Lex.class.getName ());
        if (paths == null || paths.size () != container.value ().length)
        {
            parseLexs (container.value (), method, LexContainer.class.getName (), "value");
            return;
        }
        int i = 0;
        for (Lex lex : container.value ())
        {
            TreePath path = paths.get (i++);
            parseLex (lex, method, getLineNumber (method, path), new SourceLocation (method, path));
        }
    }

    private void parseLexs (Lex[] lexs, ExecutableElement method, String className, String attr)
    {
        List<AnnotationMirror> mirrors = getNestedAnnotations (method, className, attr);
        int i = 0;
        for (Lex lex : lexs)
        {
            AnnotationMirror mirror = (mirrors == null || i >= mirrors.size ()) ? null : mirrors.get (i);
            ++i;
            parseLex (lex, method, getLineNumber (method, mirror), new SourceLocation (method, mirror));
        }
    }

    /**
     * Gets the line number of an annotation and remembers where it is, so that an error on that
     * line can be reported on the annotation.
     *
     * @param   method
     *          the method that has the annotation.
     * @param   mirror
     *          the annotation, or null for the method itself.
     * @return  the line number, or 0 if it is unknown.
     */
    private long getLineNumber (ExecutableElement method, AnnotationMirror mirror)
    {
        long lineNumber = m_parent.getLineNumber (method, mirror);
        if (lineNumber > 0 && !m_locations.containsKey (lineNumber))
        {
            m_locations.put (lineNumber, new SourceLocation (method, mirror));
        }
        return lineNumber;
    }

    /**
     * Gets the line number of an annotation found in the syntax tree and remembers where it is,
     * so that an error on that line can be reported on the annotation.
     *
     * @param   method
     *          the method that has the annotation.
     * @param   path
     *          the annotation in the syntax tree.
     * @return  the line number, or 0 if it is unknown.
     */
    private long getLineNumber (ExecutableElement method, TreePath path)
    {
        long lineNumber = m_parent.getLineNumber (path);
        if (lineNumber > 0 && !m_locations.containsKey (lineNumber))
        {
            m_locations.put (lineNumber, new SourceLocation (method, path));
        }
        return lineNumber;
    }

    /**
     * Parses a {@code @Lex} that is directly on a method, not nested in another annotation.
     *
     * @param   lex
     *          the annotation, or null if the method does not have it.
     * @param   method
     *          the method.
     */
    private void parseLex (Lex lex, ExecutableElement method)
    {
        if (lex == null)
        {
            return;
        }
        AnnotationMirror mirror = getAnnotationMirror (method, Lex.class.getName ());
        parseLex (lex, method, getLineNumber (method, mirror), new SourceLocation (method, mirror));
    }

    private void parseLex (Lex lex, ExecutableElement method, long lineNumber, SourceLocation location)
    {
        checkNoParameters (method);
        RuleDoc rule = new RuleDoc (getLexer ());

        rule.setAction (getLexAction (method, lex.token ()));

        PatternDoc pattern = new PatternDoc (false);
        pattern.setPattern (lex.pattern ());
        pattern.setNocase (lex.nocase ());
        pattern.setLineNumber (lineNumber);

        rule.addPattern (pattern);
        rule.addStates (lex.state ());
        if (rule.getStates ().length == 0)
        {
            // a blank state, which means the same as in an .xcc file
            rule.addStates (LexerDoc.INITIAL_STATE);
        }

        m_tokenReferences.add (new TokenReference (lex.token ().trim (), location));
    }

    /**
     * Checks that a method has no parameters, since the generated lexer calls it without
     * arguments.  That call would be an error or, worse, call another method with the same name.
     *
     * @param   method
     *          the method with a {@code @Lex}.
     */
    private void checkNoParameters (ExecutableElement method)
    {
        if (!method.getParameters ().isEmpty () && m_parent.isJavaOutput ())
        {
            throw new IllegalArgumentException ("Method " + method + " has parameters, but a method with @Lex is called without arguments.");
        }
    }

    private void parseIgnore (Ignore ignore, ExecutableElement method) throws IOException
    {
        if (ignore == null)
            return;

        IgnoreDoc ignoreDoc = new IgnoreDoc ();
        ignoreDoc.setList (ignore.list ());
        ignoreDoc.setLineNumber (getLineNumber (method, getAnnotationMirror (method, Ignore.class.getName ())));
        if (ignore.capture () != null)
        {
            String capture = ignore.capture ().trim ();
            if (capture.length () > 0)
                ignoreDoc.setCapture (capture);
        }
        getParser ().add (ignoreDoc);
    }

    private void parseRules (Rules rules, ExecutableElement method)
    {
        if (rules == null)
        {
            return;
        }
        parseRules (rules.rules (), method, Rules.class.getName (), "rules");
    }

    /**
     * Parses the {@code @Rule} annotations stacked on a method, which the compiler has
     * packed into a {@link RuleContainer}.
     *
     * @param   container
     *          the container, or null if the method does not have stacked {@code @Rule}.
     * @param   method
     *          the method.
     */
    private void parseRuleContainer (RuleContainer container, ExecutableElement method)
    {
        if (container == null)
        {
            return;
        }
        List<TreePath> paths = m_parent.getAnnotationPaths (method, Rule.class.getName ());
        if (paths == null || paths.size () != container.value ().length)
        {
            parseRules (container.value (), method, RuleContainer.class.getName (), "value");
            return;
        }
        int i = 0;
        for (Rule rule : container.value ())
        {
            parseRule (rule, method, getLineNumber (method, paths.get (i++)));
        }
    }

    private void parseRules (Rule[] rules, ExecutableElement method, String className, String attr)
    {
        List<AnnotationMirror> mirrors = getNestedAnnotations (method, className, attr);
        int i = 0;
        for (Rule rule : rules)
        {
            AnnotationMirror mirror = (mirrors == null || i >= mirrors.size ()) ? null : mirrors.get (i);
            ++i;
            parseRule (rule, method, getLineNumber (method, mirror));
        }
    }

    private void parseRule (Rule rule, ExecutableElement method, long lineNumber)
    {
        if (rule == null)
            return;

        GrammarDoc grammar = getParser ().getGrammar (rule.lhs ());
        RhsDoc rhs = new RhsDoc ();
        rhs.setTerms (rule.rhs ());
        if (lineNumber < 0)
        {
            rhs.setLineNumber (getLineNumber (method, getAnnotationMirror (method, Rule.class.getName ())));
        }
        else
            rhs.setLineNumber (lineNumber);
        String precedence = rule.precedence ().trim ();
        if (precedence.length () > 0)
            rhs.setPrecedence (precedence);
        String action = getParseAction (method, rule.args ());
        rhs.setAction (action);
        grammar.addRhs (rhs);
    }

    private String getLexAction (ExecutableElement method, String token)
    {
        StringBuffer buffer = new StringBuffer ();

        if (token == null || (token = token.trim ()).length () == 0)
        {
            if (method.getReturnType ().getKind () != TypeKind.VOID)
            {
                buffer.append ("return ");
            }
            buffer.append (THIS_STR).append (method.getSimpleName ()).append (" ();");
            return buffer.toString ();
        }

        if (method.getReturnType ().getKind () != TypeKind.VOID)
        {
            buffer.append ("_yyValue = ");
        }

        buffer.append (THIS_STR).append (method.getSimpleName ()).append (" ()");
        buffer.append (";");

        if ("$".equals (token))
            buffer.append (" return 0;  // token = $");
        else if ("error".equals (token))
            buffer.append (" return 1;  // token = error");
        else
            buffer.append (" return ").append (token).append (";");
        return buffer.toString ();
    }

    private String getParseAction (ExecutableElement method, String args)
    {
        if (args == null)
            args = "";
        m_parent.checkArrayBounds (method);
        StringBuffer buffer = new StringBuffer ();

        // not the name of the type, which has its annotations
        TypeKind returnKind = method.getReturnType ().getKind ();
        if (returnKind == TypeKind.INT)
        {
            buffer.append ("return ");
        }
        else if (returnKind != TypeKind.VOID)
        {
            buffer.append ("_yyValue = ");
        }

        buffer.append (THIS_STR).append (method.getSimpleName ()).append (" (");

        VariableElement[] params = method.getParameters ().toArray (new VariableElement[method.getParameters ().size ()]);

        int[] argv = getArgs (args);
        // user did not specify any arguments, then just assume that the list is the same as the arguments, in order.
        if (argv.length == 0 && params.length > 0)
        {
            argv = new int[params.length];
            for (int i = 0; i < argv.length; ++i)
                argv[i] = i + 1;
        }

        if (argv.length != params.length)
            throw new IllegalArgumentException ("Method " + method + " does not have the same number of arguments (" + argv.length + " vs " + params.length + ") as specified.");

        for (int i = 0; i < argv.length; ++i)
        {
            if (i > 0)
                buffer.append (", ");
            int v = argv[i];
            TypeMirror type = params[i].asType ();
            String cl = TypeNames.get (type);
            if (TypeVariables.isUsed (type))
            {
                // the generated class does not have the type variable
                getParser ().setProperty (PROP_SUPPRESSING_UNCHECK_WARNING, Boolean.TRUE);
                cl = m_parent.getErasure (type);
            }
            if (MissingTypes.isUsed (type))
            {
                // another annotation processor can write the class
                String name = m_parent.getSourceType (method, i);
                if (name != null)
                {
                    getParser ().setProperty (PROP_SUPPRESSING_UNCHECK_WARNING, Boolean.TRUE);
                    cl = name;
                }
            }
            if (!"java.lang.Object".equals (cl))
            {
                buffer.append ("(").append (cl).append (")");
                if (cl.indexOf ('<') > 0)
                {
                    getParser ().setProperty (PROP_SUPPRESSING_UNCHECK_WARNING, Boolean.TRUE);
                }
            }
            // the code generator checks that the rule has this symbol
            buffer.append ("$").append (v);
        }
        buffer.append (")");

        buffer.append (";");
        return buffer.toString ();
    }

    /**
     * Finds the token enum in a class.
     *
     * @param   typeElem
     *          the class.
     * @return  the enum with @CookCCToken.  If there is none, it is the first enum, and null
     *          if there are no enums.
     */
    private static Element findTokenEnum (TypeElement typeElem)
    {
        Element first = null;
        for (Element childElem : typeElem.getEnclosedElements ())
        {
            if (childElem.getKind () != ElementKind.ENUM)
            {
                continue;
            }
            if (childElem.getAnnotation (CookCCToken.class) != null)
            {
                return childElem;
            }
            if (first == null)
            {
                first = childElem;
            }
        }
        return first;
    }

    public void visit (CookCCOption option, TypeElement typeElem) throws Exception
    {
        m_option = option;
        m_classLocation = new SourceLocation (typeElem);
        m_currentLocation = m_classLocation;
        m_parent.log (m_option + "\n" + typeElem + " {");

        m_doc.setMain (false);
        String inputClass = typeElem.getQualifiedName ().toString ();
        m_doc.setProperty (PROP_INPUT, inputClass);
        TypeElement superClass = (TypeElement)((DeclaredType)typeElem.getSuperclass ()).asElement ();
        if (superClass.getQualifiedName ().contentEquals ("java.lang.Object"))
        {
            throw new IllegalArgumentException (inputClass + " must extend the class to be generated.");
        }
        if (superClass.getNestingKind ().isNested () && Main.getCodeGen () instanceof JavaCodeGen)
        {
            // the generated class has a file of its own
            throw new IllegalArgumentException (inputClass + " cannot extend " + superClass.getQualifiedName () + ", since the class to be generated must not be nested in another class.");
        }
        m_parent.checkSuperClass (typeElem, superClass);
        m_doc.setProperty (PROP_OUTPUT, superClass.getQualifiedName ().toString ());

        if (superClass.getModifiers ().contains (Modifier.PUBLIC))
            m_doc.setProperty (PROP_PUBLIC, Boolean.TRUE);

        m_doc.setUnicode (option.unicode ());
        m_doc.setRT (option.rt ());
        m_start = option.start ();

        String tokenClass = option.tokenClass ();
        if (tokenClass != null && (tokenClass = tokenClass.trim ()).length () != 0)
            m_doc.setProperty (PROP_TOKEN, tokenClass);

        // try to get the file header
        try
        {
            CharSequence source = m_parent.getSource (superClass);
            m_doc.addCode ("fileheader", generateFileHeader (FileHeaderScanner.getFileHeader (source)));
        }
        catch (Exception ex)
        {
        }
        // try to get the class header
        m_doc.addCode ("classheader", generateClassHeader (m_parent.getJavaDoc (superClass)));

        Element tokenEnum = findTokenEnum (typeElem);

        // now we can scan the enclosing elements
        for (Element childElem : typeElem.getEnclosedElements ())
        {
            if (childElem.equals (tokenEnum))
            {
                if (m_doc.getProperty (PROP_TOKEN) == null)
                {
                    m_parent.log ("Associating " + childElem + " with " + typeElem);
                    m_doc.setProperty (PROP_TOKEN, ((TypeElement)childElem).getQualifiedName ().toString ());
                    m_parent.visit (childElem);
                }
            }
            else if (childElem.getKind () == ElementKind.CLASS)
            {
                m_parent.visit (childElem);
            }
            if (childElem.getKind () == ElementKind.METHOD)
            {
                visitMethod ((ExecutableElement)childElem);
            }
        }
        m_parent.log ("}");
    }

    public void visitMethod (ExecutableElement method) throws IOException
    {
        m_currentLocation = new SourceLocation (method);
        parseLexs (method.getAnnotation (Lexs.class), method);
        parseLexContainer (method.getAnnotation (LexContainer.class), method);
        parseLex (method.getAnnotation (Lex.class), method);
        parseShortcuts (method.getAnnotation (Shortcuts.class));
        parseShortcut (method.getAnnotation (Shortcut.class));
        parseIgnore (method.getAnnotation (Ignore.class), method);
        parseRules (method.getAnnotation (Rules.class), method);
        parseRuleContainer (method.getAnnotation (RuleContainer.class), method);
        parseRule (method.getAnnotation (Rule.class), method, -1);
    }

    public Document getDoc ()
    {
        return m_doc;
    }

    /**
     * Gets the location of the class being visited.
     *
     * @return  the class location.
     */
    SourceLocation getLocation ()
    {
        return m_classLocation;
    }

    /**
     * Gets the location of the method being visited, or of the class outside of methods.
     *
     * @return  the current location.
     */
    SourceLocation getCurrentLocation ()
    {
        return m_currentLocation;
    }

    /**
     * Checks if the token of a {@code @Lex} is a name that must be in the token enum.
     */
    private static boolean isTokenName (String token)
    {
        return !"$".equals (token) && !"error".equals (token) && SourceVersion.isIdentifier (token);
    }

    /**
     * Checks if a {@code @Lex} has the name of a token.
     *
     * @return  true if one has.
     */
    boolean hasTokenNames ()
    {
        for (TokenReference reference : m_tokenReferences)
        {
            if (isTokenName (reference.m_name))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Gets the token names in the {@code @Lex} annotations that are not in the token enum.
     * <p>
     * Only plain names are checked.  The special tokens {@code $} and {@code error}, and anything
     * else that is copied to the generated code as is, such as a character literal, are not
     * names in the enum.
     *
     * @return  the unknown token names in source order.  It is empty if the document has no
     *          tokens to check against.
     */
    List<TokenReference> getUnknownTokens ()
    {
        List<TokenReference> unknown = new ArrayList<TokenReference> ();
        if (!m_doc.hasTokens ())
        {
            return unknown;
        }
        Set<String> names = new HashSet<String> ();
        for (TokensDoc tokens : m_doc.getTokens ())
        {
            if (tokens.getTokens () != null)
            {
                Collections.addAll (names, tokens.getTokens ());
            }
        }
        for (TokenReference reference : m_tokenReferences)
        {
            String name = reference.m_name;
            if (!isTokenName (name))
            {
                continue;
            }
            if (!names.contains (name))
            {
                unknown.add (reference);
            }
        }
        return unknown;
    }

    /**
     * Gets the annotation that a grammar line number came from.
     *
     * @param   lineNumber
     *          the line number.
     * @return  the location, or null if no grammar item is on that line.
     */
    SourceLocation getLocation (long lineNumber)
    {
        return m_locations.get (lineNumber);
    }
}
