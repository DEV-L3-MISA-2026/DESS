/* Shared session date/time picker for admin creation and professor
   request. Date first, independent start/end hour and minute selects.
   Invalid options disappear via DessTimeRange. The official duration
   only proposes the initial end and follows start changes until the
   end is changed by hand. Hidden startsAt/endsAt drive the shared
   server-paginated room availability fetch. */
(function () {
    "use strict";
    document.querySelectorAll("[data-session-date-time]").forEach(function (root) {
        var form = root.closest("form");
        var picker = root.querySelector("[data-date-picker]");
        if (!form || !picker) { return; }
        picker.hidden = false;
        var dateText = picker.querySelector("#slotDateText");
        var openButton = picker.querySelector("[data-open-calendar]");
        var clearButton = picker.querySelector("[data-clear-date]");
        var popup = picker.querySelector("#slotCalendar");
        var monthLabel = picker.querySelector("[data-month-label]");
        var grid = picker.querySelector("[data-cal-grid]");
        var prevButton = picker.querySelector("[data-prev-month]");
        var nextButton = picker.querySelector("[data-next-month]");
        var startsAt = root.querySelector("#slotStartsAt");
        var endsAt = root.querySelector("#slotEndsAt");
        var endManualInput = root.querySelector("#slotEndManual");
        var endManual = !!endManualInput && endManualInput.value === "1";
        var startHour = root.querySelector("[data-start-hour]");
        var startMinute = root.querySelector("[data-start-minute]");
        var endHour = root.querySelector("[data-end-hour]");
        var endMinute = root.querySelector("[data-end-minute]");
        var lang = document.documentElement.lang || "fr";
        var todayParts = new Intl.DateTimeFormat("en-CA", {
            timeZone: "Indian/Antananarivo", year: "numeric", month: "2-digit", day: "2-digit"
        }).format(new Date()).split("-");
        var todayY = +todayParts[0], todayM = +todayParts[1] - 1, todayD = +todayParts[2];
        var viewY = todayY, viewM = todayM, selected = null, syncing = false;
        function pad(v) { return (v < 10 ? "0" : "") + v; }
        function isoDay(y, m, d) { return y + "-" + pad(m + 1) + "-" + pad(d); }
        function parseMoment(text) {
            var match = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})/.exec(text || "");
            return match ? {date: match[1] + "-" + match[2] + "-" + match[3],
                hour: match[4], minute: match[5]} : null;
        }
        function setSelect(select, value) {
            for (var i = 0; i < select.options.length; i++) {
                if (select.options[i].value === value) { select.selectedIndex = i; return; }
            }
        }
        function syncHidden(notify) {
            syncing = true;
            if (!selected) { startsAt.value = ""; endsAt.value = ""; }
            else {
                startsAt.value = selected + "T" + startHour.value + ":" + startMinute.value;
                endsAt.value = selected + "T" + endHour.value + ":" + endMinute.value;
            }
            if (notify !== false) {
                startsAt.dispatchEvent(new Event("change", {bubbles: true}));
                endsAt.dispatchEvent(new Event("change", {bubbles: true}));
            }
            syncing = false;
        }
        function fullDateLabel(iso) {
            var p = iso.split("-");
            return new Intl.DateTimeFormat(lang, {weekday: "long", day: "numeric",
                month: "long", year: "numeric", timeZone: "UTC"})
                .format(new Date(Date.UTC(+p[0], +p[1] - 1, +p[2])));
        }
        function refreshText() {
            dateText.value = selected ? fullDateLabel(selected) : "";
            clearButton.hidden = !selected;
        }
        function isDisabled(y, m, d) {
            if (y < todayY || (y === todayY && m < todayM)
                    || (y === todayY && m === todayM && d < todayD)) { return true; }
            var weekday = new Date(Date.UTC(y, m, d)).getUTCDay();
            return weekday === 0 || weekday === 6;
        }
        function render() {
            monthLabel.textContent = new Intl.DateTimeFormat(lang, {month: "long",
                year: "numeric", timeZone: "UTC"}).format(new Date(Date.UTC(viewY, viewM, 1)));
            prevButton.disabled = viewY < todayY || (viewY === todayY && viewM <= todayM);
            grid.innerHTML = "";
            var monday = new Date(Date.UTC(2026, 11, 14));
            for (var d = 0; d < 7; d++) {
                var head = document.createElement("span");
                head.className = "cal-dow"; head.setAttribute("aria-hidden", "true");
                head.textContent = new Intl.DateTimeFormat(lang, {weekday: "short",
                    timeZone: "UTC"}).format(new Date(monday.getTime() + d * 86400000));
                grid.appendChild(head);
            }
            var first = (new Date(Date.UTC(viewY, viewM, 1)).getUTCDay() + 6) % 7;
            var days = new Date(Date.UTC(viewY, viewM + 1, 0)).getUTCDate();
            for (var blank = 0; blank < first; blank++) {
                grid.appendChild(document.createElement("span"));
            }
            for (var day = 1; day <= days; day++) {
                var button = document.createElement("button");
                button.type = "button"; button.className = "dp-day";
                button.textContent = String(day);
                button.setAttribute("aria-label", fullDateLabel(isoDay(viewY, viewM, day)));
                if (isDisabled(viewY, viewM, day)) { button.disabled = true; }
                else {
                    (function (picked) {
                        button.addEventListener("click", function () {
                            selected = picked; refreshText(); syncHidden(); close();
                        });
                    })(isoDay(viewY, viewM, day));
                }
                if (selected === isoDay(viewY, viewM, day)) {
                    button.classList.add("selected");
                    button.setAttribute("aria-current", "date");
                }
                if (viewY === todayY && viewM === todayM && day === todayD) {
                    button.classList.add("today");
                }
                grid.appendChild(button);
            }
        }
        function open() { popup.hidden = false; openButton.setAttribute("aria-expanded", "true"); render(); }
        function close() { popup.hidden = true; openButton.setAttribute("aria-expanded", "false"); }
        openButton.addEventListener("click", function () { popup.hidden ? open() : close(); });
        clearButton.addEventListener("click", function () {
            selected = null; refreshText(); syncHidden(); dateText.focus();
        });
        prevButton.addEventListener("click", function () {
            viewM -= 1; if (viewM < 0) { viewM = 11; viewY -= 1; } render();
        });
        nextButton.addEventListener("click", function () {
            viewM += 1; if (viewM > 11) { viewM = 0; viewY += 1; } render();
        });
        function proposeEndFromDuration() {
            if (endManual) { return; }
            var duration = parseInt(root.getAttribute("data-duration-minutes") || "0", 10);
            if (!duration) { return; }
            var end = (+startHour.value) * 60 + (+startMinute.value) + duration;
            if (end >= 24 * 60) { return; }
            setSelect(endHour, pad(Math.floor(end / 60)));
            if (window.DessTimeRange) { window.DessTimeRange.ensureMinute(endMinute, end % 60); }
            else { setSelect(endMinute, pad(end % 60)); }
        }
        function enforceRange(changed) {
            if (!window.DessTimeRange) { return; }
            var start = (+startHour.value) * 60 + (+startMinute.value);
            var end = (+endHour.value) * 60 + (+endMinute.value);
            if (end <= start) {
                if (changed === endHour && Math.floor(end / 60) === Math.floor(start / 60)) {
                    var endMinutes = window.DessTimeRange.endMinuteValues(start, Math.floor(end / 60), end % 60);
                    if (endMinutes.length) { end = Math.floor(end / 60) * 60 + endMinutes[0]; }
                    else { start = window.DessTimeRange.adjustStart(start, end); }
                } else if (changed === startHour && Math.floor(start / 60) === Math.floor(end / 60)) {
                    var startMinutes = window.DessTimeRange.startMinuteValues(end, Math.floor(start / 60), start % 60);
                    if (startMinutes.length) { start = Math.floor(start / 60) * 60 + startMinutes[startMinutes.length - 1]; }
                    else { end = window.DessTimeRange.adjustEnd(start, end); }
                } else if (changed === endHour || changed === endMinute) {
                    start = window.DessTimeRange.adjustStart(start, end);
                } else { end = window.DessTimeRange.adjustEnd(start, end); }
            }
            var startH = Math.floor(start / 60), startM = start % 60;
            var endH = Math.floor(end / 60), endM = end % 60;
            window.DessTimeRange.rebuild(startHour,
                window.DessTimeRange.startHourValues(end, startM), startH);
            window.DessTimeRange.rebuild(startMinute,
                window.DessTimeRange.startMinuteValues(end, startH, startM), startM);
            window.DessTimeRange.rebuild(endHour,
                window.DessTimeRange.endHourValues(start, endM), endH);
            window.DessTimeRange.rebuild(endMinute,
                window.DessTimeRange.endMinuteValues(start, endH, endM), endM);
        }
        [startHour, startMinute].forEach(function (select) {
            select.addEventListener("change", function () {
                proposeEndFromDuration(); enforceRange(select); syncHidden();
            });
        });
        [endHour, endMinute].forEach(function (select) {
            select.addEventListener("change", function () {
                endManual = true;
                if (endManualInput) { endManualInput.value = "1"; }
                enforceRange(select); syncHidden();
            });
        });
        /* A proposed slot applied by room availability writes the hidden
           values: reflect it in the date and selects, as a manual end. */
        [startsAt, endsAt].forEach(function (input) {
            input.addEventListener("change", function () {
                if (syncing) { return; }
                var start = parseMoment(startsAt.value), end = parseMoment(endsAt.value);
                if (!start || !end) { return; }
                selected = start.date;
                setSelect(startHour, start.hour);
                setSelect(endHour, end.hour);
                if (window.DessTimeRange) {
                    window.DessTimeRange.ensureMinute(startMinute, +start.minute);
                    window.DessTimeRange.ensureMinute(endMinute, +end.minute);
                } else { setSelect(startMinute, start.minute); setSelect(endMinute, end.minute); }
                endManual = true;
                if (endManualInput) { endManualInput.value = "1"; }
                enforceRange(null); refreshText(); syncHidden(false);
            });
        });
        document.addEventListener("click", function (event) {
            if (!popup.hidden && !picker.contains(event.target)) { close(); }
        });
        document.addEventListener("keydown", function (event) {
            if (event.key === "Escape" && !popup.hidden) { close(); dateText.focus(); }
        });
        form.addEventListener("submit", function (event) {
            if (startsAt.value && endsAt.value && endsAt.value <= startsAt.value) {
                event.preventDefault();
                var error = root.querySelector("#slotEndsAt-error");
                if (!error) {
                    error = document.createElement("p");
                    error.className = "field-error"; error.id = "slotEndsAt-error";
                    endHour.closest(".field").appendChild(error);
                }
                error.textContent = root.getAttribute("data-end-before-start") || "Invalid range.";
                error.scrollIntoView();
            }
        });
        (function init() {
            var start = parseMoment(startsAt.value), end = parseMoment(endsAt.value);
            if (start) {
                selected = start.date; setSelect(startHour, start.hour);
                if (window.DessTimeRange) { window.DessTimeRange.ensureMinute(startMinute, +start.minute); }
                else { setSelect(startMinute, start.minute); }
            } else { setSelect(startHour, "09"); setSelect(startMinute, "00"); }
            if (end) {
                if (!selected) { selected = end.date; }
                setSelect(endHour, end.hour);
                if (window.DessTimeRange) { window.DessTimeRange.ensureMinute(endMinute, +end.minute); }
                else { setSelect(endMinute, end.minute); }
            } else { setSelect(endHour, "11"); setSelect(endMinute, "00"); }
            proposeEndFromDuration(); enforceRange(null); refreshText(); syncHidden(false);
        })();
    });
}());
