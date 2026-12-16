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
package org.yuanheng.cookcc;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * The container that the compiler uses when a method has more than one
 * {@link Rule}.
 * <p>
 * This annotation is mainly internal: javac creates it for stacked
 * {@code @Rule} annotations, and CookCC reads it.  Write several {@code @Rule}
 * on the method, or list them in {@link Rules}, instead of using this annotation
 * directly.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
@Retention (value = RetentionPolicy.SOURCE)
public @interface RuleContainer
{
    /**
     * The stacked annotations, in source order.
     *
     * @return  an array of {@link Rule}.
     */
    Rule[] value ();
}
