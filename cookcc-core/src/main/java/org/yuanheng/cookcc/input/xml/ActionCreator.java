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
import org.w3c.dom.Node;
import org.yuanheng.cookcc.doc.RhsDoc;
import org.yuanheng.cookcc.doc.RuleDoc;

import cookxml.core.DecodeEngine;
import cookxml.core.interfaces.Creator;
import cookxml.core.util.TextUtils;

/**
 * @author  Heng Yuan
 */
class ActionCreator implements Creator
{
    public Object create (String parentNS, String parentTag, Element elm, Object parentObj, DecodeEngine decodeEngine) throws Exception
    {
        decodeEngine.setDoAdd (false);
        checkPlace (parentTag, elm);
        return new ActionHelper (TextUtils.getText (elm));
    }

    /**
     * Checks that an action is the only one of its &lt;rule&gt; or &lt;rhs&gt;.
     * Otherwise, all but the last action would be lost.
     */
    private void checkPlace (String parentTag, Element elm)
    {
        boolean inGrammar = "grammar".equals (parentTag);
        for (Node node = elm.getPreviousSibling (); node != null; node = node.getPreviousSibling ())
        {
            if ("action".equals (node.getNodeName ()))
            {
                throw new IllegalArgumentException ((inGrammar ? "<rhs>" : "<rule>") + " has more than one <action>");
            }
            if (inGrammar && "rhs".equals (node.getNodeName ()))
            {
                return;
            }
        }
        if (inGrammar)
        {
            throw new IllegalArgumentException ("<action> must come after an <rhs>");
        }
        if (elm.hasAttribute ("function"))
        {
            throw new IllegalArgumentException ("the function attribute is only for an <action> of a <grammar>");
        }
    }

    public Object editFinished (String parentNS, String parentTag, Element elm, Object parentObj, Object obj, DecodeEngine decodeEngine) throws Exception
    {
        ActionHelper action = (ActionHelper)obj;
        if (parentObj instanceof RuleDoc)
        {
            ((RuleDoc)parentObj).setAction (action.getText ());
        }
        else if (parentObj instanceof GrammarHelper)
        {
            RhsDoc rhs = ((GrammarHelper)parentObj).getGrammar ().getLastRhs ();
            rhs.setAction (action.getText ());
            rhs.setFunction (action.isFunction ());
        }
        return obj;
    }
}
