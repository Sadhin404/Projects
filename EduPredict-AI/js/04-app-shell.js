"use strict";
/* ============================================================
   ROUTER + LANDING + LOGIN + APP SHELL
   ============================================================ */
let view = {name:'landing'};           // landing | app
let page = 'overview';                  // app page key
let profileId = null;
let notifOpen = false;
const app = document.getElementById('app');
const modalRoot = document.getElementById('modal-root');

const NAV = [
  {key:'overview', label:'Overview', icon:'home'},
  {key:'students', label:'Students', icon:'users'},
  {key:'prediction', label:'Performance Prediction', icon:'target'},
  {key:'whatif', label:'What-If Simulator', icon:'flask'},
  {key:'risk', label:'Risk Analysis', icon:'alert'},
  {key:'analytics', label:'Analytics & Reports', icon:'chart'},
  {key:'planner', label:'Study Planner', icon:'calendar'},
  {key:'cgpa', label:'CGPA Calculator', icon:'scale'},
  {key:'history', label:'Activity History', icon:'history'},
  {key:'settings', label:'Settings', icon:'settings'}
];
const PAGE_TITLES = {overview:'Overview', students:'Students', prediction:'Performance Prediction', whatif:'What-If Scenario Simulator', risk:'Academic Risk Analysis', analytics:'Analytics & Reports', planner:'Study Planner', cgpa:'CGPA Calculator', history:'Activity History', settings:'Settings', profile:'Student Profile', methodology:'Methodology & Transparency'};
function canEdit(){ return state.role==='admin'; }
function canManage(){ return state.role==='admin' || state.role==='teacher'; }

function go(p, param){
  page = p; if(param) profileId = param;
  notifOpen = false;
  renderApp();
  var c = document.querySelector('.content'); if(c) c.scrollTop = 0; window.scrollTo(0,0);
  var sb = document.querySelector('.sidebar'); if(sb) sb.classList.remove('open');
  var db = document.querySelector('.drawer-bg'); if(db) db.remove();
}
function openDrawer(){
  var sb=document.querySelector('.sidebar'); sb.classList.add('open');
  if(document.querySelector('.drawer-bg')) return;
  var d=document.createElement('div'); d.className='drawer-bg'; d.onclick=closeDrawer; document.body.appendChild(d);
}
function closeDrawer(){ var sb=document.querySelector('.sidebar'); if(sb) sb.classList.remove('open'); var db=document.querySelector('.drawer-bg'); if(db) db.remove(); }

/* ---------------- notifications (derived from real data) ---------------- */
function buildNotifications(){
  var notes = [];
  state.students.forEach(function(s){
    var r = resOf(s);
    if(r.risk==='High') notes.push({icon:'alert', color:'var(--rose)', title:'High academic risk indicator', text:s.name+' ('+s.id+') has an estimated score of '+r.score.toFixed(2)+'. Early support is recommended.', at:s.updatedAt});
    else if(s.attendance < state.settings.thresholds.attendanceWarn) notes.push({icon:'clock', color:'var(--amber)', title:'Attendance below warning threshold', text:s.name+' is at '+s.attendance+'% attendance.', at:s.updatedAt});
  });
  var t = todayISO();
  state.tasks.forEach(function(tsk){
    if(!tsk.done && tsk.date < t){ var st=findStudent(tsk.studentId); notes.push({icon:'calendar', color:'var(--amber)', title:'Study task overdue', text:'"'+tsk.title+'"'+(st?' for '+st.name:'')+' was due '+fmtDate(tsk.date)+'.', at:tsk.date+'T09:00:00'}); }
  });
  state.tasks.forEach(function(tsk){
    if(!tsk.assignedBy) return;
    var st=findStudent(tsk.studentId);
    if(state.role==='student' && tsk.studentId!==state.myStudentId) return;
    if(tsk.done){ notes.push({icon:'check', color:'var(--emerald)', title:'Assigned task completed', text:'"'+tsk.title+'"'+(st?' by '+st.name:'')+' is done.', at:tsk.completedAt||tsk.date+'T09:00:00'}); }
    else { notes.push({icon:'target', color:'var(--blue2)', title:'Assigned task pending', text:'"'+tsk.title+'"'+(st?' for '+st.name:'')+' — due '+fmtDate(tsk.date)+' (assigned by '+tsk.assignedBy+').', at:tsk.assignedAt||tsk.date+'T09:00:00'}); }
  });
  state.activities.slice(0,4).forEach(function(a){ notes.push({icon: a.type==='report'?'file':(a.type==='risk'?'alert':(a.type==='task'?'calendar':'bell')), color:'var(--blue2)', title:'Activity', text:a.text, at:a.at}); });
  return notes.slice(0,12);
}

/* ---------------- LANDING ---------------- */
function renderLanding(){
  view = {name:'landing'};
  /* The drawer backdrop lives on <body>, outside #app — clear any leftover
     from a previous app screen (e.g. sign-out with the drawer open), or it
     would sit over the landing page and swallow the first tap on it. */
  document.querySelectorAll('.drawer-bg').forEach(function(d){ d.remove(); });
  var feats = [
    {icon:'target', c:'linear-gradient(135deg,#2563eb,#4f46e5)', t:'Student Performance Prediction', d:'A transparent weighted scoring engine estimates each student\u2019s performance from GPA, attendance, study hours, assignments and exam results.'},
    {icon:'alert', c:'linear-gradient(135deg,#e11d48,#f59e0b)', t:'Academic Risk Detection', d:'Students who may need support are surfaced early with clear warning signals — attendance, exam, assignment and study-habit indicators.'},
    {icon:'scale', c:'linear-gradient(135deg,#0ea5e9,#2563eb)', t:'Explainable Analytics', d:'Every score is fully explainable: see each factor\u2019s normalized value, weight and exact point contribution. No black box.'},
    {icon:'light', c:'linear-gradient(135deg,#059669,#0ea5e9)', t:'Personalized Recommendations', d:'Deterministic rules turn weak factors into concrete next steps, top-three priorities and a weekly study plan for each student.'},
    {icon:'trend', c:'linear-gradient(135deg,#7c3aed,#4f46e5)', t:'Performance Tracking', d:'Saved assessments build a history per student, so progress — or decline — is visible over time, not guessed.'},
    {icon:'file', c:'linear-gradient(135deg,#1d4ed8,#0ea5e9)', t:'Academic Reporting', d:'Generate branded PDF reports for individuals, classes, departments and risk reviews, plus CSV export and import.'}
  ];
  var mockBars = [55,72,48,86,64,95,78,58,88,70,92,66].map(function(h,i){return '<i style="height:'+h+'%;animation-delay:'+(i*0.07)+'s"></i>';}).join('');
  app.innerHTML =
  '<header class="nav"><div class="nav-in">'+
    '<a class="logo" href="#" data-action="scroll-top"><span class="logo-mark">'+icon('grad',21)+'</span>EduPredict&nbsp;AI</a>'+
    '<nav class="nav-links" id="navLinks">'+
      '<a href="#" data-action="scroll-top">Home</a><a href="#features">Features</a><a href="#how">How It Works</a><a href="#about">About us</a>'+
      '<button class="btn btn-ghost btn-sm" data-action="theme"><span id="themeIco" style="display:inline-flex">'+icon(document.documentElement.getAttribute('data-theme')==='dark'?'sun':'moon',16)+'</span> Theme</button>'+
      '<button class="btn btn-ghost" data-action="login">Sign In</button>'+
      '<button class="btn btn-primary" data-action="open-cgpa">'+icon('scale',16)+' CGPA Calculator</button>'+
    '</nav>'+
    '<button class="icon-btn nav-burger" aria-label="Open menu" data-action="nav-toggle">'+icon('menu')+'</button>'+
  '</div></header>'+

  '<section class="hero"><div class="hero-grid-bg"></div><div class="wrap hero-in">'+
    '<div class="reveal in">'+
    '<h1>Predict Performance.<br/>Identify Risks.<br/><span class="grad-text">Empower Students.</span></h1>'+
    '<p class="lead">Transform academic data into meaningful insights with intelligent performance analytics and personalized academic recommendations.</p>'+
    '<div class="hero-cta"><button class="btn btn-primary" style="padding:.8rem 1.5rem;font-size:1rem" data-action="login">Explore Dashboard '+icon('arrowR',18)+'</button>'+
    '<a class="btn btn-ghost" style="padding:.8rem 1.5rem;font-size:1rem" href="#features">Discover Features</a></div>'+
    '</div>'+
    '<div class="mock reveal in reveal-d1" aria-hidden="true"><div class="mock-head"><i style="background:#f87171"></i><i style="background:#fbbf24"></i><i style="background:#34d399"></i><span style="margin-left:.4rem;font-size:.8rem;color:var(--muted);font-weight:600">EduPredict AI — Overview</span></div>'+
      '<div class="mock-kpis"><div class="mock-kpi"><b data-count="20">0</b><span>Students</span></div><div class="mock-kpi"><b><span data-count="69.2" data-dec="1">0</span></b><span>Avg. Score</span></div><div class="mock-kpi"><b data-count="6">0</b><span>High Risk</span></div></div>'+
      '<div class="mock-bars">'+mockBars+'</div>'+
      '<div class="mock-row"><span class="avatar">AR</span><span style="font-weight:600">Ayesha Rahman</span><span class="badge b-excellent" style="margin-left:auto">Excellent · 94.59</span></div>'+
      '<div class="mock-row"><span class="avatar" style="background:linear-gradient(135deg,#e11d48,#f59e0b)">NI</span><span style="font-weight:600">Naimul Islam</span><span class="badge b-high" style="margin-left:auto">High Risk · 38.18</span></div>'+
    '</div>'+
  '</div></section>'+

  '<div class="wrap"><div class="stats-band">'+
    '<div class="stat-card reveal"><b data-count="20">0</b><span>Demo Students</span></div>'+
    '<div class="stat-card reveal reveal-d1"><b>4</b><span>Performance Categories</span></div>'+
    '<div class="stat-card reveal reveal-d2"><b data-count="3">0</b><span>User Roles</span></div>'+
    '<div class="stat-card reveal reveal-d3"><b>Real-time</b><span>Rule-Based Analysis</span></div>'+
  '</div></div>'+

  '<section class="block" id="features"><div class="wrap"><div class="sec-head reveal"><span class="pill">Platform Features</span><h2>Everything a department needs to spot trouble early</h2><p>Six focused modules built on one transparent scoring model — every number on every screen is calculated live from the same student data.</p></div>'+
  '<div class="feat-grid">'+ feats.map(function(f,i){return '<article class="feat reveal reveal-d'+(i%3)+'"><div class="ficon" style="background:'+f.c+'">'+icon(f.icon,24)+'</div><h3>'+f.t+'</h3><p>'+f.d+'</p></article>';}).join('') +'</div></div></section>'+

  '<section class="block" id="how" style="background:var(--surface);border-top:1px solid var(--line);border-bottom:1px solid var(--line)"><div class="wrap"><div class="sec-head reveal"><span class="pill">How It Works</span><h2>From raw marks to a support plan in four steps</h2></div>'+
  '<div class="steps">'+
    [['01','Enter Student Information','Add a student with GPA, attendance, study hours, assignment completion and previous exam score.'],['02','Analyze Academic Data','Each factor is normalized to 0–100 and combined with fixed, visible weights — GPA 30%, attendance 20%, study 15%, assignments 15%, exam 20%.'],['03','Generate Performance Insights','Get an estimated score, a performance category, an academic risk indicator and a factor-by-factor explanation.'],['04','Improve Academic Performance','Follow personalized recommendations, test changes in the What-If simulator, and plan study tasks.']].map(function(s,i){return '<div class="step reveal reveal-d'+i+'"><div class="num">'+s[0]+'</div><h3>'+s[1]+'</h3><p>'+s[2]+'</p></div>';}).join('')+
  '</div></div></section>'+

  '<section class="block" id="benefits"><div class="wrap"><div class="sec-head reveal"><span class="pill">Who It Helps</span><h2>Built for the whole academic team</h2></div><div class="bene-grid">'+
    '<div class="bene reveal" style="background:linear-gradient(140deg,#1d4ed8,#2563eb)"><h3>For Students</h3><p>See exactly where you stand and what to fix first.</p><ul><li>Personal performance dashboard</li><li>What-If simulator for goal setting</li><li>Study planner with progress tracking</li></ul></div>'+
    '<div class="bene reveal reveal-d1" style="background:linear-gradient(140deg,#4f46e5,#7c3aed)"><h3>For Teachers</h3><p>Find the students who need you — before results day.</p><ul><li>Class-wide risk monitoring</li><li>Explainable per-student breakdowns</li><li>One-click PDF reports</li></ul></div>'+
    '<div class="bene reveal reveal-d2" style="background:linear-gradient(140deg,#0369a1,#0ea5e9)"><h3>For Administrators</h3><p>Department-level visibility with full data control.</p><ul><li>Department &amp; semester analytics</li><li>Adjustable scoring weights</li><li>CSV import / export &amp; data reset</li></ul></div>'+
  '</div></div></section>'+

  '<section class="block" id="about" style="background:var(--surface);border-top:1px solid var(--line)"><div class="wrap"><div class="sec-head reveal"><span class="pill">About Us</span><h2>Built to help every student get support before results day</h2></div>'+
  '<div class="about-grid">'+
    '<div class="about-copy reveal"><p><b>EduPredict AI</b> is an academic analytics platform that turns everyday student data — GPA, attendance, study hours, assignment completion and exam results — into a clear, explainable performance picture for a whole department.</p>'+
    '<p>Instead of waiting for final results, teachers and administrators can see early on who is thriving, who is slipping, and exactly which factor is pulling a score down. Students get the same transparency: their own dashboard, the reasons behind their score, and concrete steps to improve it.</p>'+
    '<p>Every figure comes from a transparent weighted scoring model, so any number on any screen can be traced back to the inputs that created it — and tested in the What-If simulator before a study plan is put into action.</p></div>'+
    '<div class="about-points reveal reveal-d1"><h3>What the platform does</h3><ul>'+
      '<li>'+icon('check')+'<span>Estimates a performance score and category for every student</span></li>'+
      '<li>'+icon('check')+'<span>Explains each score factor by factor — no black box</span></li>'+
      '<li>'+icon('check')+'<span>Flags academic risk early with clear warning signals</span></li>'+
      '<li>'+icon('check')+'<span>Builds personalized recommendations and study plans</span></li>'+
      '<li>'+icon('check')+'<span>Compares scenarios in the What-If simulator</span></li>'+
      '<li>'+icon('check')+'<span>Produces PDF reports and CSV exports for reviews</span></li>'+
    '</ul></div>'+
  '</div>'+
  '<div class="team-head reveal"><span class="pill">Our Team</span><h3>The people behind EduPredict AI</h3><p>Designed and built by three CSE students of First Capital University of Bangladesh.</p></div>'+
  '<div class="team-grid">'+
    '<article class="card team-card reveal"><div class="team-photo"><img src="assets/team/member-1.jpg" alt="Portrait of Shimul Kumar" loading="lazy" width="640" height="533"><span class="team-batch">Batch 27th · Spring-2023</span></div><div class="team-body"><h3>Shimul Kumar</h3><p class="team-prog">B.Sc. in CSE</p><p class="team-uni">First Capital University of Bangladesh</p><dl class="team-meta"><div><dt>Batch</dt><dd>27th (Spring-2023)</dd></div><div><dt>Student ID</dt><dd>0572310005101023</dd></div></dl></div></article>'+
    '<article class="card team-card reveal reveal-d1"><div class="team-photo"><img src="assets/team/member-2.jpg" alt="Portrait of Ashik Mahmud" loading="lazy" width="640" height="533"><span class="team-batch">Batch 28th · Summer-2023</span></div><div class="team-body"><h3>Ashik Mahmud</h3><p class="team-prog">B.Sc. in CSE</p><p class="team-uni">First Capital University of Bangladesh</p><dl class="team-meta"><div><dt>Batch</dt><dd>28th (Summer-2023)</dd></div><div><dt>Student ID</dt><dd>0572320005101043</dd></div></dl></div></article>'+
    '<article class="card team-card reveal reveal-d2"><div class="team-photo"><img src="assets/team/member-3.jpg" alt="Portrait of Gour Nath Sheel" loading="lazy" width="640" height="533"><span class="team-batch">Batch 27th · Spring-2023</span></div><div class="team-body"><h3>Gour Nath Sheel</h3><p class="team-prog">B.Sc. in CSE</p><p class="team-uni">First Capital University of Bangladesh</p><dl class="team-meta"><div><dt>Batch</dt><dd>27th (Spring-2023)</dd></div><div><dt>Student ID</dt><dd>0572310005101006</dd></div></dl></div></article>'+
  '</div></div></section>'+

  '<footer class="site"><div class="wrap"><div class="foot-grid">'+
    '<div><a class="logo" href="#" data-action="scroll-top" style="margin-bottom:.7rem"><span class="logo-mark">'+icon('grad',21)+'</span>EduPredict AI</a><p>Logic-Driven Student Performance Prediction and Academic Risk Analysis System. A rule-based academic analytics demonstration that runs entirely in the browser.</p></div>'+
    '<div><h4>Platform</h4><a href="#features">Features</a><a href="#how">How It Works</a><a href="#about">About Us</a><a href="#benefits">Benefits</a></div>'+
    '<div><h4>Access</h4><a href="#" data-action="login">Sign In</a><a href="#" data-action="login">Explore Dashboard</a><a href="#" data-action="login" data-arg="teacher">Teacher Demo</a><a href="#" data-action="login" data-arg="student">Student Demo</a></div>'+
    '<div><h4>Project</h4><p style="margin:0">Static web application</p><a href="mailto:edupredict@demo.edu" style="margin-top:.5rem">Contact: edupredict@demo.edu</a></div>'+
  '</div><p style="border-top:1px solid var(--line);margin-top:2rem;padding-top:1.2rem;color:var(--muted);font-size:.85rem">© 2026 EduPredict AI — Academic demonstration project.</p></div></footer>';

  initReveal(); initCounters();
}
function initReveal(){
  /* Progressive-enhancement reveal: elements render visible; the animation
     engine (defined later in the file) arms the ones below the fold and
     reveals them with a fade + rise + blur-clear as they scroll in. */
  initAnims(document.getElementById('app'));
}
function initCounters(){
  document.querySelectorAll('[data-count]').forEach(function(el){
    var target = parseFloat(el.getAttribute('data-count')), dec = parseInt(el.getAttribute('data-dec')||'0',10);
    var done=false;
    var io = new IntersectionObserver(function(en){ if(en[0].isIntersecting && !done){ done=true; countUp(el, target, dec); io.disconnect(); } },{threshold:.4});
    io.observe(el);
  });
}
function toggleTheme(){
  var dark = document.documentElement.getAttribute('data-theme')==='dark';
  state.settings.theme = dark ? 'light' : 'dark'; save(); applyTheme(); fxThemeAnim();
  var ti = document.getElementById('themeIco'); if(ti) ti.innerHTML = icon(dark ? 'moon' : 'sun', 16);
  if(view.name==='app') renderApp();
  toast((dark?'Light':'Dark')+' theme applied.');
}

/* ---------------- LOGIN (demo roles) ---------------- */
function showLogin(preselect){
  var role = preselect || 'admin';
  modalRoot.innerHTML =
  '<div class="modal-bg" data-action="modal-backdrop"><div class="modal" role="dialog" aria-modal="true" aria-label="Demo sign in" style="max-width:760px">'+
    '<div style="display:flex;justify-content:space-between;align-items:flex-start"><div><h3 style="font-size:1.35rem">Welcome to EduPredict AI</h3><p style="color:var(--muted);margin:.2rem 0 0">Choose a demonstration role to enter the workspace.</p></div><button class="icon-btn" aria-label="Close" data-action="close-modal">'+icon('x')+'</button></div>'+
    '<div class="role-cards" style="margin:1.3rem 0" id="roleCards">'+
      roleCard('admin','shield','Administrator','Full access: manage students, run analysis, configure scoring weights and settings, export everything.')+
      roleCard('teacher','book','Teacher','View and analyze students, identify who needs support, generate reports. Cannot delete students or change settings.')+
      roleCard('student','grad','Student','A personal view: your own dashboard, records, recommendations, simulator and study planner.')+
    '</div>'+
    '<div class="field" id="studentPickWrap" style="display:'+(role==='student'?'block':'none')+'"><label for="loginStudent">Continue as which demo student?</label><select id="loginStudent">'+
      state.students.map(function(s){return '<option value="'+s.id+'">'+esc(s.name)+' — '+s.id+' ('+DEPT_SHORT[s.department]+', Sem '+s.semester+')</option>';}).join('')+
    '</select></div>'+
    '<button class="btn btn-primary" style="width:100%;justify-content:center;padding:.8rem" data-action="do-login">Enter Dashboard '+icon('arrowR',17)+'</button>'+
  '</div></div>';
  selectRole(role);
}
function roleCard(r, ic, t, d){
  return '<button type="button" class="role-card" data-role="'+r+'" data-action="select-role" data-arg="'+r+'"><span class="logo-mark" style="margin-bottom:.8rem">'+icon(ic,20)+'</span><h3 style="margin:0 0 .35rem">'+t+'</h3><p style="margin:0;color:var(--ink2);font-size:.88rem">'+d+'</p></button>';
}
let loginRole = 'admin';
function selectRole(r){
  loginRole = r;
  document.querySelectorAll('#roleCards .role-card').forEach(function(c){ c.classList.toggle('sel', c.getAttribute('data-role')===r); });
  var w = document.getElementById('studentPickWrap'); if(w) w.style.display = r==='student' ? 'block' : 'none';
}
function doLogin(){
  state.role = loginRole;
  if(loginRole==='student'){ var sel=document.getElementById('loginStudent'); state.myStudentId = sel ? sel.value : (state.students[0]&&state.students[0].id); }
  save(); closeModal();
  view = {name:'app'}; page = 'overview'; profileId=null;
  renderApp();
  toast('Signed in as '+(loginRole==='admin'?'Administrator':loginRole==='teacher'?'Teacher':'Student')+' (demo role).');
}
function logout(){ state.role=null; state.myStudentId=null; save(); renderLanding(); window.scrollTo(0,0); }
function closeModal(){ modalRoot.innerHTML=''; }
function confirmDialog(title, text, actionLabel, fn){
  modalRoot.innerHTML = '<div class="modal-bg" data-action="modal-backdrop"><div class="modal" role="alertdialog" aria-modal="true" style="max-width:440px">'+
    '<h3>'+esc(title)+'</h3><p style="color:var(--ink2)">'+esc(text)+'</p>'+
    '<div style="display:flex;gap:.6rem;justify-content:flex-end;margin-top:1.2rem"><button class="btn btn-ghost" data-action="close-modal">Cancel</button><button class="btn btn-danger" id="confirmBtn">'+esc(actionLabel)+'</button></div></div></div>';
  document.getElementById('confirmBtn').onclick = function(){ closeModal(); fn(); };
}

/* ---------------- APP SHELL ---------------- */
function roleLabel(){ return state.role==='admin'?'Administrator':state.role==='teacher'?'Teacher':'Student'; }
function renderApp(){
  view = {name:'app'};
  document.querySelectorAll('.drawer-bg').forEach(function(d){ d.remove(); });
  var me = state.role==='student' ? findStudent(state.myStudentId) : null;
  var notes = buildNotifications();
  var navHtml = NAV.filter(function(n){
    if(state.role==='student' && (n.key==='students'||n.key==='risk'||n.key==='settings'||n.key==='history')) return false;
    if(state.role==='teacher' && n.key==='settings') return false;
    return true;
  }).map(function(n){
    return '<button class="side-link'+(page===n.key||(n.key==='students'&&page==='profile')?' active':'')+'" data-action="go" data-arg="'+n.key+'">'+icon(n.icon,19)+' '+n.label+'</button>';
  }).join('');
  app.innerHTML =
  '<div class="shell">'+
    '<aside class="sidebar" aria-label="Main navigation">'+
      '<a class="logo" href="#" data-action="logout" title="Back to homepage" aria-label="EduPredict AI — back to homepage" style="padding:.2rem .4rem .9rem"><span class="logo-mark">'+icon('grad',21)+'</span>EduPredict AI</a>'+
      '<nav class="side-nav" aria-label="Sections">'+
      navHtml +
      (state.role!=='student' ? '<button class="side-link" data-action="go" data-arg="methodology">'+icon('scale',19)+' Methodology</button>' : '')+
      '</nav>'+
      '<div class="side-role"><div style="display:flex;align-items:center;gap:.6rem"><span class="avatar">'+(me?initials(me.name):roleLabel()[0])+'</span><div style="min-width:0"><b style="font-size:.88rem;display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">'+(me?esc(me.name):roleLabel()+' Demo')+'</b><small style="color:var(--muted)">'+roleLabel()+' · Demo access</small></div></div>'+
      '<button class="btn btn-ghost btn-sm" style="width:100%;justify-content:center;margin-top:.7rem" data-action="logout">'+icon('logout',15)+' Sign out</button></div>'+
    '</aside>'+
    '<div class="main-col">'+
      '<header class="topbar"><button class="icon-btn" aria-label="Open navigation" data-action="open-drawer" style="display:none" id="burgerBtn">'+icon('menu')+'</button>'+
        '<div><div class="crumb">EduPredict AI / '+esc(PAGE_TITLES[page]||'')+'</div><h2>'+esc(PAGE_TITLES[page]||'')+'</h2></div>'+
        '<div class="top-actions">'+
          '<button class="icon-btn" aria-label="Toggle theme" data-action="theme">'+icon(document.documentElement.getAttribute('data-theme')==='dark'?'sun':'moon')+'</button>'+
          '<button class="icon-btn" aria-label="Notifications" data-action="notif" style="position:relative">'+icon('bell')+(notes.length?'<span class="ndot"></span>':'')+'</button>'+
          (notifOpen ? '<div class="notif-panel" role="dialog" aria-label="Notifications"><h3 style="margin:.3rem .5rem .5rem;font-size:.95rem">Notifications</h3>'+ (notes.length? notes.map(function(n){return '<div class="notif-item"><span class="logo-mark" style="width:34px;height:34px;border-radius:10px;background:var(--surface2);color:'+n.color+';box-shadow:none;border:1px solid var(--line)">'+icon(n.icon,16)+'</span><div><p><b>'+esc(n.title)+'</b></p><p style="color:var(--ink2)">'+esc(n.text)+'</p><small>'+fmtTime(n.at)+'</small></div></div>';}).join('') : '<div class="empty">No notifications right now.</div>') +'</div>' : '')+
        '</div></header>'+
      '<main class="content" id="pageContent"></main>'+
    '</div></div>';
  var burger = document.getElementById('burgerBtn');
  if(window.innerWidth<=860) burger.style.display='inline-flex';
  var pages = {overview:renderOverview, students:renderStudents, prediction:renderPrediction, whatif:renderWhatIf, risk:renderRisk, analytics:renderAnalytics, planner:renderPlanner, cgpa:renderCgpa, history:renderHistory, settings:renderSettings, profile:renderProfile, methodology:renderMethodology};
  (pages[page]||renderOverview)(document.getElementById('pageContent'));
  var c = document.getElementById('pageContent'); c.classList.add('page-anim');
  initAnims(c);
}
function toggleNotif(ev){ ev.stopPropagation(); notifOpen=!notifOpen; renderApp(); if(notifOpen){ setTimeout(function(){ document.addEventListener('click', function h(){ notifOpen=false; var p=document.querySelector('.notif-panel'); if(p) p.remove(); document.removeEventListener('click',h); }, {once:true}); },10); } }

/* NOTE: no boot call here. The boot runs at the very end of the last script
   block, after every page renderer is defined — calling renderApp() from this
   block crashed the first paint for returning (already signed-in) users,
   because the page renderers live in later script blocks. */
