"use strict";
/* ============================================================
   PAGE: CGPA CALCULATOR
   Grading scale (user-specified): A+ 4.00 (80-100) ... F 0.00 (0-39).
   CGPA = sum(credit x grade point) / sum(credit), updated live.
   Entries persist in LocalStorage inside state.cgpa.
   ============================================================ */
const GRADES = [
  {letter:'A+', point:4.00, range:'80–100'},
  {letter:'A',  point:3.75, range:'75–79'},
  {letter:'A-', point:3.50, range:'70–74'},
  {letter:'B+', point:3.25, range:'65–69'},
  {letter:'B',  point:3.00, range:'60–64'},
  {letter:'B-', point:2.75, range:'55–59'},
  {letter:'C+', point:2.50, range:'50–54'},
  {letter:'C',  point:2.25, range:'45–49'},
  {letter:'D',  point:2.00, range:'40–44'},
  {letter:'F',  point:0.00, range:'0–39'}
];
function gradeOf(letter){ for(var i=0;i<GRADES.length;i++) if(GRADES[i].letter===letter) return GRADES[i]; return null; }
function gradeColor(letter){
  var g = gradeOf(letter); if(!g) return 'var(--muted)';
  if(g.point>=3.75) return 'var(--emerald)';
  if(g.point>=3.25) return 'var(--blue2)';
  if(g.point>=2.75) return 'var(--sky)';
  if(g.point>=2.25) return 'var(--amber)';
  if(g.point>0) return '#ea580c';
  return 'var(--rose)';
}
function cgpaCalc(){
  var rows = [], credits = 0, points = 0;
  state.cgpa.rows.forEach(function(r, i){
    var g = gradeOf(r.grade);
    var cr = Number(r.credit);
    var creditOk = isFinite(cr) && cr >= 0.5 && cr <= 6;
    var valid = !!(g && creditOk);
    var contrib = valid ? cr * g.point : 0;
    if(valid){ credits += cr; points += contrib; }
    rows.push({row:r, index:i, grade:g, credit:cr, creditOk:creditOk, valid:valid, contrib:contrib,
               label: (r.subject && r.subject.trim()) ? r.subject.trim() : 'Subject '+(i+1)});
  });
  return {rows:rows, credits:credits, points:points, count:rows.filter(function(x){return x.valid;}).length,
          cgpa: credits > 0 ? points/credits : 0};
}
function cgpaPrefill(){
  if(state.role==='student'){
    var me = findStudent(state.myStudentId);
    if(me){
      if(!state.cgpa.name) state.cgpa.name = me.name;
      if(!state.cgpa.sid) state.cgpa.sid = me.id;
      if(!state.cgpa.semester) state.cgpa.semester = 'Semester '+me.semester;
    }
  }
}
function renderCgpa(el){
  cgpaPrefill();
  var c = state.cgpa;
  var gradeOpts = function(sel){
    return '<option value="">Select grade</option>'+GRADES.map(function(g){
      return '<option value="'+g.letter+'" '+(sel===g.letter?'selected':'')+'>'+g.letter+' — '+g.point.toFixed(2)+' ('+g.range+')</option>';
    }).join('');
  };
  el.innerHTML =
  '<p style="color:var(--muted);margin:0 0 1rem">Add your subjects, credits and the grade you obtained — your CGPA updates live. Entries are saved in this browser automatically.</p>'+
  '<div class="grid-2" style="align-items:start"><div class="card"><h3>Your Subjects</h3><p class="sub">Student details appear on the PDF report (optional)</p>'+
    '<div class="form-grid">'+
      '<div class="field"><label for="cgName">Student Name</label><input id="cgName" data-cginfo="name" type="text" placeholder="e.g. Ayesha Rahman" value="'+esc(c.name)+'"/></div>'+
      '<div class="field"><label for="cgSid">Student ID</label><input id="cgSid" data-cginfo="sid" type="text" placeholder="e.g. STU-001" value="'+esc(c.sid)+'"/></div>'+
    '</div>'+
    '<div class="field"><label for="cgSem">Semester / Term</label><input id="cgSem" data-cginfo="semester" type="text" placeholder="e.g. Semester 6" value="'+esc(c.semester)+'"/></div>'+
    '<div id="cgRows">'+
    c.rows.map(function(r, i){
      return '<div class="cg-row" style="display:flex;gap:.5rem;align-items:flex-end;margin-bottom:.6rem;flex-wrap:wrap">'+
        '<div class="field" style="margin:0;flex:2 1 150px"><label>Subject '+(i+1)+' name</label><input type="text" data-cgrow="'+r.id+'" data-cgfield="subject" placeholder="e.g. Data Structures" value="'+esc(r.subject)+'"/></div>'+
        '<div class="field" style="margin:0;flex:0 1 92px"><label>Credit</label><input type="number" data-cgrow="'+r.id+'" data-cgfield="credit" min="0.5" max="6" step="0.5" value="'+(r.credit===''?'':r.credit)+'"/></div>'+
        '<div class="field" style="margin:0;flex:1 1 150px"><label>Grade obtained</label><select data-cgrow="'+r.id+'" data-cgfield="grade">'+gradeOpts(r.grade)+'</select></div>'+
        '<div style="flex:0 1 74px;padding-bottom:.15rem"><small style="color:var(--muted);display:block;font-size:.68rem;font-weight:700">POINTS</small><b data-cgcontrib="'+r.id+'" style="font-size:.95rem">—</b></div>'+
        '<button class="icon-btn" aria-label="Remove subject '+(i+1)+'" title="Remove subject" data-action="cgpa-remove" data-arg="'+r.id+'">'+icon('trash',15)+'</button>'+
      '</div>';
    }).join('')+
    '</div>'+
    '<p id="cgHint" style="font-size:.82rem;color:var(--amber);margin:.2rem 0 .7rem;display:none">Some rows are incomplete or have an invalid credit (must be 0.5–6). Those rows are not counted yet.</p>'+
    '<div style="display:flex;gap:.55rem;flex-wrap:wrap"><button class="btn btn-primary" data-action="cgpa-add">'+icon('plus',16)+' Add Subject</button>'+
    '<button class="btn btn-ghost" data-action="cgpa-reset">'+icon('x',15)+' Reset Calculator</button></div>'+
  '</div>'+
  '<div><div class="card" style="text-align:center;margin-bottom:1rem"><h3 style="text-align:left">Your Result</h3><p class="sub" style="text-align:left">Calculated live from the subjects on the left</p>'+
    '<div class="ring-num" id="cgBig" style="font-size:3.4rem;line-height:1;color:var(--blue)">0.00</div>'+
    '<div style="font-size:.78rem;color:var(--muted);font-weight:700;letter-spacing:.06em;margin:.3rem 0 1rem">CGPA · OUT OF 4.00</div>'+
    '<div style="height:10px;background:var(--surface2);border:1px solid var(--line);border-radius:99px;overflow:hidden;margin-bottom:1rem"><div id="cgBar" style="height:100%;width:0%;background:var(--grad);border-radius:99px;transition:width .6s cubic-bezier(.2,.8,.3,1)"></div></div>'+
    '<div class="grid-3" style="gap:.6rem">'+
      '<div style="background:var(--surface2);border:1px solid var(--line);border-radius:12px;padding:.6rem .4rem"><b id="cgCredits" style="font-size:1.15rem;font-family:Sora,sans-serif;display:block">0</b><small style="color:var(--muted)">Total Credits</small></div>'+
      '<div style="background:var(--surface2);border:1px solid var(--line);border-radius:12px;padding:.6rem .4rem"><b id="cgPoints" style="font-size:1.15rem;font-family:Sora,sans-serif;display:block">0.00</b><small style="color:var(--muted)">Grade Points</small></div>'+
      '<div style="background:var(--surface2);border:1px solid var(--line);border-radius:12px;padding:.6rem .4rem"><b id="cgCount" style="font-size:1.15rem;font-family:Sora,sans-serif;display:block">0</b><small style="color:var(--muted)">Subjects</small></div>'+
    '</div>'+
    '<div id="cgBars" style="text-align:left;margin-top:1rem"></div>'+
    '<button class="btn btn-primary" style="width:100%;justify-content:center;margin-top:1rem" data-action="cgpa-pdf">'+icon('download',16)+' Download CGPA Report (PDF)</button>'+
  '</div>'+
  '<div class="card"><h3>How it is calculated</h3><p style="color:var(--ink2);font-size:.9rem;margin:0">CGPA = sum of (credit × grade point) for every subject, divided by the total credits. Example: a 3-credit A+ contributes 3 × 4.00 = 12.00 points.</p></div>'+
  '</div></div>'+
  '<div class="card" style="margin-top:1rem"><h3>Grading Scale</h3><p class="sub">The grading system used by this calculator</p>'+
    '<div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(104px,1fr));gap:.6rem">'+
    GRADES.map(function(g){
      return '<div style="border:1px solid var(--line);border-radius:13px;padding:.65rem .5rem;text-align:center;background:var(--surface2)"><div style="font-family:Sora,sans-serif;font-weight:800;font-size:1.25rem;color:'+gradeColor(g.letter)+'">'+g.letter+'</div><div style="font-weight:700;font-size:.9rem">'+g.point.toFixed(2)+'</div><small style="color:var(--muted)">Marks '+g.range+'</small></div>';
    }).join('')+
    '</div></div>';
  /* live updates without losing input focus */
  el.querySelectorAll('[data-cginfo]').forEach(function(inp){
    inp.addEventListener('input', function(){ state.cgpa[inp.getAttribute('data-cginfo')] = inp.value; save(); });
  });
  el.querySelectorAll('[data-cgrow]').forEach(function(inp){
    var handler = function(){
      var row = state.cgpa.rows.find(function(r){ return r.id === inp.getAttribute('data-cgrow'); });
      if(!row) return;
      var f = inp.getAttribute('data-cgfield');
      row[f] = (f === 'credit') ? (inp.value === '' ? '' : Number(inp.value)) : inp.value;
      save(); refreshCgpaResult();
    };
    inp.addEventListener('input', handler);
    inp.addEventListener('change', handler);
  });
  refreshCgpaResult();
}
function refreshCgpaResult(){
  var res = cgpaCalc();
  var big = document.getElementById('cgBig'); if(!big) return;
  countUp(big, res.cgpa, 2, 420);
  big.style.color = res.count ? (res.cgpa>=3.75 ? 'var(--emerald)' : res.cgpa>=3.0 ? 'var(--blue)' : res.cgpa>=2.5 ? 'var(--amber)' : 'var(--rose)') : 'var(--blue)';
  document.getElementById('cgBar').style.width = (res.cgpa/4*100)+'%';
  countUp(document.getElementById('cgCredits'), res.credits, 2, 420, function(v){ return (Math.round(v*100)/100).toString(); });
  countUp(document.getElementById('cgPoints'), res.points, 2, 420);
  countUp(document.getElementById('cgCount'), res.count, 0, 420);
  var hint = document.getElementById('cgHint');
  if(hint) hint.style.display = res.rows.some(function(x){ return !x.creditOk && x.row.credit !== ''; }) ? 'block' : 'none';
  res.rows.forEach(function(x){
    var cell = document.querySelector('[data-cgcontrib="'+x.row.id+'"]');
    if(cell){ cell.textContent = x.valid ? x.contrib.toFixed(2) : '—'; cell.style.color = x.valid ? gradeColor(x.row.grade) : 'var(--muted)'; }
    var cr = document.querySelector('[data-cgrow="'+x.row.id+'"][data-cgfield="credit"]');
    if(cr) cr.style.borderColor = (x.row.credit !== '' && !x.creditOk) ? 'var(--rose)' : '';
  });
  var bars = document.getElementById('cgBars');
  if(bars){
    var valid = res.rows.filter(function(x){ return x.valid; });
    if(!valid.length){ bars.innerHTML = '<p style="color:var(--muted);font-size:.88rem;margin:0">No complete subjects yet — pick a grade for a subject and its points will appear here.</p>'; return; }
    var max = Math.max.apply(null, valid.map(function(x){ return x.contrib; }).concat([1]));
    bars.innerHTML = '<h4 style="margin:0 0 .4rem;font-size:.92rem">Points per Subject</h4>' + valid.map(function(x){
      return '<div class="bar-row"><span>'+esc(x.label)+'<br/><small style="color:var(--muted)">'+x.credit+' cr · '+x.row.grade+'</small></span><div class="bar-track"><div class="bar-fill" style="width:'+(x.contrib/max*100)+'%;background:'+gradeColor(x.row.grade)+'"></div></div><b>'+x.contrib.toFixed(2)+'</b></div>';
    }).join('');
  }
}
function refreshCgpaView(){
  if(view.name === 'cgpa'){ renderCgpaStandalone(); }
  else if(view.name === 'app' && page === 'cgpa'){ renderApp(); }
}
function cgpaAdd(){ state.cgpa.rows.push({id:uid('cgr'), subject:'', credit:3, grade:''}); save(); refreshCgpaView(); toast('Subject row added.'); }
function cgpaRemove(id){
  state.cgpa.rows = state.cgpa.rows.filter(function(r){ return r.id !== id; });
  if(!state.cgpa.rows.length) state.cgpa.rows.push({id:uid('cgr'), subject:'', credit:3, grade:''});
  save(); refreshCgpaView(); toast('Subject removed.');
}
function cgpaReset(){
  confirmDialog('Reset the CGPA calculator?', 'This clears the student details and every subject row you entered here. Your students, predictions and planner data are not affected.', 'Reset', function(){
    state.cgpa = {name:'', sid:'', semester:'', rows:[{id:uid('cgr'), subject:'', credit:3, grade:''},{id:uid('cgr'), subject:'', credit:3, grade:''},{id:uid('cgr'), subject:'', credit:3, grade:''}]};
    cgpaPrefill(); save(); refreshCgpaView(); toast('CGPA calculator reset.');
  });
}
function renderCgpaStandalone(){
  view = {name:'cgpa'};
  document.querySelectorAll('.drawer-bg').forEach(function(d){ d.remove(); });
  app.innerHTML =
  '<header class="nav"><div class="nav-in">'+
    '<a class="logo" href="#" data-action="go-landing"><span class="logo-mark">'+icon('grad',21)+'</span>EduPredict&nbsp;AI</a>'+
    '<div style="display:flex;gap:.5rem;margin-left:auto;align-items:center;flex-wrap:wrap;justify-content:flex-end">'+
      '<button class="btn btn-ghost btn-sm" data-action="theme"><span style="display:inline-flex">'+icon(document.documentElement.getAttribute('data-theme')==='dark'?'sun':'moon',16)+'</span> Theme</button>'+
      '<button class="btn btn-ghost" data-action="login">Sign In</button>'+
      '<button class="btn btn-primary" data-action="go-landing">'+icon('home',15)+' Home</button>'+
    '</div>'+
  '</div></header>'+
  '<main style="max-width:1060px;margin:0 auto;padding:1.6rem 1.25rem 3rem"><h1 style="font-size:1.7rem;margin:.2rem 0 1rem">CGPA Calculator</h1><div id="cgpaStandalone"></div></main>';
  renderCgpa(document.getElementById('cgpaStandalone'));
  initAnims(document.getElementById('cgpaStandalone'));
  window.scrollTo(0,0);
}
/* ---------------- CGPA Report PDF (same visual engine) ---------------- */
function exportCgpaPDF(){
  var res = cgpaCalc();
  if(!res.count){ toast('Add at least one complete subject (credit + grade) first.'); return; }
  withPdf(function(){
    var doc = newPdf();
    var c = state.cgpa;
    var who = [c.name, c.sid, c.semester].filter(function(x){ return x && x.trim(); }).join('  ·  ');
    var y = pdfHeader(doc, 'CGPA Report', who || 'CGPA calculation summary');
    /* ring + KPI mini cards */
    doc.setFillColor(PC.bg[0],PC.bg[1],PC.bg[2]); doc.setDrawColor(PC.line[0],PC.line[1],PC.line[2]); doc.setLineWidth(0.3);
    doc.roundedRect(PM, y, 56, 37, 2, 2, 'FD');
    var cgCol = res.cgpa>=3.75?PC.emerald : res.cgpa>=3.0?PC.blue : res.cgpa>=2.5?PC.amber : PC.rose;
    pdfRing(doc, PM+28, y+14.5, 9.5, res.cgpa/4*100, cgCol, res.cgpa.toFixed(2), 'OUT OF 4.00');
    doc.setFont('helvetica','bold'); doc.setFontSize(7); doc.setTextColor(PC.muted[0],PC.muted[1],PC.muted[2]);
    doc.text('CGPA', PM+28, y+29.5, {align:'center'});
    doc.setFontSize(9); doc.setTextColor(cgCol[0],cgCol[1],cgCol[2]);
    doc.text(res.count+' subject'+(res.count===1?'':'s')+' counted', PM+28, y+34.3, {align:'center'});
    var gx = PM+62, gw = (PW-62-4)/2;
    pdfMiniCard(doc, gx, y, gw, 17, 'Total Credits', String(Math.round(res.credits*100)/100), PC.blue);
    pdfMiniCard(doc, gx+gw+4, y, gw, 17, 'Total Grade Points', res.points.toFixed(2), PC.indigo);
    pdfMiniCard(doc, gx, y+20, gw, 17, 'Subjects', String(res.count), PC.sky);
    pdfMiniCard(doc, gx+gw+4, y+20, gw, 17, 'Grading Scale', '4.00', PC.emerald);
    y += 43;
    /* per-subject points chart */
    y = pdfSec(doc, y, 'Points per Subject (credit x grade point)');
    var valid = res.rows.filter(function(x){ return x.valid; });
    var maxC = Math.max.apply(null, valid.map(function(x){ return x.contrib; }).concat([1]));
    y = pdfHBars(doc, y, valid.map(function(x){
      var col = x.grade.point>=3.75?PC.emerald : x.grade.point>=3.25?PC.blue : x.grade.point>=2.75?PC.sky : x.grade.point>=2.25?PC.amber : x.grade.point>0?[234,88,12] : PC.rose;
      return {label:x.label, value:x.contrib, max:maxC, display:x.credit+' cr x '+x.grade.point.toFixed(2)+' = '+x.contrib.toFixed(2), color:col};
    }));
    /* subject table */
    y = pdfSec(doc, y, 'Subject Details');
    var trows = valid.map(function(x){
      return [x.label, String(x.credit), x.row.grade, x.grade.point.toFixed(2), x.contrib.toFixed(2)];
    });
    y = pdfTable(doc, y, [
      {header:'Subject', w:70},{header:'Credit', w:22, align:'right'},{header:'Grade', w:24},
      {header:'Point', w:24, align:'right'},{header:'Credit x Point', w:42, align:'right'}
    ], trows);
    /* totals bar */
    y = pdfEnsure(doc, y, 16);
    doc.setFillColor(PC.blue[0],PC.blue[1],PC.blue[2]); doc.roundedRect(PM, y, PW, 11, 2, 2, 'F');
    doc.setFont('helvetica','bold'); doc.setFontSize(10); doc.setTextColor(255,255,255);
    doc.text('Total Credits: '+(Math.round(res.credits*100)/100)+'    ·    Total Grade Points: '+res.points.toFixed(2)+'    ·    CGPA: '+res.cgpa.toFixed(2)+' / 4.00', 105, y+7.2, {align:'center'});
    y += 17;
    /* grading scale */
    y = pdfSec(doc, y, 'Grading Scale', PC.indigo);
    var grows = GRADES.map(function(g){ return [g.letter, g.point.toFixed(2), g.range]; });
    y = pdfTable(doc, y, [
      {header:'Grade', w:40, color:function(v){ var g=gradeOf(v); return g.point>=3.75?PC.emerald : g.point>=3.25?PC.blue : g.point>=2.75?PC.sky : g.point>=2.25?PC.amber : g.point>0?[234,88,12] : PC.rose; }},
      {header:'Grade Point', w:50, align:'right'},{header:'Marks Range', w:92}
    ], grows);
    y = pdfNote(doc, y, 'CGPA = total grade points divided by total credits. Only complete subjects (valid credit and a selected grade) are counted.');
    pdfFooters(doc);
    doc.save('EduPredict_CGPA_Report.pdf');
    logActivity('report','CGPA report exported ('+res.cgpa.toFixed(2)+' from '+res.count+' subjects).'); save();
    toast('CGPA report downloaded — CGPA '+res.cgpa.toFixed(2)+'.');
  });
}
