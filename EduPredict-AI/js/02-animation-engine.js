"use strict";
/* ============================================================
   ANIMATION ENGINE — reveal, chart sweeps, count-ups, spotlight.
   Progressive enhancement only: every element is rendered at its
   final visible state; this engine temporarily offsets it and
   animates it in. If anything here fails, content stays visible.
   ============================================================ */
var FX_REDUCED = !!(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches);
var fxIO = null;
function fxShow(el){
  var d = parseInt(el.getAttribute('data-rvd')||'0', 10);
  el.classList.remove('pre');
  setTimeout(function(){ el.classList.remove('rv'); el.style.transitionDelay=''; el.removeAttribute('data-rvd'); }, d + 920);
}
function fxRevealIO(){
  if(fxIO) return fxIO;
  fxIO = new IntersectionObserver(function(entries){
    entries.forEach(function(en){ if(en.isIntersecting){ fxShow(en.target); fxIO.unobserve(en.target); } });
  }, {threshold:.1, rootMargin:'0px 0px -5% 0px'});
  return fxIO;
}
function armReveal(scope){
  if(FX_REDUCED || !scope || !('IntersectionObserver' in window)) return;
  var sel = '.reveal:not([data-rv]),.card:not([data-rv]),.kpi:not([data-rv]),.tbl-wrap:not([data-rv]),.stu-card:not([data-rv]),.stat-card:not([data-rv]),.feat:not([data-rv]),.step:not([data-rv]),.bene:not([data-rv]),.task-item:not([data-rv]),.role-card:not([data-rv]),.mock-kpi:not([data-rv]),.method:not([data-rv]),.sec-head:not([data-rv]),.about-copy:not([data-rv]),.about-points:not([data-rv]),.foot-grid>div:not([data-rv])';
  var els = scope.querySelectorAll(sel);
  var io = fxRevealIO();
  /* One-after-another stagger, grouped by the actual visual group the
     card belongs to (its grid / row / stack container, keyed by element
     identity so separate groups each start their own sequence):
     consecutive cards in a group reveal 130ms apart, so the sequence
     is clearly visible yet a whole group lands in about a second. */
  var groupSel = '.kpi-grid,.grid-2,.grid-3,.feat-grid,.bene-grid,.steps,.stats-band,.role-cards,.vs-grid,.mock-kpis,.form-grid';
  var counts = new Map();
  els.forEach(function(el){
    el.setAttribute('data-rv','1');
    var g = el.parentNode;
    if(el.classList.contains('task-item')){
      g = el.parentNode; /* tasks cascade inside their own card */
    } else if(el.closest){
      g = el.closest(groupSel) || el.parentNode;
    }
    var idx = counts.get(g) || 0;
    counts.set(g, idx + 1);
    var d = Math.min(idx * 130, 650);
    el.setAttribute('data-rvd', d);
    el.classList.add('rv');
    el.style.transitionDelay = d + 'ms';
    el.classList.add('pre');
    io.observe(el);
    /* Safety net: never leave an element hidden if the observer misses it. */
    setTimeout(function(){ if(el.classList.contains('pre')) fxShow(el); }, 2600 + d);
  });
}
/* Modals render outside #app (sign-in role cards, risk details, forms):
   arm their cards and bars whenever modal content appears. */
var fxModalRoot = document.getElementById('modal-root');
if(fxModalRoot && 'MutationObserver' in window){
  new MutationObserver(function(){
    try{ armReveal(fxModalRoot); fxBars(fxModalRoot); fxAmbient(fxModalRoot); }catch(e){}
  }).observe(fxModalRoot, {childList:true});
}
var fxBarIO = null;
function fxBars(scope){
  if(FX_REDUCED || !scope) return;
  var fills = scope.querySelectorAll('.bar-fill');
  if(!('IntersectionObserver' in window)){
    return; /* bars stay at their rendered width — nothing hidden */
  }
  if(!fxBarIO){
    fxBarIO = new IntersectionObserver(function(entries){
      entries.forEach(function(en){
        if(en.isIntersecting){ en.target.style.width = en.target.getAttribute('data-w'); fxBarIO.unobserve(en.target); }
      });
    }, {threshold:.15});
  }
  fills.forEach(function(b){
    var w = b.style.width; if(!w || w==='0%') return;
    if(b.hasAttribute('data-w')) return; /* already armed */
    b.setAttribute('data-w', w);
    b.style.width = '0%';
    fxBarIO.observe(b);
    /* Safety net: a bar must never stay empty if the observer misses it. */
    setTimeout(function(){ if(b.style.width === '0%') b.style.width = b.getAttribute('data-w'); }, 3000);
  });
}
/* ---- living cards: continuous ambient animation, viewport-gated ----
   Adds .fxa to cards while they are on screen (CSS does the rest),
   removes it when they leave, caps simultaneous live cards, and drops
   elements that page re-renders have removed from the DOM. */
var fxLiveIO = null, fxLiveEls = [];
function fxAmbient(scope){
  if(FX_REDUCED || !scope || !('IntersectionObserver' in window)) return;
  if(!fxLiveIO){
    fxLiveIO = new IntersectionObserver(function(entries){
      entries.forEach(function(en){
        if(en.isIntersecting){
          if(document.querySelectorAll('.fxa').length < 16) en.target.classList.add('fxa');
        } else {
          en.target.classList.remove('fxa');
        }
      });
    }, {threshold:.04});
  }
  fxLiveEls = fxLiveEls.filter(function(el){
    if(document.contains(el)) return true;
    fxLiveIO.unobserve(el); return false;
  });
  var i = fxLiveEls.length;
  scope.querySelectorAll('.card,.kpi,.stat-card,.feat,.step,.bene,.stu-card,.task-item,.about-points').forEach(function(el){
    if(el.hasAttribute('data-fxa')) return;
    el.setAttribute('data-fxa','1');
    el.style.setProperty('--fxd', ((i++ % 8) * -1.35).toFixed(2) + 's');
    fxLiveEls.push(el);
    fxLiveIO.observe(el);
  });
}
document.addEventListener('visibilitychange', function(){
  document.body.classList.toggle('fx-paused', document.hidden);
});
function fxRings(scope){
  if(FX_REDUCED || !scope) return;
  scope.querySelectorAll('.ring-arc').forEach(function(cEl){
    var full = parseFloat(cEl.getAttribute('data-c')), off = parseFloat(cEl.getAttribute('data-off'));
    if(isNaN(full) || isNaN(off)) return;
    cEl.style.strokeDashoffset = full;
    requestAnimationFrame(function(){ requestAnimationFrame(function(){ cEl.style.strokeDashoffset = off; }); });
  });
}
function fxDonuts(scope){
  if(FX_REDUCED || !scope) return;
  scope.querySelectorAll('.dseg').forEach(function(sg, i){
    var fin = sg.getAttribute('data-dash'), c = sg.getAttribute('data-c');
    if(!fin) return;
    sg.style.strokeDasharray = '0 ' + c;
    setTimeout(function(){ sg.style.strokeDasharray = fin; }, 140 + i*160);
  });
}
function fxLines(scope){
  if(FX_REDUCED || !scope) return;
  scope.querySelectorAll('.lc-path').forEach(function(p){
    try{
      var L = p.getTotalLength(); if(!L) return;
      p.style.strokeDasharray = L; p.style.strokeDashoffset = L;
      requestAnimationFrame(function(){ requestAnimationFrame(function(){
        p.style.transition = 'stroke-dashoffset 1.15s cubic-bezier(.22,.9,.28,1)';
        p.style.strokeDashoffset = '0';
      }); });
    }catch(e){}
  });
}
function autoCount(scope){
  if(FX_REDUCED || !scope) return;
  scope.querySelectorAll('b').forEach(function(b){
    if(b.children.length) return;
    if(b.closest('button') || b.closest('.bar-row') || b.hasAttribute('data-cgcontrib')) return;
    var t = b.textContent.trim();
    var m = t.match(/^(\d+(?:\.\d+)?)(%)?$/);
    if(!m) return;
    var target = parseFloat(m[1]); if(!(target > 0)) return;
    var dec = m[1].indexOf('.') > -1 ? m[1].split('.')[1].length : 0;
    var suf = m[2] || '';
    countUp(b, target, dec, 1000, function(v){ return v.toFixed(dec) + suf; });
  });
}
function initAnims(scope){
  if(!scope) return;
  try{
    armReveal(scope);
    fxAmbient(scope);
    fxBars(scope); fxRings(scope); fxDonuts(scope); fxLines(scope);
    autoCount(scope);
    scope.querySelectorAll('.tbl-wrap').forEach(function(w){ w.classList.add('rows-in'); });
    if(FX_REDUCED) scope.querySelectorAll('animate').forEach(function(a){ a.remove(); });
  }catch(e){ /* animation is decoration — never break the page for it */ }
}
function fxThemeAnim(){
  var h = document.documentElement;
  h.classList.add('theme-x');
  setTimeout(function(){ h.classList.remove('theme-x'); }, 520);
}
/* Pointer spotlight: feeds --mx/--my to cards, hero and the dashboard mock. */
if(!FX_REDUCED && window.matchMedia && window.matchMedia('(hover:hover) and (pointer:fine)').matches){
  var fxSpotTick = false;
  document.addEventListener('pointermove', function(ev){
    if(fxSpotTick) return; fxSpotTick = true;
    requestAnimationFrame(function(){ fxSpotTick = false; });
    var t = ev.target && ev.target.closest ? ev.target.closest('.card,.kpi,.feat,.stat-card,.step,.bene,.mock,.hero') : null;
    if(!t) return;
    var r = t.getBoundingClientRect();
    t.style.setProperty('--mx', (ev.clientX - r.left) + 'px');
    t.style.setProperty('--my', (ev.clientY - r.top) + 'px');
  }, {passive:true});
}
