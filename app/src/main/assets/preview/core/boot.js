// Surface hard failures in the host log so a blank page never stays unexplained
function glbLog(msg) {
    if (window.BaiGlb && BaiGlb.log)
        BaiGlb.log(msg);
}
glbLog('page loaded, bridge=' + (typeof BaiGlb));
// Capture phase catches module and resource load failures, which never reach the bubble phase
window.addEventListener(
    'error',
    function (e) {
        var msg = (e && e.message) || 'unknown error';
        var h = document.getElementById('hint');
        if (h) {
            h.textContent = 'ViewingError\n' + msg;
            h.style.display = 'block';
        }
        glbLog('script error: ' + msg + ' @' + (e && e.lineno));
    },
    true
);
window.addEventListener(
    'unhandledrejection',
    function (e) {
        var msg = (e && e.reason && (e.reason.message || e.reason)) || 'unknown rejection';
        var h = document.getElementById('hint');
        if (h) {
            h.textContent = 'ViewingError\n' + msg;
            h.style.display = 'block';
        }
        glbLog('rejection: ' + msg);
    }
);
// Watchdog: a module that never boots leaves the page silent, so name that state explicitly
setTimeout(
    function () {
        if (window.__glbModule)
            return;
        var h = document.getElementById('hint');
        if (h) {
            h.textContent = 'StartingError\n';
            h.style.display = 'block';
        }
        glbLog('module never started after 5000ms');
    },
    5000
);