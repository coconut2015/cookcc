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

import java.util.List;

import javax.lang.model.element.TypeElement;
import javax.lang.model.type.*;
import javax.lang.model.util.SimpleTypeVisitor8;

/**
 * Writes the name of a type for a cast in the generated code.
 * <p>
 * <code>TypeMirror.toString ()</code> is not used for it, since its result has
 * the annotations of the type, such as <code>@Nullable</code>.  They are in a
 * form that the compiler does not accept before a qualified name, or, on Java 8,
 * anywhere.
 *
 * @author  Heng Yuan
 */
class TypeNames extends SimpleTypeVisitor8<String, Void>
{
    private TypeNames ()
    {
    }

    /**
     * Gets the name of a type without its annotations.
     *
     * @param   type
     *          the type.
     * @return  the name, such as <code>java.util.List&lt;java.lang.String&gt;</code>.
     */
    static String get (TypeMirror type)
    {
        return new TypeNames ().visit (type);
    }

    @Override
    protected String defaultAction (TypeMirror type, Void param)
    {
        return type.toString ();
    }

    @Override
    public String visitPrimitive (PrimitiveType type, Void param)
    {
        // not toLowerCase (), which depends on the language of the system
        switch (type.getKind ())
        {
            case BOOLEAN:
                return "boolean";
            case BYTE:
                return "byte";
            case SHORT:
                return "short";
            case INT:
                return "int";
            case LONG:
                return "long";
            case CHAR:
                return "char";
            case FLOAT:
                return "float";
            default:
                return "double";
        }
    }

    @Override
    public String visitArray (ArrayType type, Void param)
    {
        return visit (type.getComponentType ()) + "[]";
    }

    @Override
    public String visitTypeVariable (TypeVariable type, Void param)
    {
        return type.asElement ().getSimpleName ().toString ();
    }

    @Override
    public String visitWildcard (WildcardType type, Void param)
    {
        if (type.getExtendsBound () != null)
        {
            return "? extends " + visit (type.getExtendsBound ());
        }
        if (type.getSuperBound () != null)
        {
            return "? super " + visit (type.getSuperBound ());
        }
        return "?";
    }

    @Override
    public String visitDeclared (DeclaredType type, Void param)
    {
        TypeElement element = (TypeElement)type.asElement ();
        String name = element.getQualifiedName ().toString ();
        if (type.getEnclosingType ().getKind () == TypeKind.DECLARED)
        {
            // an inner class, whose outer class can have type arguments
            name = visit (type.getEnclosingType ()) + "." + element.getSimpleName ();
        }
        return name + getArguments (type.getTypeArguments ());
    }

    @Override
    public String visitError (ErrorType type, Void param)
    {
        // a class that does not exist yet, which can be written by another
        // annotation processor
        return visitDeclared (type, param);
    }

    private String getArguments (List<? extends TypeMirror> types)
    {
        if (types.isEmpty ())
        {
            return "";
        }
        StringBuilder buffer = new StringBuilder ("<");
        for (TypeMirror type : types)
        {
            buffer.append (buffer.length () == 1 ? "" : ",").append (visit (type));
        }
        return buffer.append (">").toString ();
    }
}
