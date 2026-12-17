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
package org.yuanheng.cookcc.ant;

/**
 * A task that runs javac with the real CookCC annotation processor, which
 * Maven puts on the class path of the tests.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class JavacTask extends Task
{
    @Override
    protected String getCookCCPath ()
    {
        // Surefire starts the tests with a manifest-only jar, so
        // java.class.path does not have the test class path.
        return System.getProperty ("surefire.test.class.path", System.getProperty ("java.class.path"));
    }
}
