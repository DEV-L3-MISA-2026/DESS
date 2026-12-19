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

    // Manual search by name or registration number.
    var search = panel.querySelector("[data-attendance-search]");
    if (search) {
        search.addEventListener("input", function () {
            var query = search.value.trim().toLowerCase();
            panel.querySelectorAll("[data-attendance-row]").forEach(function (row) {
                row.hidden = !!query
                    && row.getAttribute("data-search").indexOf(query) < 0;
            });
        });
    }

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
    panel.querySelectorAll("[data-seat-number]").forEach(function (seat) {
        seat.addEventListener("click", function () {
            if (seatInput) seatInput.value = seat.getAttribute("data-seat-number");
            if (seatForm) seatForm.submit();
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
