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
package org.yuanheng.cookcc.input.xml;

import java.text.MessageFormat;

import org.w3c.dom.Element;
import org.yuanheng.cookcc.doc.ParserDoc;
import org.yuanheng.cookcc.doc.TypeDoc;

import cookxml.core.DecodeEngine;
import cookxml.core.interfaces.Creator;
import cookxml.core.util.TextUtils;

/**
 * @author  Heng Yuan
 */
public class TypeCreator implements Creator
{
    public Object create (String parentNS, String parentTag, Element elm, Object parentObj, DecodeEngine decodeEngine) throws Exception
    {
        decodeEngine.setDoAdd (false);
        TypeDoc type = new TypeDoc ();
        Integer lineNum = (Integer)elm.getUserData ("line");
        if (lineNum != null)
        {
            type.setLineNumber (lineNum.intValue ());
        }
        String text = TextUtils.getText (elm);
        if (text != null)
        {
            type.setSymbols (text);
        }
        // a text with only commas has no symbols either
        if (type.getSymbols () == null || type.getSymbols ().length == 0)
        {
            throw new IllegalArgumentException ("<type> is empty");
        }
        return type;
    }

    public Object editFinished (String parentNS, String parentTag, Element elm, Object parentObj, Object obj, DecodeEngine decodeEngine) throws Exception
    {
        MessageFormat format = ((TypeDoc)obj).getFormat ();
        if (format == null || format.toPattern ().trim ().length () == 0)
        {
            throw new IllegalArgumentException ("<type> needs a format attribute");
        }
        ((ParserDoc)parentObj).addType ((TypeDoc)obj);
        return obj;
    }
}
