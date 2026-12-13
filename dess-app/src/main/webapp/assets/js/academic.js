/*
 * Academic period interactions.
 *
 * The period type fixes how many numbers the academic year can hold. A custom
 * type lets the user choose that count. The server enforces the same rule; this
 * script only rebuilds the term list and reveals the matching fields so the
 * form stays easy to use. It does nothing when the controls are absent.
 *
 * The page can be replaced without a reload after a soft form submit, so the
 * initialiser runs again on the dess:content event.
 */
(function () {
    'use strict';

    function readMap(value) {
        var map = {};

        (value || '').split(';').forEach(function (entry) {
            var index = entry.indexOf('=');

            if (index > 0) {
                map[entry.slice(0, index)] = entry.slice(index + 1);
            }
        });

        return map;
    }

    function init() {
        var type = document.querySelector('[data-period-type]');
        var term = document.querySelector('[data-period-term]');

        if (!type || !term) {
            return;
        }

        var countField = document.querySelector('[data-period-count-field]');
        var countInput = document.querySelector('[data-period-count]');
        var nameField = document.querySelector('[data-period-name-field]');
        var max = Number(type.getAttribute('data-period-max')) || 12;
        var counts = readMap(type.getAttribute('data-period-counts'));
        var labels = readMap(type.getAttribute('data-period-labels'));

        function isCustom() {
            return type.value === 'CUSTOM';
        }

        function periodCount() {
            if (isCustom()) {
                var chosen = Number(countInput && countInput.value);
                return chosen >= 1 && chosen <= max ? chosen : 2;
            }

            return counts[type.value] || term.options.length;
        }

        function labelFor(number) {
            var pattern = labels[type.value] || 'Période %s';
            return pattern.indexOf('%s') >= 0 ? pattern.replace('%s', number) : pattern;
        }

        function rebuildTerms(count) {
            var selected = Number(term.value);
            var next = selected >= 1 && selected <= count ? selected : 1;

            term.innerHTML = '';

            for (var number = 1; number <= count; number++) {
                var option = document.createElement('option');
                option.value = String(number);
                option.textContent = labelFor(number);
                term.appendChild(option);
            }

            term.value = String(next);
        }

        function sync() {
            var custom = isCustom();
            var named = custom || type.value === 'NONE';

            if (countField) {
                countField.hidden = !custom;
            }
            if (nameField) {
                nameField.hidden = !named;
            }

            var count = periodCount();
            var signature = type.value + ':' + count;

            if (term.getAttribute('data-signature') !== signature) {
                rebuildTerms(count);
                term.setAttribute('data-signature', signature);
            } else if (Number(term.value) > count) {
                term.value = String(count);
            }
        }

        type.addEventListener('change', function () {
            if (isCustom() && countInput && !countInput.value) {
                countInput.value = '2';
            }
            sync();
        });

        if (countInput) {
            countInput.addEventListener('input', function () {
                var chosen = Number(countInput.value);

                if (chosen < 1 || chosen > max) {
                    return;
                }

                sync();
            });
        }

        sync();
    }

    document.addEventListener('dess:content', init);

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init);
    } else {
        init();
    }
})();
