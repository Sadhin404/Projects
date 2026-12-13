"use strict";
/* ============================================================
   PAGE: PREDICTION
   ============================================================ */
let predStudentId = '';
let predInputs = null;
let lastPrediction = null;
function sliderField(id, label, min, max, step, val, unit){
  return '<div class="field"><label for="'+id+'">'+label+'</label><div class="slider-row"><input type="range" id="'+id+'" min="'+min+'" max="'+max+'" step="'+step+'" value="'+val+'"/><span class="slider-val" id="'+id+'Val">'+val+unit+'</span></div></div>';
}
function renderPrediction(el){
  if(state.role==='student') predStudentId = state.myStudentId || '';
  var pool = state.role==='student' ? state.students.filter(function(x){return x.id===state.myStudentId;}) : state.students;
  var sel = predStudentId && findStudent(predStudentId) ? findStudent(predStudentId) : null;
  var base = sel || {previousGPA:3.0, attendance:78, studyHours:3, assignmentCompletion:75, examScore:62};
  predInputs = {previousGPA:base.previousGPA, attendance:base.attendance, studyHours:base.studyHours, assignmentCompletion:base.assignmentCompletion, examScore:base.examScore};
  el.innerHTML =
  '<p style="color:var(--muted);margin:0 0 1rem">Pick an existing student or enter values manually, adjust the five academic factors, then run the rule-based analysis.</p>'+
  '<div class="grid-2" style="align-items:start"><div class="card"><h3>Analysis Input</h3><p class="sub">Scores update using the weights set in Settings (currently GPA '+state.settings.weights.gpa+'% · Attendance '+state.settings.weights.attendance+'% · Study '+state.settings.weights.study+'% · Assignments '+state.settings.weights.assignment+'% · Exam '+state.settings.weights.exam+'%)</p>'+
    '<div class="field"><label for="predStudent">Student</label><select id="predStudent">'+(state.role==='student'?'':'<option value="">— Manual input (not saved to a student) —</option>')+
    pool.map(function(s){return '<option value="'+s.id+'" '+(sel&&sel.id===s.id?'selected':'')+'>'+esc(s.name)+' ('+s.id+')</option>';}).join('')+'</select></div>'+
    sliderField('pGpa','Previous GPA',0,4,0.01,predInputs.previousGPA,' / 4')+
    sliderField('pAtt','Attendance %',0,100,1,predInputs.attendance,'%')+
    sliderField('pStudy','Daily Study Hours',0,10,0.1,predInputs.studyHours,' hrs')+
    sliderField('pAssign','Assignment Completion %',0,100,1,predInputs.assignmentCompletion,'%')+
    sliderField('pExam','Previous Exam Score',0,100,1,predInputs.examScore,' / 100')+
    '<button class="btn btn-primary" style="width:100%;justify-content:center;padding:.8rem" data-action="run-prediction">'+icon('target',18)+' Run Performance Analysis</button>'+
    '<p style="font-size:.8rem;color:var(--muted);margin:.8rem 0 0">The result is a rule-based estimate from a transparent weighted formula — not an ML prediction or a probability.</p></div>'+
  '<div id="predResult"><div class="card empty">'+icon('target',44)+'<p><b>No analysis yet.</b></p><p>Adjust the factors and run the analysis to see the estimated score, category, risk indicator and a full explanation.</p></div></div></div>';
  var bind = [['pGpa','previousGPA',' / 4'],['pAtt','attendance','%'],['pStudy','studyHours',' hrs'],['pAssign','assignmentCompletion','%'],['pExam','examScore',' / 100']];
  bind.forEach(function(b){
    document.getElementById(b[0]).addEventListener('input', function(ev){
      predInputs[b[1]] = parseFloat(ev.target.value);
      document.getElementById(b[0]+'Val').textContent = ev.target.value + b[2];
    });
  });
  document.getElementById('predStudent').addEventListener('change', function(ev){
    predStudentId = ev.target.value;
    var s = findStudent(predStudentId);
    if(s){ predInputs = {previousGPA:s.previousGPA, attendance:s.attendance, studyHours:s.studyHours, assignmentCompletion:s.assignmentCompletion, examScore:s.examScore};
      document.getElementById('pGpa').value=s.previousGPA; document.getElementById('pGpaVal').textContent=s.previousGPA+' / 4';
      document.getElementById('pAtt').value=s.attendance; document.getElementById('pAttVal').textContent=s.attendance+'%';
      document.getElementById('pStudy').value=s.studyHours; document.getElementById('pStudyVal').textContent=s.studyHours+' hrs';
      document.getElementById('pAssign').value=s.assignmentCompletion; document.getElementById('pAssignVal').textContent=s.assignmentCompletion+'%';
      document.getElementById('pExam').value=s.examScore; document.getElementById('pExamVal').textContent=s.examScore+' / 100';
    }
  });
  if(sel) runPrediction();
}
function runPrediction(){
  var ghost = Object.assign({}, findStudent(predStudentId) || {name:'Manual Entry', subjectScores:[]}, predInputs);
  var r = analyze(ghost, state.settings);
  var rec = recommendations(ghost, state.settings);
  lastPrediction = {studentId: predStudentId || null, inputs:Object.assign({}, predInputs), score:r.score, category:r.category, risk:r.risk, at:new Date().toISOString()};
  var wrap = document.getElementById('predResult');
  wrap.innerHTML =
  '<div class="card page-anim"><div style="display:flex;gap:1.4rem;align-items:center;flex-wrap:wrap"><div class="score-ring-wrap" style="position:relative"><span id="predRing"></span><div style="position:absolute;inset:0;display:grid;place-items:center"><div style="text-align:center"><span class="ring-num" style="font-size:2.1rem" id="predScore">0</span><div style="font-size:.7rem;color:var(--muted);font-weight:700">ESTIMATED SCORE</div></div></div></div>'+
  '<div style="flex:1;min-width:220px"><p style="margin:0 0 .45rem">'+catBadge(r.category)+' '+riskBadge(r.risk)+'</p><p style="color:var(--ink2);margin:0">'+esc(summaryText(ghost.name, r))+'</p>'+
  '<div style="display:flex;gap:.5rem;margin-top:1rem;flex-wrap:wrap">'+
  (predStudentId? '<button class="btn btn-primary btn-sm" data-action="save-prediction">'+icon('check',15)+' Save Prediction</button><button class="btn btn-ghost btn-sm" data-action="export-student-pdf" data-arg="'+predStudentId+'">'+icon('download',15)+' Export PDF</button>' : '<span class="badge b-neutral">Select a student to save or export this result</span>')+
  '</div></div></div>'+
  '<h4 style="margin:1.3rem 0 .4rem">Individual Factor Analysis</h4>'+factorBars(r)+
  (r.warnings.length? '<h4 style="margin:1.1rem 0 .5rem">Active Warnings</h4>'+r.warnings.map(function(w){return '<div style="background:var(--amber-bg);border-radius:11px;padding:.6rem .8rem;margin-bottom:.45rem;font-size:.88rem"><b>'+esc(w.type)+':</b> '+esc(w.detail)+'</div>';}).join(''):'')+
  '<div class="grid-2" style="margin-top:1.1rem"><div style="background:var(--emerald-bg);border-radius:13px;padding:.9rem 1rem"><b style="color:var(--emerald)">Strengths</b>'+(r.strengths.length? r.strengths.map(function(f){return '<p style="margin:.35rem 0 0;font-size:.9rem">'+f.label+' — normalized '+f.normalized.toFixed(0)+'/100</p>';}).join('') : '<p style="margin:.35rem 0 0;font-size:.9rem">No factor is in the strength zone (75+) yet.</p>')+'</div>'+
  '<div style="background:var(--rose-bg);border-radius:13px;padding:.9rem 1rem"><b style="color:var(--rose)">Weaknesses</b>'+(r.weaknesses.length? r.weaknesses.map(function(f){return '<p style="margin:.35rem 0 0;font-size:.9rem">'+f.label+' — normalized '+f.normalized.toFixed(0)+'/100</p>';}).join('') : '<p style="margin:.35rem 0 0;font-size:.9rem">No factor is in the weakness zone (below 50).</p>')+'</div></div>'+
  '<h4 style="margin:1.2rem 0 .5rem">Improvement Recommendations</h4>'+
  (rec.all.length? rec.all.map(function(x){return '<div class="notif-item"><span class="logo-mark" style="width:30px;height:30px;border-radius:9px;background:var(--surface2);color:var(--blue2);box-shadow:none;border:1px solid var(--line)">'+icon('light',15)+'</span><p><b>'+esc(x.area)+'</b> — '+esc(x.text)+'</p></div>';}).join('') : '<p style="color:var(--ink2)">No recommendations triggered — all factors meet their healthy targets.</p>')+
  '</div>';
  document.getElementById('predRing').innerHTML = ringSVG(r.score, 150, CAT_COLORS[r.category]);
  countUp(document.getElementById('predScore'), r.score, 2);
  initAnims(wrap);
  var s = findStudent(predStudentId);
  logActivity('prediction','Performance analysis generated for '+(s? s.name+' — score '+r.score.toFixed(2)+' ('+r.category+')' : 'a manual entry — score '+r.score.toFixed(2))+'.');
  save();
}
function savePrediction(){
  if(!lastPrediction || !lastPrediction.studentId) return;
  var s = findStudent(lastPrediction.studentId);
  var rec = recommendations(Object.assign({}, s, lastPrediction.inputs), state.settings);
  state.history.unshift({id:uid('pred'), studentId:lastPrediction.studentId, at:lastPrediction.at, inputs:lastPrediction.inputs,
    score:lastPrediction.score, category:lastPrediction.category, risk:lastPrediction.risk,
    summary: rec.priorities.length ? rec.priorities.map(function(p){return p.area;}).join(', ') : 'No urgent priorities'});
  save(); toast('Prediction saved to '+(s?s.name:'student')+'\u2019s history.');
}

/* ============================================================
   PAGE: WHAT-IF SIMULATOR
   ============================================================ */
let whatIfId = '';
function renderWhatIf(el){
  var s = (state.role==='student' ? findStudent(state.myStudentId) : null) || findStudent(whatIfId) || state.students[0];
  if(!s){ el.innerHTML='<div class="empty">Add a student first to use the simulator.</div>'; return; }
  whatIfId = s.id;
  el.innerHTML =
  '<p style="color:var(--muted);margin:0 0 1rem">Move the sliders to test “what if this student improved attendance / study hours / …?” — the simulated score updates instantly. This is a mathematical scenario on the same formula, not proof that a change will cause exactly this improvement in real life.</p>'+
  (state.role!=='student' ? '<div class="field" style="max-width:420px"><label for="wiStudent">Student</label><select id="wiStudent">'+state.students.map(function(x){return '<option value="'+x.id+'" '+(x.id===s.id?'selected':'')+'>'+esc(x.name)+' ('+x.id+')</option>';}).join('')+'</select></div>' : '')+
  '<div class="grid-2" style="align-items:start"><div class="card"><h3>Simulated Factors</h3><p class="sub">Original values shown under each slider</p><div id="wiSliders"></div>'+
  '<button class="btn btn-ghost btn-sm" data-action="render-app">Reset to current values</button></div>'+
  '<div id="wiResult"></div></div>';
  var selEl = document.getElementById('wiStudent');
  if(selEl) selEl.addEventListener('change', function(ev){ whatIfId = ev.target.value; renderApp(); });
  var sim = {previousGPA:s.previousGPA, attendance:s.attendance, studyHours:s.studyHours, assignmentCompletion:s.assignmentCompletion, examScore:s.examScore};
  var defs = [['previousGPA','Previous GPA',0,4,0.01,' / 4'],['attendance','Attendance %',0,100,1,'%'],['studyHours','Daily Study Hours',0,10,0.1,' hrs'],['assignmentCompletion','Assignment Completion %',0,100,1,'%'],['examScore','Previous Exam Score',0,100,1,' / 100']];
  document.getElementById('wiSliders').innerHTML = defs.map(function(d){
    return '<div class="field"><label>'+d[1]+' <small style="color:var(--muted);font-weight:500">(current: '+s[d[0]]+d[5]+')</small></label><div class="slider-row"><input type="range" data-wi="'+d[0]+'" min="'+d[2]+'" max="'+d[3]+'" step="'+d[4]+'" value="'+s[d[0]]+'"/><span class="slider-val" id="wiVal-'+d[0]+'">'+s[d[0]]+d[5]+'</span></div></div>';
  }).join('');
  function update(){
    var cur = resOf(s);
    var simRes = analyze(Object.assign({}, s, sim), state.settings);
    var diff = Math.round((simRes.score-cur.score)*100)/100;
    document.getElementById('wiResult').innerHTML =
    '<div class="vs-grid"><div class="card" style="text-align:center"><p class="sub" style="margin-bottom:.4rem">CURRENT ASSESSMENT</p><div class="ring-num" style="font-size:2.4rem">'+cur.score.toFixed(2)+'</div><p>'+catBadge(cur.category)+' '+riskBadge(cur.risk)+'</p></div>'+
    '<div class="vs-badge">VS</div>'+
    '<div class="card" style="text-align:center;border-color:var(--blue2)"><p class="sub" style="margin-bottom:.4rem">SIMULATED ASSESSMENT</p><div class="ring-num" style="font-size:2.4rem;color:var(--blue2)">'+simRes.score.toFixed(2)+'</div><p>'+catBadge(simRes.category)+' '+riskBadge(simRes.risk)+'</p></div></div>'+
    '<div class="card" style="margin-top:1rem"><h3>Difference</h3><p style="font-size:1.15rem;margin:.2rem 0 1rem">'+(diff===0? 'No change yet — move a slider.' : 'Score change: <span class="'+(diff>0?'delta-up':'delta-down')+'">'+(diff>0?'+':'')+diff.toFixed(2)+' points</span>')+(simRes.category!==cur.category? ' · Category: '+cur.category+' → <b>'+simRes.category+'</b>':'')+(simRes.risk!==cur.risk? ' · Risk: '+cur.risk+' → <b>'+simRes.risk+'</b>':'')+'</p>'+
    '<h4 style="margin:0 0 .3rem">Factor Contribution Comparison</h4>'+
    cur.factors.map(function(f,i){ var sf=simRes.factors[i]; return '<div class="bar-row"><span>'+f.label+'</span><div><div class="bar-track" style="margin-bottom:3px"><div class="bar-fill" style="width:'+f.normalized+'%;background:var(--muted)"></div></div><div class="bar-track"><div class="bar-fill" style="width:'+sf.normalized+'%;background:var(--blue2);transition:width .35s ease"></div></div></div><b>'+f.contribution.toFixed(1)+' → '+sf.contribution.toFixed(1)+'</b></div>'; }).join('')+
    '<div class="legend"><span><i style="background:var(--muted)"></i>Current</span><span><i style="background:var(--blue2)"></i>Simulated</span></div></div>';
  }
  document.querySelectorAll('[data-wi]').forEach(function(inp){
    inp.addEventListener('input', function(){
      var k = inp.getAttribute('data-wi'); sim[k]=parseFloat(inp.value);
      var d = defs.filter(function(x){return x[0]===k;})[0];
      document.getElementById('wiVal-'+k).textContent = inp.value + d[5];
      update();
    });
  });
  update();
}

/* ============================================================
   PAGE: RISK ANALYSIS
   ============================================================ */
let riskUI = {level:'', dept:'', sem:''};
function riskAction(r, s){
  if(r.risk==='High') return 'Schedule a one-to-one support meeting this week and agree a written improvement plan.';
  if(r.risk==='Medium') return 'Monitor weekly; share the top recommendations and re-check after the next assessment.';
  return 'No action needed — recognise the good work and keep routine check-ins.';
}
function renderRisk(el){
  var results = state.students.map(function(s){return {s:s, r:resOf(s)};});
  var counts = {High:0, Medium:0, Low:0}; results.forEach(function(x){counts[x.r.risk]++;});
  var list = results.filter(function(x){
    if(riskUI.level && x.r.risk!==riskUI.level) return false;
    if(riskUI.dept && x.s.department!==riskUI.dept) return false;
    if(riskUI.sem && String(x.s.semester)!==String(riskUI.sem)) return false;
    return true;
  }).sort(function(a,b){return a.r.score-b.r.score;});
  el.innerHTML =
  '<p style="color:var(--muted);margin:0 0 1rem">Risk indicators are <b>support signals</b>, not judgments. They exist so help reaches students early.</p>'+
  '<div class="grid-3" style="margin-bottom:1rem">'+
    riskCard('High', counts.High, 'var(--rose)', 'var(--rose-bg)')+ riskCard('Medium', counts.Medium, 'var(--amber)', 'var(--amber-bg)')+ riskCard('Low', counts.Low, 'var(--emerald)', 'var(--emerald-bg)')+
  '</div>'+
  '<div class="filters"><div class="seg" role="group" aria-label="Filter by risk level">'+['','High','Medium','Low'].map(function(l){return '<button class="'+(riskUI.level===l?'on':'')+'" data-action="risk-level" data-arg="'+l+'">'+(l||'All levels')+'</button>';}).join('')+'</div>'+
  '<div class="field"><label for="rkDept">Department</label><select id="rkDept"><option value="">All</option>'+DEPARTMENTS.map(function(d){return '<option '+(riskUI.dept===d?'selected':'')+' value="'+esc(d)+'">'+DEPT_SHORT[d]+'</option>';}).join('')+'</select></div>'+
  '<div class="field"><label for="rkSem">Semester</label><select id="rkSem"><option value="">All</option>'+[1,2,3,4,5,6,7,8].map(function(n){return '<option '+(String(riskUI.sem)===String(n)?'selected':'')+' value="'+n+'">'+n+'</option>';}).join('')+'</select></div></div>'+
  (list.length? (window.innerWidth<=700
    ? list.map(function(x){
        return '<div class="stu-card" style="cursor:pointer" data-action="risk-detail" data-arg="'+x.s.id+'"><div style="display:flex;gap:.7rem;align-items:center"><span class="avatar" style="width:42px;height:42px;font-size:.85rem">'+initials(x.s.name)+'</span><div style="flex:1;min-width:0"><b>'+esc(x.s.name)+'</b><br/><small style="color:var(--muted)">'+x.s.id+' · '+DEPT_SHORT[x.s.department]+' · Sem '+x.s.semester+'</small></div><div style="text-align:right"><span class="ring-num" style="font-size:1.25rem">'+x.r.score.toFixed(2)+'</span><br/><small style="color:var(--muted)">score</small></div></div>'+
        '<div style="display:flex;gap:.45rem;flex-wrap:wrap;margin:.65rem 0">'+riskBadge(x.r.risk)+'<span class="badge b-neutral">Att '+x.s.attendance+'%</span><span class="badge b-neutral">Exam '+x.s.examScore+'</span>'+x.r.warnings.map(function(w){return '<span class="badge b-medium">'+esc(w.type)+'</span>';}).join('')+'</div>'+
        '<p style="margin:0;font-size:.86rem;color:var(--ink2)">'+esc(riskAction(x.r, x.s))+'</p></div>';
      }).join('') + '<p style="color:var(--muted);font-size:.85rem">Tap any card for the full explanation.</p>'
    : '<div class="tbl-wrap"><table class="tbl"><thead><tr><th>Student</th><th>Risk</th><th>Score</th><th>Attendance</th><th>Exam</th><th>Main Warning Factors</th><th>Recommended Action</th></tr></thead><tbody>'+
    list.map(function(x){
      return '<tr style="cursor:pointer" data-action="risk-detail" data-arg="'+x.s.id+'" title="View risk details"><td><b>'+esc(x.s.name)+'</b><br/><small style="color:var(--muted)">'+x.s.id+'</small></td><td>'+riskBadge(x.r.risk)+'</td><td><b>'+x.r.score.toFixed(2)+'</b></td><td>'+x.s.attendance+'%</td><td>'+x.s.examScore+'</td><td>'+(x.r.warnings.length? x.r.warnings.map(function(w){return '<span class="badge b-medium" style="margin:0 .25rem .25rem 0">'+esc(w.type)+'</span>';}).join('') : '<span style="color:var(--muted)">Score-based only</span>')+'</td><td style="max-width:260px;font-size:.85rem">'+esc(riskAction(x.r, x.s))+'</td></tr>';
    }).join('')+'</tbody></table></div><p style="color:var(--muted);font-size:.85rem;margin-top:.6rem">Click any row for the full explanation of why the student is flagged.</p>')
  : '<div class="card empty">'+icon('shield',44)+'<p><b>No students match these filters.</b></p></div>');
  ['rkDept','rkSem'].forEach(function(id){ document.getElementById(id).addEventListener('change', function(){ riskUI.dept=document.getElementById('rkDept').value; riskUI.sem=document.getElementById('rkSem').value; renderApp(); }); });
}
function riskCard(level, count, color, bg){
  return '<div class="card" style="display:flex;gap:1rem;align-items:center"><span class="kicon" style="width:48px;height:48px;border-radius:13px;display:grid;place-items:center;background:'+bg+';color:'+color+'">'+icon('alert',22)+'</span><div><b style="font-size:1.6rem;font-family:Sora,sans-serif">'+count+'</b><br/><span style="color:var(--muted);font-size:.85rem">'+level+' Risk Students</span></div></div>';
}
function riskDetail(id){
  var s = findStudent(id); if(!s) return;
  var r = resOf(s), rec = recommendations(s, state.settings);
  modalRoot.innerHTML =
  '<div class="modal-bg" data-action="modal-backdrop"><div class="modal" role="dialog" aria-modal="true" aria-label="Risk details">'+
  '<div style="display:flex;justify-content:space-between;align-items:flex-start"><div><h3>'+esc(s.name)+' — Risk Details</h3><p style="color:var(--muted);margin:.2rem 0 0">'+s.id+' · '+esc(s.department)+' · Semester '+s.semester+'</p></div><button class="icon-btn" aria-label="Close" data-action="close-modal">'+icon('x')+'</button></div>'+
  '<p style="margin:1rem 0 .5rem">'+catBadge(r.category)+' '+riskBadge(r.risk)+' <b style="margin-left:.4rem">Score '+r.score.toFixed(2)+'</b></p>'+
  '<p style="color:var(--ink2)">'+esc(summaryText(s.name, r))+'</p>'+
  '<h4>Why this student is flagged</h4>'+factorBars(r)+
  (r.warnings.length? '<h4>Triggered warning conditions</h4>'+r.warnings.map(function(w){return '<div style="background:var(--amber-bg);border-radius:11px;padding:.6rem .8rem;margin-bottom:.45rem;font-size:.88rem"><b>'+esc(w.type)+':</b> '+esc(w.detail)+'</div>';}).join('') : '<p>No specific warning conditions are triggered; the flag comes from the overall score band.</p>')+
  '<h4>Recommended support</h4><p style="color:var(--ink2)">'+esc(riskAction(r, s))+'</p>'+
  (rec.priorities.length? '<ul style="padding-left:1.15rem;color:var(--ink2)">'+rec.priorities.map(function(p){return '<li style="margin:.3rem 0"><b>'+esc(p.area)+':</b> '+esc(p.text)+'</li>';}).join('')+'</ul>':'')+
  '<div style="display:flex;gap:.6rem;justify-content:flex-end;margin-top:1rem"><button class="btn btn-ghost" data-action="close-modal">Close</button><button class="btn btn-primary" data-action="close-go-profile" data-arg="'+s.id+'">Open Full Profile</button></div>'+
  '</div></div>';
}
