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
import java.util.List;
import java.util.TreeSet;

/**
 * The coverage of one template.
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class TemplateInfo
{
    final String name;
    int[] markers = new int[0];
    final TreeSet<Integer> generated = new TreeSet<Integer> ();
    final TreeSet<Integer> withCode = new TreeSet<Integer> ();
    final TreeSet<Integer> executed = new TreeSet<Integer> ();
    int runs;
    int mappedFiles;
    List<String> source;
    String path;

    TemplateInfo (String name)
    {
        this.name = name;
    }
}
