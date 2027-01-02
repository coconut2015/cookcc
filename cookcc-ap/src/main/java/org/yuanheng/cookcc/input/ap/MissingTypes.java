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

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.lang.model.element.Element;
import javax.lang.model.type.*;
import javax.lang.model.util.SimpleTypeVisitor8;

/**
 * Finds out if a type uses a class that does not exist, such as one that
 * another annotation processor has not written yet.
 *
 * @author  Heng Yuan
 */
class MissingTypes extends SimpleTypeVisitor8<Boolean, Void>
{
    // the type variables that were checked; a bound can have its own variable,
    // such as T extends Comparable<T>
    private final Set<Element> m_variables = new HashSet<Element> ();

    private MissingTypes ()
    {
        super (Boolean.FALSE);
    }

    /**
     * Checks if a type uses a class that does not exist.
     *
     * @param   type
     *          the type.
     * @return  true if the class of the type is missing, or one in its type
     *          arguments, its array elements, its enclosing type or its bounds.
     */
    static boolean isUsed (TypeMirror type)
    {
        return new MissingTypes ().visit (type);
    }

    @Override
    public Boolean visitError (ErrorType type, Void param)
    {
        return Boolean.TRUE;
    }

    @Override
    public Boolean visitTypeVariable (TypeVariable type, Void param)
    {
        return m_variables.add (type.asElement ()) && visit (type.getUpperBound ());
    }

    @Override
    public Boolean visitIntersection (IntersectionType type, Void param)
    {
        return isAnyUsed (type.getBounds ());
    }

    @Override
    public Boolean visitArray (ArrayType type, Void param)
    {
        return visit (type.getComponentType ());
    }

    @Override
    public Boolean visitWildcard (WildcardType type, Void param)
    {
        TypeMirror bound = type.getExtendsBound () == null ? type.getSuperBound () : type.getExtendsBound ();
        return bound != null && visit (bound);
    }

    @Override
    public Boolean visitDeclared (DeclaredType type, Void param)
    {
        return visit (type.getEnclosingType ()) || isAnyUsed (type.getTypeArguments ());
    }

    private boolean isAnyUsed (List<? extends TypeMirror> types)
    {
        for (TypeMirror type : types)
        {
            if (visit (type))
            {
                return true;
            }
        }
        return false;
    }
}
