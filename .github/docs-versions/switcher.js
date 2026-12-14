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

/*
 * Version menu and "unreleased" banner for the CookCC documentation.
 *
 * COOKCC_DOC_VERSIONS (from versions.js) lists the versions; the first one is
 * the default, at the site root.  Switching versions keeps the current page
 * when the other version has it, and goes to that version's start page if not.
 */
(function () {
  'use strict';

  var versions = window.COOKCC_DOC_VERSIONS;
  var script = document.querySelector('script[src$="_version/switcher.js"]');
  if (!versions || !script) {
    return;
  }
  var root = script.src.replace(/_version\/switcher\.js.*$/, '');

  // Finds the version that the current page belongs to, and the page's path
  // within that version.
  var here = window.location.href.split('#')[0].split('?')[0];
  var rest = here.indexOf(root) === 0 ? here.substring(root.length) : '';
  var current = versions[0];
  for (var i = 1; i < versions.length; ++i) {
    if (rest.indexOf(versions[i].path) === 0) {
      current = versions[i];
    }
  }
  var page = rest.substring(current.path.length);

  function urlOf(version) {
    return root + version.path + page + window.location.hash;
  }

  function go(version) {
    var target = urlOf(version);
    var fallback = root + version.path;
    if (!window.fetch) {
      window.location.href = target;
      return;
    }
    fetch(target, { method: 'HEAD' }).then(function (response) {
      window.location.href = response.ok ? target : fallback;
    }, function () {
      window.location.href = fallback;
    });
  }

  function labelOf(version) {
    return version.label + (version.dev ? ' (unreleased)' : '');
  }

  // The version menu: in the sidebar of the Read the Docs theme, or in the
  // corner of the page for other themes.
  var menu = document.createElement('div');
  menu.className = 'cookcc-version-menu';
  var title = document.createElement('label');
  title.textContent = 'Version ';
  var select = document.createElement('select');
  select.setAttribute('aria-label', 'Documentation version');
  versions.forEach(function (version, index) {
    var option = document.createElement('option');
    option.value = String(index);
    option.textContent = labelOf(version);
    option.selected = version === current;
    select.appendChild(option);
  });
  select.addEventListener('change', function () {
    go(versions[Number(select.value)]);
  });
  title.appendChild(select);
  menu.appendChild(title);

  var sidebar = document.querySelector('.wy-side-nav-search');
  if (sidebar) {
    sidebar.appendChild(menu);
  } else {
    menu.className += ' cookcc-version-menu-floating';
    document.body.appendChild(menu);
  }

  // The banner on the pages of unreleased versions.
  if (current.dev) {
    var released = versions[0];
    var banner = document.createElement('div');
    banner.className = 'cookcc-version-banner';
    banner.setAttribute('role', 'note');
    banner.appendChild(document.createTextNode(
        'This is the documentation for CookCC ' + current.label +
        ', which is not released yet. '));
    var link = document.createElement('a');
    link.href = root + released.path;
    link.textContent = 'Read the documentation for the released version, ' +
        released.label + '.';
    link.addEventListener('click', function (event) {
      event.preventDefault();
      go(released);
    });
    banner.appendChild(link);
    var content = document.querySelector('.wy-nav-content') || document.body;
    content.insertBefore(banner, content.firstChild);
  }
})();
