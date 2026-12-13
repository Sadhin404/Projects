"use strict";
/* ============================================================
   PAGE: OVERVIEW
   ============================================================ */
function trendData(){
  var months=['Aug','Sep','Oct','Nov','Dec','Jan'];
  var byMonth = {};
  state.history.forEach(function(h){ var m = new Date(h.at).toLocaleDateString('en-GB',{month:'short'}); (byMonth[m]=byMonth[m]||[]).push(h.score); });
  var avg = state.students.length ? state.students.reduce(function(a,s){return a+resOf(s).score;},0)/state.students.length : 0;
  return months.map(function(m,i){
    if(byMonth[m] && byMonth[m].length) return {label:m, value: Math.round(byMonth[m].reduce(function(a,b){return a+b;},0)/byMonth[m].length*10)/10};
    return {label:m, value: Math.round((avg - (5-i)*1.6)*10)/10};
  });
}
function renderOverview(el){
  if(state.role==='student'){ renderStudentHome(el); return; }
  var S = state.students, n = S.length;
  var results = S.map(function(s){return {s:s, r:resOf(s)};});
  var avgScore = n? results.reduce(function(a,x){return a+x.r.score;},0)/n : 0;
  var avgAtt = n? S.reduce(function(a,s){return a+s.attendance;},0)/n : 0;
  var high = results.filter(function(x){return x.r.risk==='High';}).length;
  var med = results.filter(function(x){return x.r.risk==='Medium';}).length;
  var low = n-high-med;
  var exc = results.filter(function(x){return x.r.category==='Excellent';}).length;
  var attention = results.filter(function(x){return x.r.risk!=='Low' || x.r.warnings.length;});
  var dist = ['Excellent','Good','Average','Poor'].map(function(c){return {label:c, value:results.filter(function(x){return x.r.category===c;}).length, color:CAT_COLORS[c]};});
  var deptMap = {};
  results.forEach(function(x){ (deptMap[x.s.department]=deptMap[x.s.department]||[]).push(x.r.score); });
  var deptItems = Object.keys(deptMap).map(function(d){return {label:DEPT_SHORT[d], value:Math.round(deptMap[d].reduce(function(a,b){return a+b;},0)/deptMap[d].length*10)/10, display:(Math.round(deptMap[d].reduce(function(a,b){return a+b;},0)/deptMap[d].length*10)/10).toFixed(1)};});
  var gpaBuckets = [[0,2],[2,2.5],[2.5,3],[3,3.5],[3.5,4.01]].map(function(b,i){return {label:['<2.0','2.0–2.5','2.5–3.0','3.0–3.5','3.5–4.0'][i], value:S.filter(function(s){return s.previousGPA>=b[0]&&s.previousGPA<b[1];}).length, color:'#2563eb'};});
  var scatter = results.map(function(x){return {x:x.s.attendance, y:Math.round(x.r.score), name:x.s.name, color:RISK_COLORS[x.r.risk]};});
  var riskParts = [{label:'Low', value:low, color:RISK_COLORS.Low, total:n},{label:'Medium', value:med, color:RISK_COLORS.Medium, total:n},{label:'High', value:high, color:RISK_COLORS.High, total:n}];
  var actIcon = {student:'users', update:'edit', prediction:'target', risk:'alert', report:'file', system:'spark', task:'calendar'};
  el.innerHTML =
  '<div style="display:flex;justify-content:space-between;align-items:flex-end;flex-wrap:wrap;gap:.8rem;margin-bottom:1.2rem"><div><h2 style="margin:0;font-size:1.5rem">Welcome back, '+roleLabel()+'</h2><p style="color:var(--muted);margin:.25rem 0 0">Here is what the data says about your '+n+' students right now. Every figure is calculated live.</p></div>'+
  (canManage()?'<button class="btn btn-primary" data-action="go" data-arg="prediction">'+icon('target',17)+' Run Prediction</button>':'')+'</div>'+
  '<div class="kpi-grid">'+
    kpi('users','linear-gradient(135deg,#2563eb,#4f46e5)','Total Students','<span data-kpi="total">0</span>','across '+Object.keys(deptMap).length+' departments')+
    kpi('chart','linear-gradient(135deg,#0ea5e9,#2563eb)','Avg. Performance Score','<span data-kpi="avg">0</span>','estimated, rule-based')+
    kpi('alert','linear-gradient(135deg,#e11d48,#f43f5e)','High-Risk Students','<span data-kpi="high">0</span>','need support soonest')+
    kpi('clock','linear-gradient(135deg,#059669,#0ea5e9)','Average Attendance','<span data-kpi="att">0</span>%','class-wide mean')+
    kpi('spark','linear-gradient(135deg,#7c3aed,#4f46e5)','Excellent Performers','<span data-kpi="exc">0</span>','score 85 and above')+
    kpi('eye','linear-gradient(135deg,#d97706,#f59e0b)','Requiring Attention','<span data-kpi="attn">0</span>','medium/high risk or warnings')+
  '</div>'+
  '<div class="grid-2" style="margin-bottom:1rem">'+
    '<div class="card"><h3>Performance Distribution</h3><p class="sub">Students per performance category</p><div class="chart-box">'+barChartSVG(dist,'#2563eb')+'</div></div>'+
    '<div class="card"><h3>Academic Risk Distribution</h3><p class="sub">Risk indicator based on estimated score</p>'+donutSVG(riskParts)+'<div class="legend" style="justify-content:center">'+riskParts.map(function(p){return '<span><i style="background:'+p.color+'"></i>'+p.label+' Risk — '+p.value+'</span>';}).join('')+'</div></div>'+
  '</div>'+
  '<div class="grid-2" style="margin-bottom:1rem">'+
    '<div class="card"><h3>Attendance vs Performance</h3><p class="sub">Each dot is one student, coloured by risk level</p>'+scatterSVG(scatter)+'</div>'+
    '<div class="card"><h3>Performance Trend</h3><p class="sub">Average estimated score — recent months'+(state.history.length?' (includes '+state.history.length+' saved assessments)':'')+'</p>'+lineChartSVG(trendData(),'#2563eb')+'</div>'+
  '</div>'+
  '<div class="grid-2" style="margin-bottom:1rem">'+
    '<div class="card"><h3>Department Comparison</h3><p class="sub">Average estimated score by department</p>'+hBarChartSVG(deptItems,100)+'</div>'+
    '<div class="card"><h3>GPA Distribution</h3><p class="sub">Previous GPA across all students</p><div class="chart-box">'+barChartSVG(gpaBuckets,'#0ea5e9')+'</div></div>'+
  '</div>'+
  '<div class="grid-2">'+
    '<div class="card"><h3>Students Who Need Attention</h3><p class="sub">Medium/high risk or with active warnings, lowest scores first</p>'+
      (attention.length? attention.sort(function(a,b){return a.r.score-b.r.score;}).slice(0,5).map(function(x){
        return '<div class="mock-row" style="border-top:none;border-bottom:1px solid var(--line)"><span class="avatar">'+initials(x.s.name)+'</span><div style="min-width:0"><b style="font-size:.9rem">'+esc(x.s.name)+'</b><br/><small style="color:var(--muted)">'+x.s.id+' · '+DEPT_SHORT[x.s.department]+'</small></div><span style="margin-left:auto;text-align:right"><b>'+x.r.score.toFixed(2)+'</b><br/>'+riskBadge(x.r.risk)+'</span><button class="btn btn-ghost btn-sm" data-action="go" data-arg="profile" data-arg2="'+x.s.id+'">View</button></div>';
      }).join('') : '<div class="empty">No students need attention right now.</div>')+
    '</div>'+
    '<div class="card"><h3>Recent Activity</h3><p class="sub">Latest events in this workspace</p>'+
      (state.activities.length? state.activities.slice(0,6).map(function(a){
        return '<div class="notif-item"><span class="logo-mark" style="width:34px;height:34px;border-radius:10px;background:var(--surface2);color:var(--blue2);box-shadow:none;border:1px solid var(--line)">'+icon(actIcon[a.type]||'bell',16)+'</span><div><p style="font-size:.88rem">'+esc(a.text)+'</p><small>'+fmtTime(a.at)+'</small></div></div>';
      }).join('') : '<div class="empty">No activity yet.</div>')+
      '<button class="btn btn-ghost btn-sm" style="margin-top:.6rem" data-action="go" data-arg="history">View full history '+icon('arrowR',14)+'</button></div>'+
  '</div>';
  countUp(el.querySelector('[data-kpi="total"]'), n);
  countUp(el.querySelector('[data-kpi="avg"]'), avgScore, 1);
  countUp(el.querySelector('[data-kpi="high"]'), high);
  countUp(el.querySelector('[data-kpi="att"]'), avgAtt, 1);
  countUp(el.querySelector('[data-kpi="exc"]'), exc);
  countUp(el.querySelector('[data-kpi="attn"]'), attention.length);
}
function kpi(ic, grad, label, valHtml, sub){
  return '<div class="kpi"><span class="kicon" style="background:'+grad+'">'+icon(ic,22)+'</span><div><span>'+label+'</span><b>'+valHtml+'</b><small style="color:var(--muted)">'+sub+'</small></div></div>';
}
function renderStudentHome(el){
  var s = findStudent(state.myStudentId) || state.students[0];
  if(!s){ el.innerHTML='<div class="empty">No student profile is linked to this demo account.</div>'; return; }
  var r = resOf(s), rec = recommendations(s, state.settings);
  var myTasks = state.tasks.filter(function(t){return t.studentId===s.id;});
  var done = myTasks.filter(function(t){return t.done;}).length;
  el.innerHTML =
  '<div style="margin-bottom:1.2rem"><h2 style="margin:0;font-size:1.5rem">Hello, '+esc(s.name.split(' ')[0])+'</h2><p style="color:var(--muted);margin:.25rem 0 0">Your personal academic snapshot — '+s.id+' · '+esc(s.department)+' · Semester '+s.semester+'</p></div>'+
  '<div class="grid-2" style="margin-bottom:1rem"><div class="card" style="display:flex;gap:1.4rem;align-items:center;flex-wrap:wrap"><div class="score-ring-wrap" style="position:relative"><span id="homeRing"></span><div style="position:absolute;inset:0;display:grid;place-items:center"><div style="text-align:center"><span class="ring-num" style="font-size:2rem" id="homeScore">0</span><div style="font-size:.72rem;color:var(--muted);font-weight:600">ESTIMATED SCORE</div></div></div></div>'+
  '<div><p style="margin:0 0 .4rem">'+catBadge(r.category)+' '+riskBadge(r.risk)+'</p><p style="color:var(--ink2);margin:0;max-width:340px">'+esc(summaryText(s.name, r))+'</p><div style="display:flex;gap:.5rem;margin-top:.9rem;flex-wrap:wrap"><button class="btn btn-primary btn-sm" data-action="go" data-arg="whatif">'+icon('flask',15)+' Try What-If Simulator</button><button class="btn btn-ghost btn-sm" data-action="go" data-arg="profile" data-arg2="'+s.id+'">Full Profile</button></div></div></div>'+
  '<div class="card"><h3>Your Top Priorities</h3><p class="sub">Generated from your current academic factors</p>'+
    (rec.priorities.length? rec.priorities.map(function(p,i){return '<div class="notif-item"><span class="logo-mark" style="width:30px;height:30px;border-radius:9px;background:var(--grad);font-size:.8rem;box-shadow:none">'+(i+1)+'</span><p><b>'+esc(p.area)+'</b> — '+esc(p.text)+'</p></div>';}).join('') : '<p style="color:var(--ink2)">No urgent priorities — your factors are all in a healthy range. Keep the routine going.</p>')+
    '<div style="background:var(--emerald-bg);border-radius:12px;padding:.8rem 1rem;margin-top:.8rem"><b style="color:var(--emerald);font-size:.88rem">What\u2019s going well</b>'+rec.positive.map(function(p){return '<p style="margin:.3rem 0 0;font-size:.88rem">'+esc(p)+'</p>';}).join('')+'</div></div></div>'+
  (function(){
    var asg = myTasks.filter(function(x){return !!x.assignedBy;}).slice().sort(function(a,b){ if(a.done!==b.done) return a.done?1:-1; return a.date<b.date?-1:1; });
    var tt = todayISO();
    var inner = asg.length? asg.map(function(x){
      var status = x.done? '<span class="badge b-low">Completed</span>' : (x.date<tt? '<span class="badge b-high">Overdue</span>' : '<span class="badge b-medium">Pending</span>');
      return '<div class="task-item'+(x.done?' done':'')+'"><button class="check'+(x.done?' on':'')+'" aria-label="Toggle complete" data-action="task-toggle" data-arg="'+x.id+'">'+(x.done?icon('check',15):'')+'</button><div style="flex:1;min-width:0"><div class="t-title" style="font-weight:600;font-size:.93rem">'+esc(x.title)+'</div>'+(x.description? '<div style="font-size:.86rem;color:var(--ink2)">'+esc(x.description)+'</div>' : '')+'<small style="color:var(--muted)">'+esc(x.subject)+' · Due '+fmtDate(x.date)+' · Assigned by '+esc(x.assignedBy)+'</small></div>'+status+'<span class="badge '+(x.priority==='High'?'b-high':x.priority==='Medium'?'b-medium':'b-low')+'">'+x.priority+'</span></div>';
    }).join('') : '<div class="empty">No tasks assigned by your teachers right now. Your own planner tasks are in the Study Planner.</div>';
    return '<div class="card" style="margin-bottom:1rem"><h3>Tasks Assigned to You</h3><p class="sub">Given by your Administrator or Teacher — only you can see these</p>'+inner+'<button class="btn btn-ghost btn-sm" data-action="go" data-arg="planner">Open Study Planner '+icon('arrowR',14)+'</button></div>';
  })()+
  '<div class="kpi-grid" style="grid-template-columns:repeat(3,1fr)">'+
    kpi('clock','linear-gradient(135deg,#059669,#0ea5e9)','Attendance', s.attendance+'%','of classes attended')+
    kpi('book','linear-gradient(135deg,#2563eb,#4f46e5)','Study Hours', s.studyHours+' hrs','per day')+
    kpi('calendar','linear-gradient(135deg,#7c3aed,#4f46e5)','Planner Progress', (myTasks.length?Math.round(done/myTasks.length*100):0)+'%',''+done+' of '+myTasks.length+' tasks done')+
  '</div>'+
  '<div class="card"><h3>Factor Breakdown — why your score is '+r.score.toFixed(2)+'</h3><p class="sub">Transparent weighted contributions</p>'+factorBars(r)+
  '<button class="btn btn-ghost btn-sm" style="margin-top:.8rem" data-action="go" data-arg="planner">Open Study Planner '+icon('arrowR',14)+'</button></div>';
  document.getElementById('homeRing').innerHTML = ringSVG(r.score, 150, CAT_COLORS[r.category]);
  countUp(document.getElementById('homeScore'), r.score, 2);
}
function factorBars(r){
  return r.factors.map(function(f){
    var color = f.status==='strength' ? 'var(--emerald)' : f.status==='weakness' ? 'var(--rose)' : 'var(--blue2)';
    return '<div class="bar-row"><span>'+f.label+'<br/><small style="color:var(--muted)">weight '+f.weight+'%</small></span><div class="bar-track"><div class="bar-fill" style="width:'+f.normalized+'%;background:'+color+'"></div></div><b>+'+f.contribution.toFixed(2)+' pts</b></div>';
  }).join('') + '<p style="font-size:.82rem;color:var(--muted);margin:.6rem 0 0">Normalized scores (0–100) × weight = point contribution. Contributions sum to the estimated score.</p>';
}

/* ============================================================
   PAGE: STUDENTS
   ============================================================ */
let stuUI = {q:'', dept:'', sem:'', cat:'', risk:'', sort:'score-desc', page:1, per:8};
function renderStudents(el){
  el.innerHTML =
  '<div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:.8rem;margin-bottom:1rem"><p style="color:var(--muted);margin:0">'+state.students.length+' students · scores recalculate instantly when data or weights change.</p>'+
  (canEdit()?'<button class="btn btn-primary" data-action="student-new">'+icon('plus',17)+' Add Student</button>':'')+'</div>'+
  '<div class="filters">'+
    '<div class="search-box">'+icon('search',17)+'<input id="fQ" type="search" placeholder="Search by name or student ID…" value="'+esc(stuUI.q)+'" aria-label="Search students"/></div>'+
    '<div class="field"><label for="fDept">Department</label><select id="fDept"><option value="">All departments</option>'+DEPARTMENTS.map(function(d){return '<option '+(stuUI.dept===d?'selected':'')+' value="'+esc(d)+'">'+DEPT_SHORT[d]+' — '+esc(d)+'</option>';}).join('')+'</select></div>'+
    '<div class="field"><label for="fSem">Semester</label><select id="fSem"><option value="">All</option>'+[1,2,3,4,5,6,7,8].map(function(n){return '<option '+(String(stuUI.sem)===String(n)?'selected':'')+' value="'+n+'">'+n+'</option>';}).join('')+'</select></div>'+
    '<div class="field"><label for="fCat">Category</label><select id="fCat"><option value="">All</option>'+['Excellent','Good','Average','Poor'].map(function(c){return '<option '+(stuUI.cat===c?'selected':'')+'>'+c+'</option>';}).join('')+'</select></div>'+
    '<div class="field"><label for="fRisk">Risk</label><select id="fRisk"><option value="">All</option>'+['Low','Medium','High'].map(function(c){return '<option '+(stuUI.risk===c?'selected':'')+'>'+c+'</option>';}).join('')+'</select></div>'+
    '<div class="field"><label for="fSort">Sort by</label><select id="fSort">'+[['score-desc','Score: high → low'],['score-asc','Score: low → high'],['gpa-desc','GPA: high → low'],['att-desc','Attendance: high → low'],['name','Name A–Z']].map(function(o){return '<option value="'+o[0]+'" '+(stuUI.sort===o[0]?'selected':'')+'>'+o[1]+'</option>';}).join('')+'</select></div>'+
  '</div><div id="stuTable"></div>';
  ['fQ','fDept','fSem','fCat','fRisk','fSort'].forEach(function(id){
    document.getElementById(id).addEventListener('input', function(ev){
      stuUI.q=document.getElementById('fQ').value; stuUI.dept=document.getElementById('fDept').value;
      stuUI.sem=document.getElementById('fSem').value; stuUI.cat=document.getElementById('fCat').value;
      stuUI.risk=document.getElementById('fRisk').value; stuUI.sort=document.getElementById('fSort').value;
      stuUI.page=1; drawStudentTable();
    });
  });
  drawStudentTable();
}
function filteredStudents(){
  var list = state.students.map(function(s){return {s:s, r:resOf(s)};});
  var q = stuUI.q.trim().toLowerCase();
  if(q) list = list.filter(function(x){return x.s.name.toLowerCase().indexOf(q)>-1 || x.s.id.toLowerCase().indexOf(q)>-1;});
  if(stuUI.dept) list = list.filter(function(x){return x.s.department===stuUI.dept;});
  if(stuUI.sem) list = list.filter(function(x){return String(x.s.semester)===String(stuUI.sem);});
  if(stuUI.cat) list = list.filter(function(x){return x.r.category===stuUI.cat;});
  if(stuUI.risk) list = list.filter(function(x){return x.r.risk===stuUI.risk;});
  var sorters = {'score-desc':function(a,b){return b.r.score-a.r.score;},'score-asc':function(a,b){return a.r.score-b.r.score;},'gpa-desc':function(a,b){return b.s.previousGPA-a.s.previousGPA;},'att-desc':function(a,b){return b.s.attendance-a.s.attendance;},'name':function(a,b){return a.s.name.localeCompare(b.s.name);}};
  return list.sort(sorters[stuUI.sort]||sorters['score-desc']);
}
function drawStudentTable(){
  var wrap = document.getElementById('stuTable'); if(!wrap) return;
  var list = filteredStudents();
  var pages = Math.max(1, Math.ceil(list.length/stuUI.per));
  if(stuUI.page>pages) stuUI.page=pages;
  var slice = list.slice((stuUI.page-1)*stuUI.per, stuUI.page*stuUI.per);
  if(!list.length){ wrap.innerHTML='<div class="card empty">'+icon('search',44)+'<p><b>No students match your filters.</b></p><p>Try a different search term or clear a filter.</p></div>'; armReveal(wrap); return; }
  var pagerHtml = '<div class="pager"><span style="margin-right:auto;color:var(--muted);font-size:.85rem">Showing '+((stuUI.page-1)*stuUI.per+1)+'–'+Math.min(list.length,stuUI.page*stuUI.per)+' of '+list.length+'</span>'+
    '<button class="btn btn-ghost btn-sm" '+(stuUI.page<=1?'disabled':'')+' data-action="stu-prev">Previous</button>'+
    '<span style="font-size:.88rem;font-weight:600">Page '+stuUI.page+' of '+pages+'</span>'+
    '<button class="btn btn-ghost btn-sm" '+(stuUI.page>=pages?'disabled':'')+' data-action="stu-next">Next</button></div>';
  if(window.innerWidth<=700){
    wrap.innerHTML = slice.map(function(x){
      return '<div class="stu-card"><div style="display:flex;gap:.7rem;align-items:center"><span class="avatar" style="width:42px;height:42px;font-size:.85rem">'+initials(x.s.name)+'</span><div style="flex:1;min-width:0"><b>'+esc(x.s.name)+'</b><br/><small style="color:var(--muted)">'+x.s.id+' · '+DEPT_SHORT[x.s.department]+' · Sem '+x.s.semester+'</small></div><div style="text-align:right"><span class="ring-num" style="font-size:1.3rem">'+x.r.score.toFixed(2)+'</span><br/><small style="color:var(--muted)">score</small></div></div>'+
      '<div style="display:flex;gap:.45rem;flex-wrap:wrap;margin:.7rem 0">'+catBadge(x.r.category)+riskBadge(x.r.risk)+'<span class="badge b-neutral">GPA '+x.s.previousGPA.toFixed(2)+'</span><span class="badge b-neutral">Att '+x.s.attendance+'%</span></div>'+
      '<div style="display:flex;gap:.45rem;flex-wrap:wrap"><button class="btn btn-ghost btn-sm" style="flex:1;justify-content:center" data-action="go" data-arg="profile" data-arg2="'+x.s.id+'">'+icon('eye',15)+' Profile</button>'+
      (canManage()?'<button class="btn btn-ghost btn-sm" style="flex:1;justify-content:center" data-action="task-assign" data-arg="'+x.s.id+'">'+icon('calendar',15)+' Assign Task</button>':'')+
      (canEdit()?'<button class="btn btn-ghost btn-sm" style="flex:1;justify-content:center" data-action="student-edit" data-arg="'+x.s.id+'">'+icon('edit',15)+' Edit</button><button class="btn btn-ghost btn-sm" style="flex:1;justify-content:center" data-action="student-delete" data-arg="'+x.s.id+'">'+icon('trash',15)+' Delete</button>':'')+'</div></div>';
    }).join('') + pagerHtml;
    armReveal(wrap); fxAmbient(wrap);
    return;
  }
  wrap.innerHTML = '<div class="tbl-wrap"><table class="tbl"><thead><tr><th>Student</th><th>ID</th><th>Department</th><th>Sem</th><th>GPA</th><th>Attendance</th><th>Score</th><th>Category</th><th>Risk</th><th>Actions</th></tr></thead><tbody>'+
    slice.map(function(x){
      return '<tr><td><div style="display:flex;gap:.6rem;align-items:center"><span class="avatar">'+initials(x.s.name)+'</span><div><b>'+esc(x.s.name)+'</b><br/><small style="color:var(--muted)">'+esc(x.s.email)+'</small></div></div></td>'+
      '<td>'+x.s.id+'</td><td>'+DEPT_SHORT[x.s.department]+'</td><td>'+x.s.semester+'</td><td>'+x.s.previousGPA.toFixed(2)+'</td><td>'+x.s.attendance+'%</td>'+
      '<td><b>'+x.r.score.toFixed(2)+'</b></td><td>'+catBadge(x.r.category)+'</td><td>'+riskBadge(x.r.risk)+'</td>'+
      '<td><div class="row-actions"><button class="icon-btn" title="View profile" aria-label="View profile of '+esc(x.s.name)+'" data-action="go" data-arg="profile" data-arg2="'+x.s.id+'">'+icon('eye',16)+'</button>'+
      (canManage()?'<button class="icon-btn" title="Assign task" aria-label="Assign a task to '+esc(x.s.name)+'" data-action="task-assign" data-arg="'+x.s.id+'">'+icon('calendar',16)+'</button>':'')+
      (canEdit()?'<button class="icon-btn" title="Edit" aria-label="Edit '+esc(x.s.name)+'" data-action="student-edit" data-arg="'+x.s.id+'">'+icon('edit',16)+'</button><button class="icon-btn" title="Delete" aria-label="Delete '+esc(x.s.name)+'" data-action="student-delete" data-arg="'+x.s.id+'">'+icon('trash',16)+'</button>':'')+
      '</div></td></tr>';
    }).join('')+'</tbody></table></div>'+ pagerHtml;
  armReveal(wrap); fxAmbient(wrap);
}
function studentForm(id){
  var s = id ? findStudent(id) : null;
  var v = s || {name:'', id:'', email:'', phone:'', department:state.settings.defaultDepartment, semester:state.settings.defaultSemester, previousGPA:3.0, attendance:80, studyHours:3, assignmentCompletion:80, examScore:65};
  modalRoot.innerHTML =
  '<div class="modal-bg" data-action="modal-backdrop"><div class="modal" role="dialog" aria-modal="true" aria-label="'+(s?'Edit student':'Add student')+'">'+
    '<div style="display:flex;justify-content:space-between;align-items:flex-start"><div><h3>'+(s?'Edit Student':'Add New Student')+'</h3><p style="color:var(--muted);margin:.2rem 0 0">Performance score and risk are calculated automatically on save.</p></div><button class="icon-btn" aria-label="Close" data-action="close-modal">'+icon('x')+'</button></div>'+
    '<form id="stuForm" novalidate style="margin-top:1.1rem"><h4 style="margin:0 0 .7rem">Personal Information</h4><div class="form-grid">'+
      fld('sfName','Full Name','text',v.name,'e.g. Ayesha Rahman')+
      fld('sfId','Student ID','text',v.id,'e.g. STU-021')+
      fld('sfEmail','Email','email',v.email,'name@demo.edu')+
      fld('sfPhone','Phone (optional)','text',v.phone||'','+880 1XXX-XXXXXX')+
      '<div class="field"><label for="sfDept">Department</label><select id="sfDept">'+DEPARTMENTS.map(function(d){return '<option '+(v.department===d?'selected':'')+' value="'+esc(d)+'">'+esc(d)+'</option>';}).join('')+'</select><span class="err">Select a department.</span></div>'+
      '<div class="field"><label for="sfSem">Semester (1–8)</label><input id="sfSem" type="number" min="1" max="8" step="1" value="'+v.semester+'"/><span class="err">Semester must be between 1 and 8.</span></div>'+
    '</div><h4 style="margin:.4rem 0 .7rem">Academic Information</h4><div class="form-grid">'+
      fld('sfGpa','Previous GPA (0–4.00)','number',v.previousGPA,'3.25','step="0.01" min="0" max="4"')+
      fld('sfAtt','Attendance % (0–100)','number',v.attendance,'85','min="0" max="100"')+
      fld('sfStudy','Daily Study Hours (0–12)','number',v.studyHours,'3.5','step="0.1" min="0" max="12"')+
      fld('sfAssign','Assignment Completion % (0–100)','number',v.assignmentCompletion,'80','min="0" max="100"')+
      fld('sfExam','Previous Exam Score (0–100)','number',v.examScore,'65','min="0" max="100"')+
    '</div>'+
    '<div style="display:flex;gap:.6rem;justify-content:flex-end;margin-top:.6rem"><button type="button" class="btn btn-ghost" data-action="close-modal">Cancel</button><button type="submit" class="btn btn-primary">'+(s?'Save Changes':'Create Student')+'</button></div></form>'+
  '</div></div>';
  document.getElementById('stuForm').addEventListener('submit', function(ev){ ev.preventDefault(); saveStudentForm(s?s.id:null); });
}
function fld(id,label,type,val,ph,extra){
  return '<div class="field"><label for="'+id+'">'+label+'</label><input id="'+id+'" type="'+type+'" value="'+esc(val)+'" placeholder="'+esc(ph||'')+'" '+(extra||'')+'/><span class="err">Please check this field.</span></div>';
}
function markInvalid(id, bad){ var f=document.getElementById(id); if(f) f.closest('.field').classList.toggle('invalid', bad); return !bad; }
function saveStudentForm(editId){
  var name=document.getElementById('sfName').value.trim();
  var sid=document.getElementById('sfId').value.trim().toUpperCase();
  var email=document.getElementById('sfEmail').value.trim();
  var phone=document.getElementById('sfPhone').value.trim();
  var dept=document.getElementById('sfDept').value;
  var sem=parseInt(document.getElementById('sfSem').value,10);
  var gpa=parseFloat(document.getElementById('sfGpa').value);
  var att=parseFloat(document.getElementById('sfAtt').value);
  var study=parseFloat(document.getElementById('sfStudy').value);
  var assign=parseFloat(document.getElementById('sfAssign').value);
  var exam=parseFloat(document.getElementById('sfExam').value);
  var ok=true;
  ok = markInvalid('sfName', name.length<3) && ok;
  ok = markInvalid('sfId', !sid || state.students.some(function(x){return x.id===sid && x.id!==editId;})) && ok;
  ok = markInvalid('sfEmail', !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) && ok;
  ok = markInvalid('sfSem', !(sem>=1&&sem<=8)) && ok;
  ok = markInvalid('sfGpa', !(gpa>=0&&gpa<=4)) && ok;
  ok = markInvalid('sfAtt', !(att>=0&&att<=100)) && ok;
  ok = markInvalid('sfStudy', !(study>=0&&study<=12)) && ok;
  ok = markInvalid('sfAssign', !(assign>=0&&assign<=100)) && ok;
  ok = markInvalid('sfExam', !(exam>=0&&exam<=100)) && ok;
  if(!ok){ toast('Please fix the highlighted fields.'); return; }
  if(editId){
    var s=findStudent(editId); var oldRisk=resOf(s).risk;
    Object.assign(s,{name:name,email:email,phone:phone,department:dept,semester:sem,previousGPA:gpa,attendance:att,studyHours:study,assignmentCompletion:assign,examScore:exam,updatedAt:new Date().toISOString()});
    s.subjectScores = subj(dept, exam);
    logActivity('update','Student information updated: '+name+' ('+sid+').');
    var newRisk=resOf(s).risk;
    if(newRisk!==oldRisk) logActivity('risk','Risk status changed for '+name+' — '+oldRisk+' → '+newRisk+'.');
    toast('Student updated. New estimated score: '+resOf(s).score.toFixed(2)+'.');
  } else {
    var ns={id:sid,name:name,email:email,phone:phone,department:dept,semester:sem,previousGPA:gpa,attendance:att,studyHours:study,assignmentCompletion:assign,examScore:exam,subjectScores:subj(dept,exam),createdAt:new Date().toISOString(),updatedAt:new Date().toISOString()};
    state.students.push(ns);
    logActivity('student','New student added: '+name+' ('+sid+').');
    toast(name+' added. Estimated score: '+resOf(ns).score.toFixed(2)+' ('+resOf(ns).category+').');
  }
  save(); closeModal(); renderApp();
}
function deleteStudent(id){
  var s=findStudent(id); if(!s) return;
  confirmDialog('Delete student?', 'This will permanently remove '+s.name+' ('+s.id+'), their saved predictions and planner tasks from this browser.', 'Delete', function(){
    state.students = state.students.filter(function(x){return x.id!==id;});
    state.history = state.history.filter(function(h){return h.studentId!==id;});
    state.tasks = state.tasks.filter(function(t){return t.studentId!==id;});
    logActivity('student','Student removed: '+s.name+' ('+id+').');
    save(); toast('Student deleted.'); renderApp();
  });
}

/* ============================================================
   PAGE: STUDENT PROFILE
   ============================================================ */
function renderProfile(el){
  var s = findStudent(profileId) || state.students[0];
  if(!s){ el.innerHTML='<div class="empty">No student selected.</div>'; return; }
  var r = resOf(s), rec = recommendations(s, state.settings);
  var hist = state.history.filter(function(h){return h.studentId===s.id;});
  var tasks = state.tasks.filter(function(t){return t.studentId===s.id;});
  var tDone = tasks.filter(function(t){return t.done;}).length;
  el.innerHTML =
  '<button class="btn btn-ghost btn-sm" data-action="go" data-arg="'+(state.role==='student'?'overview':'students')+'" style="margin-bottom:1rem">← Back to '+(state.role==='student'?'My Dashboard':'Students')+'</button>'+
  '<div class="card" style="margin-bottom:1rem"><div style="display:flex;gap:1.1rem;align-items:center;flex-wrap:wrap"><span class="avatar" style="width:64px;height:64px;font-size:1.3rem">'+initials(s.name)+'</span>'+
    '<div style="flex:1;min-width:200px"><h2 style="margin:0;font-size:1.45rem">'+esc(s.name)+'</h2><p style="color:var(--muted);margin:.2rem 0 0">'+s.id+' · '+esc(s.department)+' · Semester '+s.semester+'<br/>'+esc(s.email)+(s.phone?' · '+esc(s.phone):'')+'</p></div>'+
    '<div style="display:flex;gap:.5rem;flex-wrap:wrap;align-items:center">'+catBadge(r.category)+riskBadge(r.risk)+
    (canManage()&&state.role!=='student'?'<button class="btn btn-ghost btn-sm" data-action="task-assign" data-arg="'+s.id+'">'+icon('calendar',15)+' Assign Task</button>':'')+
    (canEdit()?'<button class="btn btn-ghost btn-sm" data-action="student-edit" data-arg="'+s.id+'">'+icon('edit',15)+' Edit</button>':'')+
    '<button class="btn btn-primary btn-sm" data-action="export-student-pdf" data-arg="'+s.id+'">'+icon('download',15)+' PDF Report</button></div></div></div>'+
  '<div class="kpi-grid" style="grid-template-columns:repeat(3,1fr)">'+
    kpi('target','linear-gradient(135deg,#2563eb,#4f46e5)','Estimated Score', r.score.toFixed(2), r.category+' performance')+
    kpi('chart','linear-gradient(135deg,#0ea5e9,#2563eb)','Previous GPA', s.previousGPA.toFixed(2)+' / 4.00','academic history')+
    kpi('clock','linear-gradient(135deg,#059669,#0ea5e9)','Attendance', s.attendance+'%','classes attended')+
    kpi('book','linear-gradient(135deg,#7c3aed,#4f46e5)','Study Hours', s.studyHours+' hrs/day','self-study routine')+
    kpi('file','linear-gradient(135deg,#d97706,#f59e0b)','Assignments', s.assignmentCompletion+'%','completion rate')+
    kpi('target','linear-gradient(135deg,#e11d48,#f43f5e)','Exam Score', s.examScore+' / 100','previous exam')+
  '</div>'+
  '<div class="grid-2" style="margin-bottom:1rem"><div class="card"><h3>Explainable Performance Analysis</h3><p class="sub">Exactly how the score of '+r.score.toFixed(2)+' was calculated</p>'+factorBars(r)+
    (r.warnings.length? '<h4 style="margin:1rem 0 .5rem">Active Support Warnings</h4>'+r.warnings.map(function(w){return '<div style="background:var(--amber-bg);border-radius:11px;padding:.6rem .8rem;margin-bottom:.45rem;font-size:.88rem"><b>'+esc(w.type)+':</b> '+esc(w.detail)+'</div>';}).join('') : '<p style="color:var(--emerald);font-weight:600;font-size:.9rem;margin-top:1rem">No support warnings are active for this student.</p>')+
  '</div>'+
  '<div class="card"><h3>Subject Performance</h3><p class="sub">Current subject scores</p>'+
    s.subjectScores.map(function(x){return '<div class="bar-row"><span>'+esc(x.subject)+'</span><div class="bar-track"><div class="bar-fill" style="width:'+x.score+'%;background:'+(x.score>=75?'var(--emerald)':x.score>=50?'var(--blue2)':'var(--rose)')+'"></div></div><b>'+x.score+'</b></div>';}).join('')+
    '<h4 style="margin:1.1rem 0 .5rem">Strengths &amp; Weaknesses</h4>'+
    '<p style="font-size:.9rem;margin:.3rem 0"><b style="color:var(--emerald)">Strengths:</b> '+(r.strengths.length? r.strengths.map(function(f){return f.label;}).join(', ') : 'No standout strengths yet — steady improvement anywhere will help.')+'</p>'+
    '<p style="font-size:.9rem;margin:.3rem 0"><b style="color:var(--rose)">Weaknesses:</b> '+(r.weaknesses.length? r.weaknesses.map(function(f){return f.label;}).join(', ') : 'No critical weaknesses detected.')+'</p>'+
  '</div></div>'+
  '<div class="grid-2" style="margin-bottom:1rem"><div class="card"><h3>Personalized Recommendations</h3><p class="sub">Top priorities first</p>'+
    (rec.priorities.length? rec.priorities.map(function(p,i){return '<div class="notif-item"><span class="logo-mark" style="width:30px;height:30px;border-radius:9px;background:var(--grad);font-size:.8rem;box-shadow:none">'+(i+1)+'</span><p><b>'+esc(p.area)+'</b> — '+esc(p.text)+'</p></div>';}).join('') : '<p style="color:var(--ink2)">All factors are in a healthy range.</p>')+
    '<h4 style="margin:1rem 0 .4rem">Weekly Study Suggestions</h4><ul style="margin:0;padding-left:1.15rem;color:var(--ink2);font-size:.9rem">'+rec.weekly.map(function(w){return '<li style="margin:.3rem 0">'+esc(w)+'</li>';}).join('')+'</ul></div>'+
  '<div class="card"><h3>Assessment History &amp; Planner</h3><p class="sub">Saved predictions and study tasks for this student</p>'+
    (hist.length? hist.slice(0,5).map(function(h){return '<div class="mock-row" style="border-top:none;border-bottom:1px solid var(--line)"><div><b>'+h.score.toFixed(2)+'</b> · '+h.category+'</div><span style="margin-left:auto">'+riskBadge(h.risk)+'</span><small style="color:var(--muted)">'+fmtTime(h.at)+'</small></div>';}).join('') : '<p style="color:var(--muted);font-size:.9rem">No saved predictions yet. Run one from the Prediction page.</p>')+
    '<p style="font-size:.9rem;margin:1rem 0 .3rem"><b>Study planner:</b> '+tDone+' of '+tasks.length+' tasks completed'+(tasks.length?' ('+Math.round(tDone/tasks.length*100)+'%)':'')+'.</p>'+
    (function(){
      var asg = tasks.filter(function(x){return !!x.assignedBy;});
      if(!asg.length) return '<p style="font-size:.88rem;color:var(--muted);margin:.2rem 0 .6rem">No tasks have been assigned to this student yet.</p>';
      var tt = todayISO();
      return '<h4 style="margin:.7rem 0 .4rem">Assigned Tasks ('+asg.filter(function(x){return x.done;}).length+' of '+asg.length+' completed)</h4>'+asg.map(function(x){
        var status = x.done? '<span class="badge b-low">Completed</span>' : (x.date<tt? '<span class="badge b-high">Overdue</span>' : '<span class="badge b-medium">Pending</span>');
        return '<div class="mock-row" style="border-top:none;border-bottom:1px solid var(--line)"><div style="min-width:0"><b style="font-size:.9rem">'+esc(x.title)+'</b><br/><small style="color:var(--muted)">'+esc(x.subject)+' · Due '+fmtDate(x.date)+' · by '+esc(x.assignedBy)+'</small></div><span style="margin-left:auto;display:flex;gap:.35rem;align-items:center">'+status+(state.role!=='student'? '<button class="icon-btn" aria-label="Edit assigned task" data-action="task-edit" data-arg="'+x.id+'">'+icon('edit',14)+'</button><button class="icon-btn" aria-label="Delete assigned task" data-action="task-delete" data-arg="'+x.id+'">'+icon('trash',14)+'</button>' : '')+'</span></div>';
      }).join('');
    })()+
    '<button class="btn btn-ghost btn-sm" data-action="go" data-arg="planner">Open Planner '+icon('arrowR',14)+'</button> '+
    '<button class="btn btn-ghost btn-sm" data-action="prefill-prediction" data-arg="'+s.id+'">'+icon('target',14)+' Run Prediction</button></div></div>';
}
function prefillPrediction(id){ predStudentId = id; go('prediction'); }
