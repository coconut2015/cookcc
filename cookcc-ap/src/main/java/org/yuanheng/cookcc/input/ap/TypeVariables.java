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
package org.yuanheng.cookcc.input.ap;

import java.util.List;

import javax.lang.model.type.*;
import javax.lang.model.util.SimpleTypeVisitor8;

/**
 * Finds out if a type uses a type variable, such as <code>T</code> in
 * <code>java.util.List&lt;T&gt;</code>.
 *
 * @author  Heng Yuan
 */
class TypeVariables extends SimpleTypeVisitor8<Boolean, Void>
{
    private TypeVariables ()
    {
        super (Boolean.FALSE);
    }

    /**
     * Checks if a type uses a type variable.
     *
     * @param   type
     *          the type.
     * @return  true if the type is a type variable, or has one in its type
     *          arguments, its array elements or its enclosing type.
     */
    static boolean isUsed (TypeMirror type)
    {
        return new TypeVariables ().visit (type);
    }

    @Override
    public Boolean visitTypeVariable (TypeVariable type, Void param)
    {
        return Boolean.TRUE;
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
