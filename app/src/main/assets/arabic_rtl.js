(function () {
  if (window.__arabicRtl) { window.__arabicRtl(); return; }
  var BLOCKS = 'p,li,h1,h2,h3,h4,h5,h6,blockquote,td,th,dd,dt,figcaption,div,article,section';
  var INLINE = /^(A|SPAN|B|I|EM|STRONG|MARK|SMALL|FONT)$/;
  function hasOwnText(el) {
    for (var n = el.firstChild; n; n = n.nextSibling) {
      if (n.nodeType === 3 && n.nodeValue.trim()) return true;
      if (n.nodeType === 1 && INLINE.test(n.tagName) && n.textContent.trim()) return true;
    }
    return false;
  }
  function fix(el) {
    if (el.getAttribute('data-ar-rtl') || el.isContentEditable || !hasOwnText(el)) return;
    var text = el.textContent;
    var arabic = (text.match(/[\u0621-\u064A\u0671-\u06D3]/g) || []).length;
    var latin = (text.match(/[A-Za-z]/g) || []).length;
    if (arabic === 0 || arabic <= latin) return;
    el.setAttribute('data-ar-rtl', '1');
    el.setAttribute('dir', 'rtl');
    var align = getComputedStyle(el).textAlign;
    if (align === 'left' || align === 'start') el.style.setProperty('text-align', 'right', 'important');
  }
  function run() {
    var list = document.body ? document.body.querySelectorAll(BLOCKS) : [];
    for (var i = 0; i < list.length; i++) fix(list[i]);
  }
  var timer = null;
  window.__arabicRtl = run;
  run();
  if (document.body) {
    new MutationObserver(function () {
      if (!timer) timer = setTimeout(function () { timer = null; run(); }, 500);
    }).observe(document.body, { childList: true, subtree: true });
  }
})();
