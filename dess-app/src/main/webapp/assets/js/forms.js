/*
 * Progressive enhancement for the server-rendered forms.
 *
 * A form marked with data-soft is posted with fetch. On success or validation
 * error the server returns the normal page, and the script replaces only the
 * main content. The scroll position stays where it is and the URL keeps the
 * redirect target. Without JavaScript the same form does a normal post.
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

    function swapPage(html, url, ok, form) {
        var doc = new DOMParser().parseFromString(html, 'text/html');
        var freshMain = doc.getElementById('main-content');

        if (!freshMain) {
            window.location.assign(url);
            return;
        }

        main.innerHTML = freshMain.innerHTML;
        document.title = doc.title;
        history.replaceState(null, '', url);
        focusAfterSwap(ok, form);
        document.dispatchEvent(new CustomEvent('dess:content'));
    }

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
