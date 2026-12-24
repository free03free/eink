(function () {
  if (window.__arabicRtl) { window.__arabicRtl(); return; }
  var BLOCKS = 'p,li,h1,h2,h3,h4,h5,h6,blockquote,td,th,dd,dt,figcaption,div,article,section';
  var INLINE = /^(A|SPAN|B|I|EM|STRONG|MARK|SMALL|FONT)$/;
  var FIELDS = 'input:not([type]),input[type=text],input[type=search]';
  function hasOwnText(el) {
    for (var n = el.firstChild; n; n = n.nextSibling) {
      if (n.nodeType === 3 && n.nodeValue.trim()) return true;
      if (n.nodeType === 1 && INLINE.test(n.tagName) && n.textContent.trim()) return true;
    }
    return false;
  }
  // Keep a right-aligned block inside the screen, or its start gets cut off.
  function fit(el) {
    var width = window.innerWidth;
    var box = el.getBoundingClientRect();
    if (width > 0 && box.right > width && box.left >= 0 && box.left < width) {
      el.style.setProperty('box-sizing', 'border-box', 'important');
      el.style.setProperty('max-width', (width - box.left - 8) + 'px', 'important');
    }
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
    fit(el);
  }
  // Search boxes: a visible frame, and direction that follows what is typed.
  function field(el) {
    if (el.getAttribute('data-ar-field')) return;
    el.setAttribute('data-ar-field', '1');
    el.setAttribute('dir', 'auto');
    el.style.setProperty('border', '1px solid #000', 'important');
  }
  function visit(root) {
    if (!root || root.nodeType !== 1) return;
    if (root.matches(BLOCKS)) fix(root);
    if (root.matches(FIELDS)) field(root);
    var i, list = root.querySelectorAll(BLOCKS);
    for (i = 0; i < list.length; i++) fix(list[i]);
    list = root.querySelectorAll(FIELDS);
    for (i = 0; i < list.length; i++) field(list[i]);
  }
  window.__arabicRtl = function () { visit(document.documentElement); };
  // Runs before the next paint, so text does not jump from left to right.
  new MutationObserver(function (records) {
    records.forEach(function (record) {
      var target = record.target;
      if (target.nodeType === 1) {
        var block = target.closest(BLOCKS);
        if (block) fix(block);
      }
      record.addedNodes.forEach(visit);
    });
  }).observe(document, { childList: true, subtree: true });
  window.__arabicRtl();
})();
