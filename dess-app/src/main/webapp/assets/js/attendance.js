/* Professor attendance: camera scan when the browser allows it,
   manual search, touch student then seat, live counters.
   The camera needs a secure context (HTTPS or localhost) and a
   browser with BarcodeDetector. On plain HTTP, for example a
   Tailscale preview address, the camera stays blocked and the
   short code plus manual roll call are the way. */
(function () {
    "use strict";
    var panel = document.querySelector("[data-attendance]");
    if (!panel) return;
    var sessionId = panel.getAttribute("data-session-id");

    // Hub: one section at a time, scan first.
    var navButtons = panel.querySelectorAll("[data-attendance-nav]");
    function showSection(name) {
        panel.querySelectorAll("[data-attendance-section]").forEach(function (section) {
            section.hidden = section.getAttribute("data-attendance-section") !== name;
        });
        navButtons.forEach(function (button) {
            var current = button.getAttribute("data-attendance-nav") === name;
            button.classList.toggle("btn-ghost", !current);
            if (current) button.setAttribute("aria-current", "page");
            else button.removeAttribute("aria-current");
        });
    }
    navButtons.forEach(function (button) {
        button.addEventListener("click", function () {
            showSection(button.getAttribute("data-attendance-nav"));
        });
    });
    showSection("scan");

    // Manual search and pagination, 10 candidates per page.
    var search = panel.querySelector("[data-attendance-search]");
    var pageIndex = 0;
    var pageSize = 10;
    function applyCallList() {
        var query = search ? search.value.trim().toLowerCase() : "";
        var rows = Array.from(panel.querySelectorAll("[data-attendance-row]"));
        var matching = rows.filter(function (row) {
            return !query || row.getAttribute("data-search").indexOf(query) >= 0;
        });
        var pages = Math.max(1, Math.ceil(matching.length / pageSize));
        pageIndex = Math.min(pageIndex, pages - 1);
        rows.forEach(function (row) { row.hidden = true; });
        matching.slice(pageIndex * pageSize, pageIndex * pageSize + pageSize)
            .forEach(function (row) { row.hidden = false; });
        var status = panel.querySelector("[data-attendance-page-status]");
        if (status) status.textContent = "Page " + (pageIndex + 1) + " sur " + pages
            + " · " + matching.length + " candidats";
        var prev = panel.querySelector("[data-attendance-prev]");
        var next = panel.querySelector("[data-attendance-next]");
        if (prev) prev.disabled = pageIndex === 0;
        if (next) next.disabled = pageIndex >= pages - 1;
    }
    if (search) {
        var timer = null;
        search.addEventListener("input", function () {
            window.clearTimeout(timer);
            timer = window.setTimeout(function () { pageIndex = 0; applyCallList(); }, 250);
        });
    }
    var prevButton = panel.querySelector("[data-attendance-prev]");
    var nextButton = panel.querySelector("[data-attendance-next]");
    if (prevButton) prevButton.addEventListener("click", function () { pageIndex--; applyCallList(); });
    if (nextButton) nextButton.addEventListener("click", function () { pageIndex++; applyCallList(); });
    applyCallList();

    // Touch a student, then a free seat. Touching an occupied seat
    // swaps the two students on the server. Presence never changes.
    var personSelect = document.getElementById("attendance-seat-person");
    var seatInput = document.getElementById("attendance-seat-number");
    var seatForm = document.getElementById("attendance-seat-form");
    var selectedNote = document.getElementById("attendance-seat-selected");
    panel.querySelectorAll("[data-attendance-row]").forEach(function (row) {
        row.addEventListener("click", function (event) {
            if (event.target.closest("form, button, input, select, a")) return;
            panel.querySelectorAll("[data-attendance-row]").forEach(function (other) {
                other.classList.toggle("is-selected", other === row);
            });
            if (personSelect) personSelect.value = row.getAttribute("data-person-id");
            if (selectedNote && personSelect) {
                selectedNote.textContent = personSelect.options[personSelect.selectedIndex].text;
            }
        });
    });

    // Live counters, refreshed without reloading the page.
    function refreshCounters() {
        fetch(window.location.pathname + "?sessionId=" + encodeURIComponent(sessionId)
                + "&format=counters", { credentials: "same-origin" })
            .then(function (response) { return response.ok ? response.json() : null; })
            .then(function (counters) {
                if (!counters) return;
                Object.keys(counters).forEach(function (key) {
                    var node = panel.querySelector('[data-counter="' + key + '"]');
                    if (node) node.textContent = counters[key];
                });
            })
            .catch(function () { /* counters refresh is best effort */ });
    }
    window.setInterval(refreshCounters, 10000);

    // Camera scan with BarcodeDetector when available.
    var cameraButton = document.getElementById("attendance-camera");
    var video = document.getElementById("attendance-video");
    var note = document.getElementById("attendance-camera-note");
    var tokenInput = document.getElementById("attendance-token");
    var scanForm = document.getElementById("attendance-scan-form");
    if (!cameraButton || !video) return;
    cameraButton.addEventListener("click", function () {
        if (!window.isSecureContext || !navigator.mediaDevices
                || !navigator.mediaDevices.getUserMedia) {
            note.textContent = "Caméra bloquée par le navigateur sur cette adresse. "
                + "Saisissez le code court ou utilisez l'appel manuel.";
            return;
        }
        if (!("BarcodeDetector" in window)) {
            note.textContent = "Ce navigateur ne lit pas les QR par caméra. "
                + "Saisissez le code court ou utilisez l'appel manuel.";
            return;
        }
        navigator.mediaDevices.getUserMedia({
            video: { facingMode: "environment" }, audio: false
        }).then(function (stream) {
            video.srcObject = stream;
            video.hidden = false;
            video.play();
            var detector = new window.BarcodeDetector({ formats: ["qr_code"] });
            var stopped = false;
            function stop() {
                stopped = true;
                stream.getTracks().forEach(function (track) { track.stop(); });
                video.hidden = true;
            }
            (function detect() {
                if (stopped) return;
                detector.detect(video).then(function (codes) {
                    if (codes && codes.length && codes[0].rawValue) {
                        tokenInput.value = codes[0].rawValue;
                        stop();
                        scanForm.submit();
                        return;
                    }
                    window.setTimeout(detect, 250);
                }).catch(function () {
                    window.setTimeout(detect, 500);
                });
            })();
        }).catch(function () {
            note.textContent = "Caméra refusée ou absente. "
                + "Saisissez le code court ou utilisez l'appel manuel.";
        });
    });
})();
