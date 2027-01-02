/*
 * Copyright (c) 2008-2027, Heng Yuan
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

import java.io.File;
import java.io.IOException;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.util.*;

import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import javax.tools.*;

import org.yuanheng.cookcc.*;
import org.yuanheng.cookcc.codegen.TemplateCoverage;
import org.yuanheng.cookcc.codegen.java.JavaCodeGen;
import org.yuanheng.cookcc.codegen.options.AbstractOption;
import org.yuanheng.cookcc.codegen.options.ClassOption;
import org.yuanheng.cookcc.codegen.options.OutputDirectoryOption;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.doc.TokensDoc;
import org.yuanheng.cookcc.exception.CookCCException;
import org.yuanheng.cookcc.interfaces.CodeGen;
import org.yuanheng.cookcc.interfaces.WarningHandler;

import com.sun.source.tree.AnnotationTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.Tree;
import com.sun.source.util.TreePath;
import com.sun.source.util.Trees;

/**
 * @author  Heng Yuan
 */
public class CookCCProcessor implements Processor
{
    public final static String TEMPLATE_URI = "templates/javaap/javaap.ftl";

    private static void addTokens (Document doc, Collection<TokensDoc> tokens)
    {
        if (doc == null || tokens == null)
            return;
        for (TokensDoc tokensDoc : tokens)
            doc.addTokens (tokensDoc);
    }

    static Map<String, String> convertOptions (Map<String, String> aptOptions)
    {
        HashMap<String, String> ccOptions = new HashMap<String, String> ();
        for (Map.Entry<String, String> entry: aptOptions.entrySet ())
        {
            String option = "-" + entry.getKey ();
            String value = entry.getValue ();
            ccOptions.put (option, value);
        }
        return ccOptions;
    }

    private ProcessingEnvironment m_env;
    private Types m_typeUtils;
    private Elements m_elementUtils;
    // private Filer m_filer;
    private Messager m_messager;
    private Trees m_trees;

    private final Map<String, Document> m_docs = new HashMap<String, Document> ();
    /** the class visitor of each document, to find the source of an error */
    private final Map<Document, ClassVisitor> m_visitors = new IdentityHashMap<Document, ClassVisitor> ();
    private final Map<String, Collection<TokensDoc>> m_tokens = new HashMap<String, Collection<TokensDoc>> ();
    /** the documents whose output an earlier round already generated */
    private final Set<Document> m_generated = Collections.newSetFromMap (new IdentityHashMap<Document, Boolean> ());

    private final MisplacedAnnotations m_misplacedAnnotations = new MisplacedAnnotations (this);

    /** there is an error in the -A options */
    private boolean m_badOptions;

    private boolean m_javaOutput;

    public CookCCProcessor ()
    {
    }

    public Messager getMessager ()
    {
        return m_messager;
    }

    public void log (String message)
    {
        // m_messager.printMessage (Kind.NOTE, message);
    }

    public void warn (String message)
    {
        m_messager.printMessage (Diagnostic.Kind.WARNING, message);
    }

    /**
     * Reports an error through the compiler, which makes the compilation fail.
     *
     * @param   message
     *          the error message.
     */
    public void error (String message)
    {
        m_messager.printMessage (Diagnostic.Kind.ERROR, message);
    }

    /**
     * Reports an error on a source element through the compiler, which makes the compilation fail.
     *
     * @param   message
     *          the error message.
     * @param   location
     *          where the error is.  The compiler shows the file and line of the element, and of the
     *          annotation when there is one.
     */
    void error (String message, SourceLocation location)
    {
        report (Diagnostic.Kind.ERROR, message, location);
    }

    private void report (Diagnostic.Kind kind, String message, SourceLocation location)
    {
        if (location.m_path != null && printMessage (kind, message, location.m_path))
        {
            return;
        }
        if (location.m_mirror == null)
        {
            m_messager.printMessage (kind, message, location.m_element);
        }
        else
        {
            m_messager.printMessage (kind, message, location.m_element, location.m_mirror);
        }
    }

    /**
     * Reports an error or a warning on a node of the syntax tree through the compiler.
     * <p>
     * javac has had {@code Trees.printMessage} since Java 6, but the Trees API that CookCC is
     * compiled against predates it, so it is called by reflection.
     *
     * @param   kind
     *          the kind of message.
     * @param   message
     *          the message.
     * @param   path
     *          the node.
     * @return  true if the message was reported, false if the compiler cannot do it.
     */
    private boolean printMessage (Diagnostic.Kind kind, String message, TreePath path)
    {
        Trees trees = getTrees ();
        if (trees == null)
        {
            return false;
        }
        try
        {
            Method method = Trees.class.getMethod ("printMessage", Diagnostic.Kind.class, CharSequence.class, Tree.class, CompilationUnitTree.class);
            method.invoke (trees, kind, message, path.getLeaf (), path.getCompilationUnit ());
            return true;
        }
        catch (Exception ex)
        {
            return false;
        }
    }

    /**
     * Reports an exception thrown while processing a grammar as an error on the source it came
     * from.
     *
     * @param   ex
     *          the exception.
     * @param   visitor
     *          the visitor of the class being processed.
     */
    private void error (Exception ex, ClassVisitor visitor)
    {
        if (ex instanceof CookCCException)
        {
            // a grammar error: point at the annotation on its line; its message is in toString ()
            SourceLocation location = visitor.getLocation (((CookCCException)ex).getLineNumber ());
            error (ex.toString (), location == null ? visitor.getLocation () : location);
            return;
        }
        String message = ex.getMessage ();
        error (message == null ? ex.toString () : message, visitor.getLocation ());
        // a bug in CookCC rather than a wrong option: the stack trace helps to find the cause
        if (!Main.isUserError (ex))
        {
            ex.printStackTrace ();
        }
    }

    public Element getElement (TypeMirror t)
    {
        return m_typeUtils.asElement (t);
    }

    /**
     * Gets a type without its type arguments and type variables, for a cast.
     *
     * @param   t
     *          the type.
     * @return  the erasure of the type, such as <code>java.util.List</code> for
     *          <code>java.util.List&lt;T&gt;</code>.  For a type variable with
     *          several bounds, it has all of them, such as
     *          <code>java.lang.Number &amp; java.lang.Runnable</code>.
     */
    String getErasure (TypeMirror t)
    {
        TypeMirror bound = t;
        while (bound.getKind () == TypeKind.TYPEVAR)
        {
            bound = ((TypeVariable)bound).getUpperBound ();
        }
        if (bound.getKind () != TypeKind.INTERSECTION)
        {
            return TypeNames.get (m_typeUtils.erasure (t));
        }
        StringBuilder buffer = new StringBuilder ();
        for (TypeMirror type : ((IntersectionType)bound).getBounds ())
        {
            buffer.append (buffer.length () == 0 ? "" : " & ").append (TypeNames.get (m_typeUtils.erasure (type)));
        }
        return buffer.toString ();
    }

    /**
     * Checks that the generated code can call a method with arrays of type
     * variables.
     * <p>
     * The cast for such a parameter is an array of the first bound of the type
     * variable.  If there are more bounds, the first one has to have them too,
     * since Java has no cast to an array with several element types.
     *
     * @param   method
     *          the method with a rule.
     * @throws  IllegalArgumentException
     *          if it cannot be called.
     */
    void checkArrayBounds (ExecutableElement method)
    {
        // other output does not have the casts
        if (!m_javaOutput || isRawCall (method))
        {
            return;
        }
        for (VariableElement parameter : method.getParameters ())
        {
            TypeMirror element = parameter.asType ();
            boolean array = false;
            while (element.getKind () == TypeKind.ARRAY || element.getKind () == TypeKind.TYPEVAR)
            {
                array |= element.getKind () == TypeKind.ARRAY;
                element = element.getKind () == TypeKind.ARRAY ? ((ArrayType)element).getComponentType () : ((TypeVariable)element).getUpperBound ();
            }
            if (array && element.getKind () == TypeKind.INTERSECTION && !isFirstBoundEnough ((IntersectionType)element))
            {
                throw new IllegalArgumentException ("A method with @Rule cannot have a parameter of the type " + TypeNames.get (parameter.asType ()) +
                                                    ", since its elements have several bounds and Java has no cast to such an array.  Use an array of one of them, such as " +
                                                    TypeNames.get (m_typeUtils.erasure (parameter.asType ())) + ".");
            }
        }
    }

    /**
     * Checks if the generated code calls a method of a raw type, since its class
     * or one around it has type parameters.  Java ignores the bounds then.
     */
    private static boolean isRawCall (ExecutableElement method)
    {
        Element element = method;
        while (!element.getModifiers ().contains (Modifier.STATIC) && element.getEnclosingElement () instanceof TypeElement)
        {
            element = element.getEnclosingElement ();
            if (!((TypeElement)element).getTypeParameters ().isEmpty ())
            {
                return true;
            }
        }
        return false;
    }

    private boolean isFirstBoundEnough (IntersectionType type)
    {
        TypeMirror first = m_typeUtils.erasure (type.getBounds ().get (0));
        for (TypeMirror bound : type.getBounds ())
        {
            if (!m_typeUtils.isSubtype (first, m_typeUtils.erasure (bound)))
            {
                return false;
            }
        }
        return true;
    }

    public String getJavaDoc (Element e)
    {
        return m_elementUtils.getDocComment (e);
    }

    /**
     * Gets the type of a parameter for a cast from the source, for a class that
     * the compiler does not know yet.
     *
     * @param   method
     *          the method.
     * @param   index
     *          the index of the parameter.
     * @return  the name of the type, or null if it is unknown, such as when the
     *          compiler is not javac.
     */
    String getSourceType (ExecutableElement method, int index)
    {
        Trees trees = getTrees ();
        TreePath path = trees == null ? null : trees.getPath (method);
        if (path == null || !(path.getLeaf () instanceof MethodTree))
        {
            return null;
        }
        return new SourceTypeNames (trees, path).get (((MethodTree)path.getLeaf ()).getParameters ().get (index), isOverloaded (method));
    }

    /**
     * Checks if the class of a method has another method with the same name, which a
     * call can also mean if the arguments do not have type arguments.
     */
    private boolean isOverloaded (ExecutableElement method)
    {
        for (Element member : m_elementUtils.getAllMembers ((TypeElement)method.getEnclosingElement ()))
        {
            if (member.getKind () == ElementKind.METHOD && member != method && member.getSimpleName ().equals (method.getSimpleName ()) &&
                isAmbiguous ((ExecutableElement)member, method.getParameters ()))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks if a method accepts arguments without type arguments, but may not accept them
     * with type arguments.
     */
    private boolean isAmbiguous (ExecutableElement method, List<? extends VariableElement> arguments)
    {
        List<? extends VariableElement> parameters = method.getParameters ();
        // also for a varargs method, since Java prefers a method that fits without varargs
        if (parameters.size () != arguments.size ())
        {
            return false;
        }
        boolean generic = false;
        for (int i = 0; i < parameters.size (); ++i)
        {
            TypeMirror type = arguments.get (i).asType ();
            TypeMirror argument = m_typeUtils.erasure (type);
            TypeMirror parameterType = parameters.get (i).asType ();
            TypeMirror parameter = m_typeUtils.erasure (parameterType);
            // nothing is known about a class that does not exist yet
            if (MissingTypes.isUsed (argument) || MissingTypes.isUsed (parameter))
            {
                generic = true;
                continue;
            }
            // the erasure of a type variable has only its first bound
            if (!m_typeUtils.isAssignable (argument, parameter) && !m_typeUtils.isAssignable (type, parameter))
            {
                return false;
            }
            // type arguments do not matter for a parameter without them, such as an Object
            generic |= !m_typeUtils.isSameType (parameterType, parameter);
        }
        return generic;
    }

    /**
     * Gets the compiler's syntax tree API.
     *
     * @return  the trees, or null if the compiler is not javac (Eclipse's compiler, for example).
     */
    private Trees getTrees ()
    {
        if (m_trees == null)
        {
            try
            {
                m_trees = Trees.instance (m_env);
            }
            catch (IllegalArgumentException ex)
            {
                // not javac
                return null;
            }
        }
        return m_trees;
    }

    /**
     * Gets the line number of an element in its source.
     *
     * @param   e
     *          the element.
     * @return  the line number, or 0 if it is unknown.
     */
    public long getLineNumber (Element e)
    {
        return getLineNumber (e, null);
    }

    /**
     * Gets the line number of an annotation of an element in its source.
     *
     * @param   e
     *          the element.
     * @param   mirror
     *          the annotation, which can be nested in another annotation of the element. If null,
     *          or not found, the line of the element itself.
     * @return  the line number, or 0 if it is unknown, such as for an element read from a class
     *          file.
     */
    long getLineNumber (Element e, AnnotationMirror mirror)
    {
        Trees trees = getTrees ();
        if (trees == null)
        {
            return 0;
        }
        TreePath tp = mirror == null ? trees.getPath (e) : trees.getPath (e, mirror);
        return getLineNumber (tp);
    }

    /**
     * Gets the line number of a node in the syntax tree.
     *
     * @param   tp
     *          the path to the node, or null.
     * @return  the line number, or 0 if it is unknown.
     */
    long getLineNumber (TreePath tp)
    {
        Trees trees = getTrees ();
        if (trees == null || tp == null)
        {
            return 0;
        }
        CompilationUnitTree cu = tp.getCompilationUnit ();
        long startOffset = trees.getSourcePositions ().getStartPosition (cu, tp.getLeaf ());
        if (startOffset < 0)
        {
            return 0;
        }
        return cu.getLineMap ().getLineNumber (startOffset);
    }

    /**
     * Gets the annotations of a type that a method has in its source, in source order.
     * <p>
     * The compiler packs repeated annotations into a container that it makes up, and it cannot
     * point at each of them through the container.  This finds them in the syntax tree instead.
     *
     * @param   method
     *          the method.
     * @param   className
     *          the class name of the annotation.
     * @return  the paths to the annotations, or null if they are unknown, such as when the
     *          compiler is not javac.
     */
    List<TreePath> getAnnotationPaths (ExecutableElement method, String className)
    {
        Trees trees = getTrees ();
        if (trees == null)
        {
            return null;
        }
        TreePath methodPath = trees.getPath (method);
        if (methodPath == null || !(methodPath.getLeaf () instanceof MethodTree))
        {
            return null;
        }
        TreePath modifiersPath = new TreePath (methodPath, ((MethodTree)methodPath.getLeaf ()).getModifiers ());
        List<TreePath> paths = new ArrayList<TreePath> ();
        for (AnnotationTree annotation : ((MethodTree)methodPath.getLeaf ()).getModifiers ().getAnnotations ())
        {
            TreePath path = new TreePath (modifiersPath, annotation);
            Element type = trees.getElement (new TreePath (path, annotation.getAnnotationType ()));
            if (type instanceof TypeElement && ((TypeElement)type).getQualifiedName ().contentEquals (className))
            {
                paths.add (path);
            }
        }
        return paths;
    }

    /**
     * Gets the source code of the file that declares an element, decoded with the compiler's
     * source encoding.
     *
     * @param   e
     *          the element.
     * @return  the source code, or null if it is unknown, such as for an element read from a
     *          class file.
     * @throws  IOException
     *          if the source file cannot be read.
     */
    public CharSequence getSource (Element e) throws IOException
    {
        Trees trees = getTrees ();
        if (trees == null)
        {
            return null;
        }
        TreePath tp = trees.getPath (e);
        if (tp == null)
        {
            return null;
        }
        CompilationUnitTree cu = tp.getCompilationUnit ();
        JavaFileObject src = cu.getSourceFile ();
        if (src.getKind () != JavaFileObject.Kind.SOURCE)
        {
            return null;
        }
        return src.getCharContent (true);
    }

    Document getDocument (String className)
    {
        return m_docs.get (className);
    }

    Document[] getDocuments ()
    {
        return m_docs.values ().toArray (new Document[m_docs.size ()]);
    }

    Collection<TokensDoc> getTokenEnum (String className)
    {
        return m_tokens.get (className);
    }

    /**
     * Assign tokens doc for parsers.
     */
    private void assignTokensDoc (Collection<Document> docs)
    {
        HashSet<String> usedTokenClass = new HashSet<String> ();
        for (Iterator<Document> iter = docs.iterator (); iter.hasNext ();)
        {
            Document doc = iter.next ();
            if (doc.hasTokens ())
                continue;
            // check if the user specified a token class
            String cl = ClassVisitor.getTokenClass (doc);
            if (cl != null)
            {
                Collection<TokensDoc> tokensDocs = m_tokens.get (cl);
                if (tokensDocs == null)
                {
                    String message = checkTokenClass (doc, cl);
                    if (message != null)
                    {
                        error (message, m_visitors.get (doc).getLocation ());
                        iter.remove ();
                    }
                    continue;
                }
                addTokens (doc, tokensDocs);
                usedTokenClass.add (cl);

                continue;
            }
            // now try to look for nested class
            String match = ClassVisitor.getInputClass (doc) + ".";
            for (String tokenCl : m_tokens.keySet ())
            {
                if (tokenCl.startsWith (match) && !usedTokenClass.contains (tokenCl))
                {
                    addTokens (doc, m_tokens.get (tokenCl));
                    usedTokenClass.add (tokenCl);
                    break;
                }
            }
        }
    }

    /**
     * Checks if a grammar can use a token class whose tokens are not known.  That is an enum that
     * is already compiled, since the class file does not have the CookCC annotations, or one
     * without a {@code @CookCCToken}.
     *
     * @param   doc
     *          the document.
     * @param   tokenClass
     *          the name of the token class.
     * @return  the error message, or null if the grammar can use it.
     */
    private String checkTokenClass (Document doc, String tokenClass)
    {
        TypeElement type = m_elementUtils.getTypeElement (tokenClass);
        if (type != null && type.getKind () == ElementKind.ENUM)
        {
            String advice = " not known.  It needs @CookCCToken and has to be compiled together with this class.";
            if (doc.getParser () != null)
            {
                return "The tokens of " + tokenClass + " and their precedence are" + advice;
            }
            // A lexer whose methods return the token values does not need the names.  Without
            // any token enum, the names can come from the parent class.
            if (m_tokens.isEmpty () || !m_visitors.get (doc).hasTokenNames ())
            {
                return null;
            }
            return "The tokens of " + tokenClass + " are" + advice;
        }
        return type != null && m_tokens.isEmpty () ? null : "Unable to find the token class " + tokenClass;
    }

    /**
     * Reports the token names in {@code @Lex} annotations that are not in the token enum.
     *
     * @param   docs
     *          the documents to check.  Those with an unknown token are removed, since the code
     *          generated for them would not compile.
     */
    private void checkTokens (Collection<Document> docs)
    {
        for (Iterator<Document> iter = docs.iterator (); iter.hasNext ();)
        {
            Document doc = iter.next ();
            List<TokenReference> unknown = m_visitors.get (doc).getUnknownTokens ();
            for (TokenReference reference : unknown)
            {
                error ("Unknown token " + reference.m_name + ".", reference.m_location);
            }
            if (!unknown.isEmpty ())
            {
                iter.remove ();
            }
        }
    }

    private void addDefaultCode (Collection<Document> docs)
    {
        for (Document doc : docs)
        {
            try
            {
                Map<String, Object> map = new HashMap<String, Object> ();
                StringWriter sw = new StringWriter ();
                String inputClass = ClassVisitor.getInputClass (doc);
                map.put ("child", inputClass);
                if (doc.getLexer () != null)
                    map.put ("states", doc.getLexer ().getLexerStates ());
                TemplateCoverage.process (ProcessorResources.template, map, sw);
                doc.addCode ("default", sw.toString ());
            }
            catch (Exception ex)
            {
                error (ex, m_visitors.get (doc));
            }
        }
    }

    private void addOptionMap (HashSet<String> set, OptionMap options)
    {
        for (String option : options.getAvailableOptions ())
        {
            option = option.substring (1);
            set.add (option);
        }
    }

    /**
     * We here returns all possible options CookCC supports
     *
     * @return  a set of string options CookCC supports
     */
    @Override
    public Set<String> getSupportedOptions ()
    {
        HashSet<String> set = new HashSet<String> ();
        // add the global options
        OptionMap options = Main.getOptions ();
        addOptionMap (set, options);

        // for each language, add its options
        for (String lang : Main.getLanguages ())
        {
            try
            {
                options = Main.getCodeGen (lang).getOptions ();
                addOptionMap (set, options);
            }
            catch (Exception ex)
            {
            }
        }
        return set;
    }

    @Override
    public Set<String> getSupportedAnnotationTypes ()
    {
        HashSet<String> set = new HashSet<String> ();
        set.add ("org.yuanheng.cookcc.*");
        return set;
    }

    @Override
    public SourceVersion getSupportedSourceVersion ()
    {
        return SourceVersion.latestSupported ();
    }

    @Override
    public void init (ProcessingEnvironment env)
    {
        m_env = env;
        m_typeUtils = env.getTypeUtils ();
        m_elementUtils = env.getElementUtils ();
        // m_filer = env.getFiler ();
        m_messager = env.getMessager ();

        log ("Initiating the CookCC annotation processor");

        Map<String, String> ccOptions = convertOptions (env.getOptions ());
        try
        {
            Main.parseOptions (ccOptions);
            m_javaOutput = Main.getCodeGen () instanceof JavaCodeGen;
        }
        catch (Exception ex)
        {
            // such as an invalid -A option value
            m_badOptions = true;
            String message = ex.getMessage ();
            error (message == null ? ex.toString () : message);
        }
    }

    /**
     * Checks if the output is a Java class, which calls the methods of the grammar.
     *
     * @return  false for other output, such as <code>-Alang=plain</code>.
     */
    boolean isJavaOutput ()
    {
        return m_javaOutput;
    }

    /**
     * Finds the grammar that a Java class is generated from.
     *
     * @param   outputClass
     *          the name of the generated class.
     * @return  the name of the class with the grammar.  {@code null} if there is none yet, or if
     *          the output is not Java, which does not use the name.
     */
    private String findInputClass (String outputClass)
    {
        if (!m_javaOutput)
        {
            return null;
        }
        for (Document doc : m_docs.values ())
        {
            if (outputClass.equals (ClassVisitor.getOutputClass (doc)))
            {
                return ClassVisitor.getInputClass (doc);
            }
        }
        return null;
    }

    /**
     * Checks that the class to be generated is not one that the user wrote.  The output would
     * replace its file, and the patterns and rules in it would be lost.
     *
     * @param   typeElem
     *          the grammar class.
     * @param   superClass
     *          the class that it extends, which is the one to be generated.
     * @throws  Exception
     *          if CookCC would replace it, or its source file cannot be read.
     */
    void checkSuperClass (TypeElement typeElem, TypeElement superClass) throws Exception
    {
        if (!m_javaOutput)
        {
            return;
        }
        String name = MisplacedAnnotations.find (superClass);
        if (name == null && getSource (superClass) == null)
        {
            // a class file does not have the annotations, but the source file to be replaced does
            String dir = Main.getCodeGen ().getOptions ().getArgument (OutputDirectoryOption.OPTION_OUTPUT_DIR);
            name = MisplacedAnnotations.find (new File (dir, superClass.getQualifiedName ().toString ().replace ('.', '/') + ".java"));
        }
        if (name != null)
        {
            m_misplacedAnnotations.skip (superClass);
            throw new IllegalArgumentException (typeElem + " cannot extend " + superClass + ", which has " + name + ", since CookCC would replace it with the generated class.");
        }
    }

    /**
     * Checks if CookCC reads the annotations of an enum.
     *
     * @param   typeElem
     *          the enum.
     * @return  true if its tokens are known, or if it is not known whether they are used, since the
     *          class around it has an error.
     */
    boolean isTokenEnum (TypeElement typeElem)
    {
        Element owner = typeElem.getEnclosingElement ();
        return m_tokens.containsKey (typeElem.getQualifiedName ().toString ()) ||
               owner.getAnnotation (CookCCOption.class) != null && !m_docs.containsKey (((TypeElement)owner).getQualifiedName ().toString ());
    }

    public void visit (Element elem)
    {
        if (elem.getKind () == ElementKind.ENUM)
        {
            TypeElement typeElem = (TypeElement)elem;
            String className = typeElem.getQualifiedName ().toString ();

            if (m_tokens.get (className) != null)
            {
                // already has it
                log ("Already visited enum " + typeElem + ".");
                return;
            }
            EnumVisitor enumVisitor = new EnumVisitor (this);
            enumVisitor.visit (typeElem);
            m_tokens.put (className, enumVisitor.getTokens ());
        }
        else if (elem.getKind () == ElementKind.CLASS)
        {
            TypeElement typeElem = (TypeElement)elem;
            String className = typeElem.getQualifiedName ().toString ();

            CookCCOption option = typeElem.getAnnotation (CookCCOption.class);
            if (option == null)
            {
                return;
            }

            if (m_docs.get (className) != null)
            {
                // already has it
                log ("Already visited class " + typeElem + ".");
                return;
            }

            ClassVisitor classVisitor = new ClassVisitor (this);
            try
            {
                classVisitor.visit (option, typeElem);
            }
            catch (Exception ex)
            {
                // such as a @Rule whose args do not match the method; skip the class
                String message = ex.getMessage ();
                error (message == null ? ex.toString () : message, classVisitor.getCurrentLocation ());
                return;
            }
            String other = findInputClass (ClassVisitor.getOutputClass (classVisitor.getDoc ()));
            if (other != null)
            {
                error (className + " and " + other + " cannot both extend " + ClassVisitor.getOutputClass (classVisitor.getDoc ()) +
                       ", since each of them needs a generated class of its own.", classVisitor.getLocation ());
                return;
            }
            m_docs.put (className, classVisitor.getDoc ());
            m_visitors.put (classVisitor.getDoc (), classVisitor);
        }
    }

    @Override
    public boolean process (Set<? extends TypeElement> annotations, RoundEnvironment roundEnv)
    {
        if (roundEnv.processingOver ())
        {
            // the options were set up for this thread in init ()
            Main.endRun ();
            return false;
        }
        if (m_badOptions)
        {
            // already reported; the output would not be what the user asked for
            return false;
        }
        try
        {
            // Scan CookCCToken classes
            for (Element elem : roundEnv.getElementsAnnotatedWith (CookCCToken.class))
            {
                visit (elem);
            }

            // Scan CookCCOption classes
            for (Element elem : roundEnv.getElementsAnnotatedWith (CookCCOption.class))
            {
                visit (elem);
            }

            if (!m_misplacedAnnotations.check (roundEnv))
            {
                // the output could lack a pattern or rule, so leave the old one
                return false;
            }

            // Generate only the documents found in this round.  Those from
            // earlier rounds are already generated, and generating them again
            // would write the same files once more.
            List<Document> docs = new ArrayList<Document> ();
            for (Document doc : m_docs.values ())
            {
                if (m_generated.add (doc))
                {
                    docs.add (doc);
                }
            }
            if (docs.isEmpty ())
            {
                return false;
            }

            assignTokensDoc (docs);
            checkTokens (docs);
            addDefaultCode (docs);

            // Scan TokenDoc classes
            CodeGen codeGen = Main.getCodeGen ();
            OptionMap options = codeGen.getOptions ();
            for (Document doc : docs)
            {
                final ClassVisitor visitor = m_visitors.get (doc);
                // show a warning about a rule on its annotation
                Main.setWarningHandler (new WarningHandler ()
                {
                    @Override
                    public void warn (String message, long lineNumber)
                    {
                        SourceLocation location = visitor.getLocation (lineNumber);
                        report (Diagnostic.Kind.WARNING, message, location == null ? visitor.getLocation () : location);
                    }
                });
                try
                {
                    // setup the code generators with some options that are geared toward
                    // JavaCodeGen.  Other code generators would ignore them.

                    options.addOption (ClassOption.OPTION_CLASS, ClassVisitor.getOutputClass (doc));
                    // very important, this option should be consulted from OptionMap
                    if (ClassVisitor.isPublic (doc))
                        options.addOption (JavaCodeGen.OPTION_PUBLIC);
                    else
                        options.removeOption (JavaCodeGen.OPTION_PUBLIC);
                    options.addOption (JavaCodeGen.OPTION_GENERICS);
                    options.addOption (AbstractOption.OPTION_ABSTRACT);
                    // Users of the annotation processor have cookcc-annot on their
                    // class path, so mark the output with its Generated annotation.
                    if (codeGen instanceof JavaCodeGen)
                    {
                        ((JavaCodeGen)codeGen).setGeneratedAnnotation (Generated.class.getName ());
                    }
                    codeGen.generateOutput (doc);
                }
                catch (Exception ex)
                {
                    error (ex, visitor);
                }
                finally
                {
                    Main.setWarningHandler (null);
                }
            }
            return true;
        }
        catch (Exception ex)
        {
            String message = ex.getMessage ();
            error (message == null ? ex.toString () : message);
            ex.printStackTrace ();
            return false;
        }
    }

    @Override
    public Iterable<? extends Completion> getCompletions (Element element, AnnotationMirror annotation, ExecutableElement member, String userText)
    {
        return null;
    }
}
