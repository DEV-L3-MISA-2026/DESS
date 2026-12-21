/*
 * Security page interactions: copy an invitation link.
 *
 * The page works without this file: the link is a readable input, and the
 * revoke form still posts with the shared data-confirm guard in shell.js.
 * This script only adds the clipboard shortcut and its feedback message.
 */
(function () {
    'use strict';

    var i18n = document.getElementById('security-i18n');

    function message(name, fallback) {
        return i18n && i18n.getAttribute('data-' + name) || fallback;
    }

    function feedbackFor(button) {
        var control = button.closest('.copy-control');
        return control ? control.querySelector('.copy-feedback') : null;
    }

    function legacyCopy(text) {
        var area = document.createElement('textarea');
        area.value = text;
        area.setAttribute('readonly', '');
        area.style.position = 'fixed';
        area.style.top = '-1000px';
        document.body.appendChild(area);
        area.select();

        var copied = false;
        try {
            copied = document.execCommand('copy');
        } catch (error) {
            copied = false;
        }

        area.remove();
        return copied;
    }

    function copyText(text) {
        if (navigator.clipboard && window.isSecureContext) {
            return navigator.clipboard.writeText(text).then(function () {
                return true;
            }).catch(function () {
                return legacyCopy(text);
            });
        }

        return Promise.resolve(legacyCopy(text));
    }

    function announce(button, message) {
        var feedback = feedbackFor(button);

        if (feedback) {
            feedback.textContent = message;
        }
    }

    document.querySelectorAll('[data-copy-target], [data-copy-text]').forEach(function (button) {
        button.addEventListener('click', function () {
            var targetId = button.getAttribute('data-copy-target');
            var target = targetId ? document.getElementById(targetId) : null;
            var text = target ? target.value : button.getAttribute('data-copy-text');

            if (!text) {
                announce(button, message('nothing-to-copy', 'Nothing to copy.'));
                return;
            }

            copyText(text).then(function (copied) {
                announce(button, copied
                    ? message('copied', 'Copied.')
                    : message('copy-failed', 'Copy failed. Select the link and copy it.'));
            });
        });
    });

    document.querySelectorAll('.security-permission-modes').forEach(function (modeGroup) {
        var fieldset = modeGroup.closest('fieldset');
        if (!fieldset) {
            return;
        }

        var drawer = fieldset.querySelector('[data-permissions-drawer]');
        var checkboxes = fieldset.querySelectorAll('input[name="permission"]');

        function syncPermissions() {
            var custom = modeGroup.querySelector('input[value="custom"]');
            var enabled = custom && custom.checked;
            if (drawer) {
                drawer.hidden = !enabled;
            }
            checkboxes.forEach(function (checkbox) {
                checkbox.disabled = !enabled;
                if (!enabled) {
                    checkbox.checked = false;
                }
            });
        }

        modeGroup.querySelectorAll('input[name="permissionMode"]').forEach(function (radio) {
            radio.addEventListener('change', syncPermissions);
        });
        syncPermissions();
    });
})();
