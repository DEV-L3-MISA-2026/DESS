/* Time range selects: invalid hours and minutes are removed, not disabled.
   Quarter-hour step, with a retained non-quarter minute kept as an extra
   option so existing criteria and official durations never lose a value. */
(function (global) {
    "use strict";
    var BASE_MINUTES = [0, 15, 30, 45];
    var STEP = 15;
    var LAST = 23 * 60 + 59;

    function minuteValues(current) {
        var values = BASE_MINUTES.slice();
        if (current !== null && current !== undefined && !isNaN(current)
                && values.indexOf(+current) < 0) {
            values.push(+current);
            values.sort(function (a, b) { return a - b; });
        }
        return values;
    }
    function endHourValues(startTotal, currentEndMinute) {
        var minutes = minuteValues(currentEndMinute);
        var hours = [];
        for (var h = 0; h <= 23; h++) {
            if (minutes.some(function (m) { return h * 60 + m > startTotal; })) {
                hours.push(h);
            }
        }
        return hours;
    }
    function startHourValues(endTotal, currentStartMinute) {
        var minutes = minuteValues(currentStartMinute);
        var hours = [];
        for (var h = 0; h <= 23; h++) {
            if (minutes.some(function (m) { return h * 60 + m < endTotal; })) {
                hours.push(h);
            }
        }
        return hours;
    }
    function endMinuteValues(startTotal, endHour, currentEndMinute) {
        return minuteValues(currentEndMinute).filter(function (m) {
            return endHour * 60 + m > startTotal;
        });
    }
    function startMinuteValues(endTotal, startHour, currentStartMinute) {
        return minuteValues(currentStartMinute).filter(function (m) {
            return startHour * 60 + m < endTotal;
        });
    }
    function adjustEnd(startTotal, endTotal) {
        return endTotal > startTotal ? endTotal : Math.min(LAST, startTotal + STEP);
    }
    function adjustStart(startTotal, endTotal) {
        return startTotal < endTotal ? startTotal : Math.max(0, endTotal - STEP);
    }
    function pad(value) { return (value < 10 ? "0" : "") + value; }
    function rebuild(select, values, selected) {
        if (!select) return;
        while (select.firstChild) select.removeChild(select.firstChild);
        values.forEach(function (value) {
            var option = document.createElement("option");
            option.value = pad(value);
            option.textContent = pad(value);
            if (value === selected) option.selected = true;
            select.appendChild(option);
        });
        select.value = pad(selected);
    }
    function ensureMinute(select, minute) {
        if (!select) return;
        var exists = Array.prototype.some.call(select.options, function (option) {
            return +option.value === minute;
        });
        if (!exists) {
            var option = document.createElement("option");
            option.value = pad(minute);
            option.textContent = pad(minute);
            select.appendChild(option);
        }
        select.value = pad(minute);
    }

    var api = {
        minuteValues: minuteValues,
        endHourValues: endHourValues,
        startHourValues: startHourValues,
        endMinuteValues: endMinuteValues,
        startMinuteValues: startMinuteValues,
        adjustEnd: adjustEnd,
        adjustStart: adjustStart,
        rebuild: rebuild,
        ensureMinute: ensureMinute
    };
    global.DessTimeRange = api;
    if (typeof module !== "undefined" && module.exports) module.exports = api;
})(typeof window !== "undefined" ? window : globalThis);
