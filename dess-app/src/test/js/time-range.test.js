const assert = require("assert");
const t = require("../../main/webapp/assets/js/time-range.js");
// Start 09:30: end hours before 09 gone, at 09 only minute 45 remains.
assert.deepStrictEqual(t.endHourValues(9 * 60 + 30, 0).slice(0, 3), [9, 10, 11]);
assert.deepStrictEqual(t.endMinuteValues(9 * 60 + 30, 9, 30), [45]);
// Start 09:45: end starts at 10:00.
assert.strictEqual(t.endHourValues(9 * 60 + 45, 0)[0], 10);
assert.deepStrictEqual(t.endMinuteValues(9 * 60 + 45, 10, 0), [0, 15, 30, 45]);
// End 11:00: start hours after 11 gone, at 11 no minute remains, max 10:45.
assert.strictEqual(t.startHourValues(11 * 60, 0).slice(-1)[0], 10);
assert.deepStrictEqual(t.startMinuteValues(11 * 60, 11, 0), []);
assert.deepStrictEqual(t.startMinuteValues(11 * 60, 10, 45), [0, 15, 30, 45]);
// Nearest valid adjustment, end strictly after start.
assert.strictEqual(t.adjustEnd(9 * 60 + 30, 9 * 60 + 30), 9 * 60 + 45);
assert.strictEqual(t.adjustStart(11 * 60, 11 * 60), 10 * 60 + 45);
// Retained non-quarter minute stays available.
assert.deepStrictEqual(t.minuteValues(50), [0, 15, 30, 45, 50]);
assert.deepStrictEqual(t.endMinuteValues(9 * 60 + 45, 9, 50), [50]);
console.log("time-range tests ok");
