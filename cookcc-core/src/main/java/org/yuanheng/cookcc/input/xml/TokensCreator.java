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

import org.w3c.dom.Element;
import org.yuanheng.cookcc.doc.Document;
import org.yuanheng.cookcc.doc.TokensDoc;

import cookxml.core.DecodeEngine;
import cookxml.core.interfaces.Creator;
import cookxml.core.util.TextUtils;

/**
 * @author  Heng Yuan
 */
public class TokensCreator implements Creator
{
    public Object create (String parentNS, String parentTag, Element elm, Object parentObj, DecodeEngine decodeEngine) throws Exception
    {
        decodeEngine.setDoAdd (false);
        TokensDoc tokens = new TokensDoc ();
        String text = TextUtils.getText (elm);
        if (text != null)
        {
            tokens.setTokens (text);
        }
        // a text with only commas has no tokens either
        if (tokens.getTokens () == null || tokens.getTokens ().length == 0)
        {
            throw new IllegalArgumentException ("<tokens> is empty");
        }
        Integer lineNum = (Integer)elm.getUserData ("line");
        if (lineNum != null)
            tokens.setLineNumber (lineNum.intValue ());
        return tokens;
    }

    public Object editFinished (String parentNS, String parentTag, Element elm, Object parentObj, Object obj, DecodeEngine decodeEngine) throws Exception
    {
        ((Document)parentObj).addTokens ((TokensDoc)obj);
        return obj;
    }
}
