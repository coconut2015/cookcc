/*
 * Copyright (c) 2027, Heng Yuan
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
import java.lang.annotation.Annotation;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.TypeElement;

import org.yuanheng.cookcc.*;

/**
 * Finds the annotations in places where CookCC does not read them, such as on a method of a class
 * that is not a grammar.  Without an error, a pattern or rule would just be missing from the
 * generated class.
 *
 * @author  Heng Yuan
 * @since   1.0
 */
class MisplacedAnnotations
{
    /** the annotations of methods, and the names that the user gave them */
    private final static Map<Class<? extends Annotation>, String> s_names = new LinkedHashMap<Class<? extends Annotation>, String> ();

    /** the annotations of a token enum and its constants */
    private final static Map<Class<? extends Annotation>, String> s_tokenNames = new LinkedHashMap<Class<? extends Annotation>, String> ();

    static
    {
        s_names.put (Lex.class, "@Lex");
        s_names.put (LexContainer.class, "@Lex");
        s_names.put (Lexs.class, "@Lexs");
        s_names.put (Rule.class, "@Rule");
        s_names.put (RuleContainer.class, "@Rule");
        s_names.put (Rules.class, "@Rules");
        s_names.put (Shortcut.class, "@Shortcut");
        s_names.put (Shortcuts.class, "@Shortcuts");
        s_names.put (Ignore.class, "@Ignore");
        s_tokenNames.put (CookCCToken.class, "@CookCCToken");
        s_tokenNames.put (TokenGroup.class, "@TokenGroup");
        s_tokenNames.put (TokenName.class, "@TokenName");
    }

    /** comments, strings and characters, without a repeated group that could overflow the stack */
    private final static Pattern s_text =
        Pattern.compile ("/\\*(?s:.*?)\\*/|//.*|\"\"\"(?s:.*?)\"\"\"|\".*?(?<!\\\\)(?:\\\\\\\\)*+\"|'.*?(?<!\\\\)(?:\\\\\\\\)*+'");
    private final static Pattern s_annotation =
        Pattern.compile ("@\\s*(?:org\\s*\\.\\s*yuanheng\\s*\\.\\s*cookcc\\s*\\.\\s*)?(CookCC(?:Option|Token)|Lex(?:s|Container)?|Rule(?:s|Container)?|Shortcuts?|Ignore|Token(?:Group|Name))\\b");

    private final CookCCProcessor m_parent;
    /** the classes that already have an error */
    private final Set<Element> m_classes = new HashSet<Element> ();
    /** the classes that have an error from elsewhere */
    private final Set<Element> m_skipped = new HashSet<Element> ();
    private boolean m_found;

    MisplacedAnnotations (CookCCProcessor parent)
    {
        m_parent = parent;
    }

    /**
     * Finds an annotation of CookCC on an element or in it, such as on a method of a class or in
     * a nested class.
     *
     * @param   elem
     *          the element.
     * @return  the name of the annotation, such as <code>@Lex</code>, or null if there is none.
     */
    static String find (Element elem)
    {
        if (elem.getAnnotation (CookCCOption.class) != null)
        {
            return "@CookCCOption";
        }
        for (Map<Class<? extends Annotation>, String> names : Arrays.asList (s_names, s_tokenNames))
        {
            for (Map.Entry<Class<? extends Annotation>, String> entry : names.entrySet ())
            {
                if (elem.getAnnotation (entry.getKey ()) != null)
                {
                    return entry.getValue ();
                }
            }
        }
        for (Element child : elem.getEnclosedElements ())
        {
            String name = find (child);
            if (name != null)
            {
                return name;
            }
        }
        return null;
    }

    /**
     * Finds an annotation of CookCC in a source file.
     *
     * @param   file
     *          the source file.
     * @return  the name of the annotation, such as <code>@Lex</code>, or null if there is none or
     *          the file does not exist.
     * @throws  IOException
     *          if the file cannot be read.
     */
    static String find (File file) throws IOException
    {
        if (!file.isFile ())
        {
            return null;
        }
        // the names are ASCII, so the encoding of the file does not matter
        String source = new String (Files.readAllBytes (file.toPath ()), StandardCharsets.ISO_8859_1);
        Matcher matcher = s_annotation.matcher (s_text.matcher (source).replaceAll (" "));
        return matcher.find () ? "@" + matcher.group (1) : null;
    }

    /**
     * Leaves out the errors for a class that already has another one, and for the classes in it.
     *
     * @param   typeElem
     *          the class.
     */
    void skip (TypeElement typeElem)
    {
        m_skipped.add (typeElem);
    }

    private boolean isSkipped (Element elem)
    {
        for (Element owner = elem; owner != null; owner = owner.getEnclosingElement ())
        {
            if (m_skipped.contains (owner))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Reports the misplaced annotations of the classes in a round.
     *
     * @param   roundEnv
     *          the round.
     * @return  true if there are none.
     */
    boolean check (RoundEnvironment roundEnv)
    {
        m_found = false;
        for (Element elem : roundEnv.getElementsAnnotatedWith (CookCCOption.class))
        {
            if (elem.getKind () != ElementKind.CLASS)
            {
                error (elem, CookCCOption.class, "@CookCCOption must be on a class.");
            }
        }
        for (Map.Entry<Class<? extends Annotation>, String> entry : s_tokenNames.entrySet ())
        {
            boolean isEnum = entry.getKey () == CookCCToken.class;
            for (Element elem : roundEnv.getElementsAnnotatedWith (entry.getKey ()))
            {
                if (elem.getKind () != (isEnum ? ElementKind.ENUM : ElementKind.ENUM_CONSTANT))
                {
                    error (elem, entry.getKey (), entry.getValue () + (isEnum ? " must be on an enum." : " must be on an enum constant."));
                }
                else if (!isEnum && !m_parent.isTokenEnum ((TypeElement)elem.getEnclosingElement ()) && m_classes.add (elem.getEnclosingElement ()))
                {
                    error (elem, entry.getKey (), entry.getValue () + " has no effect, since " + elem.getEnclosingElement () + " does not have @CookCCToken.");
                }
            }
        }
        for (Map.Entry<Class<? extends Annotation>, String> entry : s_names.entrySet ())
        {
            for (Element elem : roundEnv.getElementsAnnotatedWith (entry.getKey ()))
            {
                check (elem, entry.getKey (), entry.getValue ());
            }
        }
        return !m_found;
    }

    private void check (Element elem, Class<? extends Annotation> annotation, String name)
    {
        if (elem.getKind () != ElementKind.METHOD)
        {
            error (elem, annotation, name + " must be on a method.");
            return;
        }
        Element owner = elem.getEnclosingElement ();
        // one error is enough for a class with many patterns and rules
        if (owner.getAnnotation (CookCCOption.class) == null && !isSkipped (owner) && m_classes.add (owner))
        {
            error (elem, annotation, name + " has no effect, since " + owner + " does not have @CookCCOption.  CookCC reads only the methods of a class that has it.");
        }
    }

    private void error (Element elem, Class<? extends Annotation> annotation, String message)
    {
        m_found = true;
        m_parent.error (message, new SourceLocation (elem, ClassVisitor.getAnnotationMirror (elem, annotation.getName ())));
    }
}
