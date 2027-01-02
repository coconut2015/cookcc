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

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.TypeKind;

import com.sun.source.tree.*;
import com.sun.source.util.TreePath;
import com.sun.source.util.Trees;

/**
 * Writes the name of a parameter type for a cast in the generated code from the
 * source of the method.
 * <p>
 * It is for classes that do not exist yet.  The compiler does not know their
 * packages, and has no name at all for one with type arguments.
 * <p>
 * The name is the erasure, without type arguments.  A cast does not need them, and
 * they can have types that the generated class cannot name, such as type variables.
 *
 * @author  Heng Yuan
 */
class SourceTypeNames
{
    private final Trees m_trees;
    private final TreePath m_method;
    /** the type variables whose bounds were used; one can have itself as the bound by mistake */
    private final Set<TypeParameterTree> m_variables = new HashSet<TypeParameterTree> ();
    /** the type has a node that is not handled */
    private boolean m_unknown;

    /**
     * @param   trees
     *          the compiler's syntax tree API.
     * @param   method
     *          the path to the method.
     */
    SourceTypeNames (Trees trees, TreePath method)
    {
        m_trees = trees;
        m_method = method;
    }

    /**
     * Gets the type of a parameter.
     *
     * @param   parameter
     *          the parameter.
     * @return  the name of its type, or null if it is unknown.
     */
    String get (VariableTree parameter)
    {
        String name = getName (new TreePath (m_method, parameter), parameter.getType (), false);
        return m_unknown ? null : name;
    }

    /**
     * Gets the name of a type.
     *
     * @param   parent
     *          the path to the parent of the type.
     * @param   tree
     *          the type.
     * @param   isPrefix
     *          true for the part before a dot, which can also be a package.
     * @return  the name.
     */
    private String getName (TreePath parent, Tree tree, boolean isPrefix)
    {
        TreePath path = new TreePath (parent, tree);
        if (tree instanceof IdentifierTree)
        {
            return getSimpleName (path, ((IdentifierTree)tree).getName ().toString (), isPrefix);
        }
        if (tree instanceof MemberSelectTree)
        {
            Tree expression = ((MemberSelectTree)tree).getExpression ();
            // The first part of a package can have the name of a static import, which is not meant
            // here.  A nested class keeps the class before it, since it can be an inherited one
            // whose own outer class is not accessible.
            String name = getExistingName (path);
            if (name != null && getExistingName (new TreePath (path, expression)) == null)
            {
                return name;
            }
            String outer = getName (path, expression, true);
            return outer + "." + ((MemberSelectTree)tree).getIdentifier ();
        }
        if (tree instanceof ParameterizedTypeTree)
        {
            return getName (path, ((ParameterizedTypeTree)tree).getType (), isPrefix);
        }
        if (tree instanceof ArrayTypeTree)
        {
            String name = getName (path, ((ArrayTypeTree)tree).getType (), false);
            if (name.indexOf ('&') > 0)
            {
                // Java has no cast to an array with several element types
                m_unknown = true;
            }
            return name + "[]";
        }
        Tree type = getUnderlyingType (tree);
        if (type != null)
        {
            return getName (path, type, isPrefix);
        }
        m_unknown = true;
        return "";
    }

    /**
     * Gets a type without its annotations, such as <code>nodes.@Nullable Node</code>.
     * It uses reflection, since the Trees API that CookCC is compiled against
     * predates these annotations.
     *
     * @return  null if the type has no annotations.
     */
    private static Tree getUnderlyingType (Tree tree)
    {
        try
        {
            Class<?> cl = Class.forName ("com.sun.source.tree.AnnotatedTypeTree", false, Tree.class.getClassLoader ());
            return cl.isInstance (tree) ? (Tree)cl.getMethod ("getUnderlyingType").invoke (tree) : null;
        }
        catch (Exception ex)
        {
            return null;
        }
    }

    /**
     * Gets the full name of a class that exists.
     *
     * @return  null if the class does not exist yet, or if it is not a class.
     */
    private String getExistingName (TreePath path)
    {
        Element element = m_trees.getElement (path);
        if (element instanceof TypeElement && element.asType ().getKind () != TypeKind.ERROR)
        {
            return ((TypeElement)element).getQualifiedName ().toString ();
        }
        return null;
    }

    private String getSimpleName (TreePath path, String name, boolean isPrefix)
    {
        Element element = m_trees.getElement (path);
        if (element != null && element.getKind () == ElementKind.TYPE_PARAMETER)
        {
            return getBound (path, name);
        }
        String existing = getExistingName (path);
        if (existing != null)
        {
            return existing;
        }
        CompilationUnitTree unit = path.getCompilationUnit ();
        for (ImportTree tree : unit.getImports ())
        {
            String imported = tree.getQualifiedIdentifier ().toString ();
            if (imported.endsWith ("." + name) && (!tree.isStatic () || isOwnerMissing (unit, tree)))
            {
                return imported;
            }
        }
        if (isPrefix || unit.getPackageName () == null)
        {
            // the first part of a full name, or a class without a package
            return name;
        }
        // The generated class imports some classes, such as java.util.Stack, so the simple
        // name of a class of the same package is not enough.
        return unit.getPackageName () + "." + name;
    }

    /**
     * Checks if the class of a static import does not exist yet.  If it exists, the import is not
     * for a missing type, but for a field or method with the same name.
     */
    private boolean isOwnerMissing (CompilationUnitTree unit, ImportTree tree)
    {
        TreePath path = new TreePath (new TreePath (new TreePath (unit), tree), tree.getQualifiedIdentifier ());
        Element owner = m_trees.getElement (new TreePath (path, ((MemberSelectTree)tree.getQualifiedIdentifier ()).getExpression ()));
        return !(owner instanceof TypeElement) || owner.asType ().getKind () == TypeKind.ERROR;
    }

    /**
     * Gets the erasure of a type variable.
     *
     * @param   use
     *          the path to the place where it is used, whose closest declaration counts.
     * @param   name
     *          the name of the variable.
     * @return  its bounds.
     */
    private String getBound (TreePath use, String name)
    {
        for (TreePath path = use; path != null; path = path.getParentPath ())
        {
            for (TypeParameterTree parameter : getTypeParameters (path.getLeaf ()))
            {
                if (parameter.getName ().contentEquals (name) && m_variables.add (parameter))
                {
                    return getBounds (new TreePath (path, parameter), parameter.getBounds ());
                }
            }
        }
        m_unknown = true;
        return "";
    }

    private static List<? extends TypeParameterTree> getTypeParameters (Tree tree)
    {
        if (tree instanceof MethodTree)
        {
            return ((MethodTree)tree).getTypeParameters ();
        }
        return tree instanceof ClassTree ? ((ClassTree)tree).getTypeParameters () : Collections.<TypeParameterTree>emptyList ();
    }

    private String getBounds (TreePath path, List<? extends Tree> bounds)
    {
        StringBuilder buffer = new StringBuilder ();
        for (Tree bound : bounds)
        {
            buffer.append (buffer.length () == 0 ? "" : " & ").append (getName (path, bound, false));
        }
        return buffer.length () == 0 ? "java.lang.Object" : buffer.toString ();
    }
}
