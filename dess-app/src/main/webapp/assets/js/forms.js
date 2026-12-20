/*
 * Progressive enhancement for the server-rendered forms.
 *
 * A form marked with data-soft is posted with fetch. On success or validation
 * error the server returns the normal page, and the script replaces only the
 * main content. The scroll position stays where it is and the URL keeps the
 * redirect target. Without JavaScript the same form does a normal post.
 *
 * A GET filter form marked with data-auto-filter applies itself while the
 * user searches: text fields after a short pause (450 ms), an autocomplete
 * choice or clearing at once, a select at once. The Filtrer button stays as
 * the fallback and goes through the same fetch. Only the main content is
 * swapped, the focus, the caret and the typed text are restored on the
 * fresh field, and dess:content tells the other scripts to wire the new
 * content. Without JavaScript the same form does a normal GET.
 */
(function () {
    'use strict';

    if (!window.fetch || !window.FormData || !window.URLSearchParams || !window.DOMParser) {
        return;
    }

    var main = document.getElementById('main-content');

    if (!main) {
        return;
    }

    function clearForms() {
        Array.prototype.forEach.call(document.querySelectorAll('form[data-soft]'),
            function (form) {
                form.reset();

                Array.prototype.forEach.call(form.querySelectorAll('[aria-invalid]'),
                    function (control) {
                        control.removeAttribute('aria-invalid');
                    });
            });
    }

    function navigationType() {
        if (window.performance && performance.getEntriesByType) {
            var entries = performance.getEntriesByType('navigation');
            if (entries.length && entries[0].type) {
                return entries[0].type;
            }
        }
        return '';
    }

    window.addEventListener('pageshow', function (event) {
        if (event.persisted || navigationType() === 'reload') {
            clearForms();
        }
    });

    function focusAfterSwap(ok, form) {
        if (!ok) {
            var error = main.querySelector('#validation-summary, .flash.error');
            if (error) {
                error.focus();
                return;
            }
        }

        var fresh = form && form.isConnected ? form : main.querySelector('form[data-soft]');
        var first = fresh && fresh.querySelector('input:not([type="hidden"]), select, textarea');

        if (first) {
            first.focus({ preventScroll: true });
        }
    }

    function swapPage(html, url, ok, form, keepState) {
        var doc = new DOMParser().parseFromString(html, 'text/html');
        var freshMain = doc.getElementById('main-content');

        if (!freshMain) {
            window.location.assign(url);
            return;
        }

        // Captured at swap time, not at fetch time, so characters typed
        // while the request was in flight survive the swap. Their pending
        // debounce then applies the newer text on the fresh form.
        var state = keepState ? captureState(form) : null;

        main.innerHTML = freshMain.innerHTML;
        document.title = doc.title;
        history.replaceState(null, '', url);
        document.dispatchEvent(new CustomEvent('dess:content'));
        if (state) {
            restoreState(state);
        } else {
            focusAfterSwap(ok, form);
        }
    }

    var autoTimer = null;
    var autoController = null;
    var autoSequence = 0;

    function resolveAutoForm(form) {
        if (form && form.isConnected) {
            return form;
        }
        var forms = main.querySelectorAll('form[data-auto-filter]');
        if (form) {
            var action = form.getAttribute('action') || '';
            for (var i = 0; i < forms.length; i++) {
                if ((forms[i].getAttribute('action') || '') === action) {
                    return forms[i];
                }
            }
        }
        return forms.length ? forms[0] : null;
    }

    function captureState(form) {
        var state = {
            labels: {},
            fields: [],
            active: null,
            submitButton: false,
            scrollY: window.scrollY
        };
        Array.prototype.forEach.call(main.querySelectorAll('[data-search-select]'),
            function (root) {
                var input = root.querySelector('[role="combobox"]');
                var hidden = root.querySelector('[data-search-value]');
                if (input && input.id && hidden) {
                    state.labels[input.id] = {
                        label: input.value,
                        hidden: hidden.value
                    };
                }
            });
        var scope = resolveAutoForm(form);
        if (scope) {
            Array.prototype.forEach.call(
                scope.querySelectorAll('input[name], select[name]'),
                function (field) {
                    if (field.type === 'hidden' || field.type === 'submit') {
                        return;
                    }
                    state.fields.push({
                        id: field.id || '',
                        name: field.name,
                        value: field.value
                    });
                });
        }
        var active = document.activeElement;
        if (active && main.contains(active)) {
            if (active.type === 'submit' && active.closest('form[data-auto-filter]')) {
                state.submitButton = true;
            } else if (active.id || active.name) {
                state.active = {
                    id: active.id || '',
                    name: active.name || '',
                    value: typeof active.value === 'string' ? active.value : null,
                    start: typeof active.selectionStart === 'number'
                        ? active.selectionStart : null,
                    end: typeof active.selectionEnd === 'number'
                        ? active.selectionEnd : null
                };
            }
        }
        return state;
    }

    function fieldByIdOrName(id, name) {
        if (id) {
            var byId = document.getElementById(id);
            if (byId && main.contains(byId)) {
                return byId;
            }
        }
        if (name) {
            return main.querySelector(
                'input[name="' + name.replace(/"/g, '') + '"], '
                + 'select[name="' + name.replace(/"/g, '') + '"], '
                + 'textarea[name="' + name.replace(/"/g, '') + '"]');
        }
        return null;
    }

    function restoreState(state) {
        // Some filter pages only echo the chosen id back, not its label:
        // put the label the user picked back on the fresh combobox.
        Object.keys(state.labels).forEach(function (id) {
            var input = document.getElementById(id);
            var saved = state.labels[id];
            if (!input || !main.contains(input) || input.value || !saved.label) {
                return;
            }
            var root = input.closest('[data-search-select]');
            var hidden = root && root.querySelector('[data-search-value]');
            if (hidden && hidden.value === saved.hidden && saved.hidden) {
                input.value = saved.label;
                var clear = root.querySelector('[data-search-clear]');
                if (clear) {
                    clear.hidden = false;
                }
                root.classList.add('has-selection');
            }
        });
        // Same idea for plain filter fields the page does not echo back
        // (presence search and status): never blank a value still active
        // in the URL.
        state.fields.forEach(function (saved) {
            if (!saved.value) {
                return;
            }
            var field = fieldByIdOrName(saved.id, saved.name);
            if (field && !field.value) {
                field.value = saved.value;
            }
        });
        if (typeof state.scrollY === 'number'
                && Math.abs(window.scrollY - state.scrollY) > 1) {
            window.scrollTo(0, state.scrollY);
        }
        if (state.submitButton) {
            var form = main.querySelector('form[data-auto-filter]');
            var button = form && form.querySelector('button[type="submit"]');
            if (button) {
                button.focus({ preventScroll: true });
            }
            return;
        }
        if (!state.active) {
            return;
        }
        var target = fieldByIdOrName(state.active.id, state.active.name);
        if (!target) {
            return;
        }
        var textLike = target.tagName === 'TEXTAREA'
            || target.type === 'search' || target.type === 'text'
            || target.type === 'number';
        if (textLike && state.active.value !== null
                && target.value !== state.active.value) {
            target.value = state.active.value;
        }
        target.focus({ preventScroll: true });
        if (textLike && state.active.start !== null && target.setSelectionRange) {
            try {
                target.setSelectionRange(
                    Math.min(state.active.start, target.value.length),
                    Math.min(state.active.end === null
                        ? state.active.start : state.active.end,
                        target.value.length));
            } catch (error) {
                // Number fields reject selection ranges in some browsers.
            }
        }
    }

    function applyAutoFilter(form, fallback) {
        var resolved = resolveAutoForm(form);
        if (!resolved) {
            return;
        }
        if (autoTimer) {
            clearTimeout(autoTimer);
            autoTimer = null;
        }
        var url = new URL(resolved.getAttribute('action')
            || window.location.href, window.location.href);
        url.search = new URLSearchParams(new FormData(resolved)).toString();
        var sequence = ++autoSequence;
        if (autoController) {
            autoController.abort();
        }
        autoController = window.AbortController ? new AbortController() : null;
        resolved.setAttribute('aria-busy', 'true');
        fetch(url.toString(), {
            method: 'GET',
            credentials: 'same-origin',
            headers: {
                'X-Requested-With': 'XMLHttpRequest',
                'Accept': 'text/html'
            },
            signal: autoController ? autoController.signal : undefined
        }).then(function (response) {
            if (sequence !== autoSequence) {
                return null;
            }
            if (!response.ok) {
                throw new Error('filter failed: ' + response.status);
            }
            return response.text().then(function (html) {
                if (sequence === autoSequence) {
                    swapPage(html, response.url || url.toString(),
                        true, resolved, true);
                }
            });
        }).catch(function (error) {
            if ((error && error.name === 'AbortError')
                    || sequence !== autoSequence) {
                return;
            }
            if (resolved.isConnected) {
                resolved.removeAttribute('aria-busy');
                // An explicit Filtrer click still works the plain way if
                // the fetch route is broken. Auto applies stay quiet.
                if (fallback) {
                    resolved.submit();
                }
            }
        }).finally(function () {
            if (sequence === autoSequence) {
                autoController = null;
                var fresh = resolveAutoForm(resolved);
                if (fresh) {
                    fresh.removeAttribute('aria-busy');
                }
            }
        });
    }

    function scheduleAutoFilter(form) {
        if (autoTimer) {
            clearTimeout(autoTimer);
        }
        autoTimer = setTimeout(function () {
            autoTimer = null;
            applyAutoFilter(form, false);
        }, 450);
    }

    document.addEventListener('input', function (event) {
        var target = event.target;
        if (!target || !target.closest) {
            return;
        }
        var form = target.closest('form[data-auto-filter]');
        if (!form || !target.name) {
            return;
        }
        // The autocomplete combobox has no name and applies on choice, not
        // while typing: only plain text, search and number filters wait
        // for the pause in typing.
        if (target.type === 'search' || target.type === 'text'
                || target.type === 'number') {
            scheduleAutoFilter(form);
        }
    });

    document.addEventListener('change', function (event) {
        var target = event.target;
        if (!target || target.tagName !== 'SELECT' || !target.closest) {
            return;
        }
        var form = target.closest('form[data-auto-filter]');
        if (form) {
            applyAutoFilter(form, false);
        }
    });

    document.addEventListener('dess:search-select-change', function (event) {
        var target = event.target;
        if (!target || !target.closest) {
            return;
        }
        var form = target.closest('form[data-auto-filter]');
        if (form) {
            applyAutoFilter(form, false);
        }
    });

    document.addEventListener('submit', function (event) {
        var form = event.target;
        if (!(form instanceof HTMLFormElement)
                || !form.hasAttribute('data-auto-filter')
                || event.defaultPrevented
                || (form.getAttribute('method') || 'get').toLowerCase() !== 'get') {
            return;
        }
        event.preventDefault();
        applyAutoFilter(form, true);
    });

    document.addEventListener('submit', function (event) {
        var form = event.target;

        if (!(form instanceof HTMLFormElement) || !form.hasAttribute('data-soft')
                || event.defaultPrevented || form.dataset.submitting === 'true'
                || (form.getAttribute('method') || '').toLowerCase() !== 'post') {
            return;
        }

        event.preventDefault();
        form.dataset.submitting = 'true';
        form.setAttribute('aria-busy', 'true');

        var buttons = form.querySelectorAll('button[type="submit"]');
        Array.prototype.forEach.call(buttons, function (button) {
            button.disabled = true;
        });

        // form.action is shadowed by a field named "action" (every form has one).
        var action = form.getAttribute('action') || window.location.href;

        // FormData always encodes as multipart, and the CSRF filter reads the
        // token as a normal request parameter. Send urlencoded like a plain
        // browser form post.
        var body = new URLSearchParams(new FormData(form));

        fetch(action, {
            method: 'POST',
            body: body,
            credentials: 'same-origin',
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
                'X-Requested-With': 'XMLHttpRequest',
                'Accept': 'text/html'
            }
        }).then(function (response) {
            return response.text().then(function (html) {
                swapPage(html, response.url || window.location.href,
                        response.ok, form);
            });
        }).catch(function () {
            form.dataset.submitting = 'false';
            form.removeAttribute('aria-busy');
            Array.prototype.forEach.call(buttons, function (button) {
                button.disabled = false;
            });
            form.submit();
        });
    });
})();
