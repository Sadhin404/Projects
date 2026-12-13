"use strict";
/* ============================================================
   ENGINE — performanceEngine / riskEngine / recommendationEngine
   Transparent weighted scoring. NOT a trained ML model.
   ============================================================ */
const FACTORS = [
  {key:'gpa',        label:'Previous GPA',         defWeight:30, unit:' / 4.00'},
  {key:'attendance', label:'Attendance',           defWeight:20, unit:'%'},
  {key:'study',      label:'Daily Study Hours',    defWeight:15, unit:' hrs/day'},
  {key:'assignment', label:'Assignment Completion',defWeight:15, unit:'%'},
  {key:'exam',       label:'Previous Exam Score',  defWeight:20, unit:' / 100'}
];
function rawOf(s, key){
  if(key==='gpa') return s.previousGPA;
  if(key==='attendance') return s.attendance;
  if(key==='study') return s.studyHours;
  if(key==='assignment') return s.assignmentCompletion;
  return s.examScore;
}
function normalizeVal(key, raw, gpaScale){
  if(key==='gpa') return Math.min(100, (raw / (gpaScale||4)) * 100);
  if(key==='study') return (Math.min(raw, 8) / 8) * 100;
  return raw;
}
function analyze(s, settings){
  var w = settings.weights, total = FACTORS.reduce(function(a,f){return a + (w[f.key]||0);},0) || 100;
  var factors = FACTORS.map(function(f){
    var raw = rawOf(s, f.key);
    var norm = Math.round(normalizeVal(f.key, raw, settings.gpaScale) * 100) / 100;
    var weight = w[f.key] || 0;
    var contribution = Math.round(norm * weight / total * 100) / 100;
    return {key:f.key, label:f.label, raw:raw, unit:f.unit, normalized:norm, weight:weight, contribution:contribution,
            status: norm >= 75 ? 'strength' : (norm < 50 ? 'weakness' : 'steady')};
  });
  var score = Math.round(factors.reduce(function(a,f){return a+f.contribution;},0) * 100) / 100;
  var category = score >= 85 ? 'Excellent' : score >= 70 ? 'Good' : score >= 50 ? 'Average' : 'Poor';
  var risk = score >= 80 ? 'Low' : score >= 60 ? 'Medium' : 'High';
  var t = settings.thresholds;
  var warnings = [];
  if(s.attendance < t.attendanceWarn) warnings.push({type:'Attendance Warning', detail:'Attendance is '+s.attendance+'%, below the '+t.attendanceWarn+'% support threshold.'});
  if(s.examScore < t.examWarn) warnings.push({type:'Exam Warning', detail:'Previous exam score is '+s.examScore+', below the '+t.examWarn+' support threshold.'});
  if(s.assignmentCompletion < t.assignmentWarn) warnings.push({type:'Assignment Warning', detail:'Assignment completion is '+s.assignmentCompletion+'%, below the '+t.assignmentWarn+'% support threshold.'});
  if(s.studyHours < t.studyWarn) warnings.push({type:'Study Habit Warning', detail:'Daily study time is '+s.studyHours+' hrs, below the '+t.studyWarn+' hr support threshold.'});
  return {score:score, category:category, risk:risk, factors:factors, warnings:warnings,
          strengths:factors.filter(function(f){return f.status==='strength';}),
          weaknesses:factors.filter(function(f){return f.status==='weakness';})};
}
function recommendations(s, settings){
  var recs = [], priorities = [], positive = [];
  if(s.attendance < 75) recs.push({area:'Attendance', text:'Your attendance is below the recommended target. Try to attend more classes consistently.', priority: s.attendance < 60 ? 1 : 2});
  if(s.studyHours < 3) recs.push({area:'Study Hours', text:'Consider increasing your daily study time and maintaining a consistent learning routine.', priority: s.studyHours < 2 ? 1 : 2});
  if(s.assignmentCompletion < 80) recs.push({area:'Assignments', text:'Focus on completing pending assignments before their deadlines.', priority: s.assignmentCompletion < 50 ? 1 : 2});
  if(s.examScore < 60) recs.push({area:'Exam Preparation', text:'Review previous exam mistakes and prioritize weaker subjects.', priority: s.examScore < 40 ? 1 : 2});
  if(s.previousGPA < 2.5) recs.push({area:'Foundations', text:'Focus on foundational concepts and create a structured revision schedule.', priority:1});
  if(s.attendance >= 90) positive.push('Excellent class attendance — this consistency strongly supports your score.');
  if(s.studyHours >= 5) positive.push('Strong daily study routine — keep this habit going.');
  if(s.assignmentCompletion >= 95) positive.push('Near-perfect assignment completion — excellent coursework discipline.');
  if(s.examScore >= 85) positive.push('Outstanding previous exam performance.');
  if(s.previousGPA >= 3.5) positive.push('A strong previous GPA provides a solid academic foundation.');
  if(!positive.length) positive.push('Every factor you improve from here directly raises your estimated score — small consistent steps count.');
  var sorted = recs.slice().sort(function(a,b){return a.priority-b.priority;});
  priorities = sorted.slice(0,3);
  var weakest = (s.subjectScores||[]).slice().sort(function(a,b){return a.score-b.score;})[0];
  var weekly = [
    'Schedule 5 focused study sessions this week, each 45–60 minutes with a 10-minute break.',
    'Reserve two sessions for revision of past material and one for upcoming topics.'
  ];
  if(weakest) weekly.push('Give extra time to '+weakest.subject+' — currently your lowest subject score ('+weakest.score+').');
  if(s.assignmentCompletion < 100) weekly.push('Set one fixed slot this week to clear pending assignments before new work piles up.');
  weekly.push('End the week with a 20-minute self-review: what improved, what needs attention next week.');
  return {all:recs, priorities:priorities, positive:positive, weekly:weekly};
}
function summaryText(name, res){
  var first = name.split(' ')[0];
  var top = res.factors.slice().sort(function(a,b){return b.contribution-a.contribution;})[0];
  var low = res.factors.slice().sort(function(a,b){return a.normalized-b.normalized;})[0];
  var txt = first+' has an estimated performance score of '+res.score.toFixed(2)+', which falls in the '+res.category+' category with a '+res.risk.toLowerCase()+' academic risk indicator. ';
  txt += 'The strongest contribution comes from '+top.label.toLowerCase()+' ('+top.contribution.toFixed(2)+' points). ';
  if(low.normalized < 60) txt += 'The area with the most room to grow is '+low.label.toLowerCase()+' (normalized '+low.normalized.toFixed(0)+'/100). ';
  if(res.warnings.length) txt += res.warnings.length+' support warning'+(res.warnings.length>1?'s are':' is')+' active — see the warning list for details.';
  else txt += 'No support warnings are currently active.';
  return txt;
}

/* ============================================================
   SEED DATA — 20 fictional demo students
   ============================================================ */
const DEPARTMENTS = ['Computer Science & Engineering','Electrical & Electronic Engineering','Business Administration','English'];
const DEPT_SHORT = {'Computer Science & Engineering':'CSE','Electrical & Electronic Engineering':'EEE','Business Administration':'BBA','English':'ENG'};
const SUBJECTS = {
  'Computer Science & Engineering':['Data Structures','Algorithms','Database Systems','Operating Systems','Computer Networks'],
  'Electrical & Electronic Engineering':['Circuit Analysis','Digital Electronics','Signals & Systems','Power Systems','Microprocessors'],
  'Business Administration':['Marketing Management','Financial Accounting','Business Statistics','Organizational Behavior','Microeconomics'],
  'English':['English Literature','Linguistics','Literary Criticism','Academic Writing','Drama & Poetry']
};
function subj(dept, base){ return SUBJECTS[dept].map(function(name,i){ var v = base + ((i*7)%13) - 6; return {subject:name, score:Math.max(18, Math.min(100, Math.round(v)))}; }); }
function seedStudents(){
  var raw = [
    ['STU-001','Ayesha Rahman','ayesha.rahman@demo.edu',0,6,3.92,96,6.5,100,94],
    ['STU-002','Tanvir Hasan','tanvir.hasan@demo.edu',0,6,3.75,92,5.5,96,88],
    ['STU-003','Nusrat Jahan','nusrat.jahan@demo.edu',1,4,3.88,94,6,98,91],
    ['STU-004','Ariful Islam','ariful.islam@demo.edu',0,8,3.60,88,5,92,85],
    ['STU-005','Sharmin Akter','sharmin.akter@demo.edu',2,5,3.45,85,4.5,90,79],
    ['STU-006','Rakibul Hasan','rakibul.hasan@demo.edu',0,4,3.30,82,4,86,76],
    ['STU-007','Farhana Yeasmin','farhana.yeasmin@demo.edu',3,3,3.55,90,4.2,88,72],
    ['STU-008','Mahmudul Karim','mahmudul.karim@demo.edu',1,6,3.10,78,3.5,80,70],
    ['STU-009','Sumaiya Khatun','sumaiya.khatun@demo.edu',2,7,2.95,74,3,74,65],
    ['STU-010','Imran Hossain','imran.hossain@demo.edu',0,5,3.05,95,2.5,55,82],
    ['STU-011','Tanjila Afrin','tanjila.afrin@demo.edu',3,6,2.80,93,4,92,38],
    ['STU-012','Sabbir Ahmed','sabbir.ahmed@demo.edu',1,3,2.70,68,2.8,70,58],
    ['STU-013','Mitu Rani Das','mitu.das@demo.edu',2,4,2.60,71,2.5,66,55],
    ['STU-014','Hasan Mahmud','hasan.mahmud@demo.edu',0,7,2.45,58,2,60,48],
    ['STU-015','Ruma Parvin','ruma.parvin@demo.edu',3,5,2.35,64,1.8,52,44],
    ['STU-016','Shakib Khan','shakib.khan@demo.edu',1,5,2.20,52,1.5,45,40],
    ['STU-017','Priya Chowdhury','priya.chowdhury@demo.edu',2,2,3.15,80,3.2,78,68],
    ['STU-018','Naimul Islam','naimul.islam@demo.edu',0,3,1.95,45,1.2,38,33],
    ['STU-019','Fatema Begum','fatema.begum@demo.edu',1,7,3.82,91,5.8,97,90],
    ['STU-020','Zahidul Islam','zahidul.islam@demo.edu',3,8,2.05,49,1.4,42,36]
  ];
  return raw.map(function(r,i){
    return {id:r[0], name:r[1], email:r[2], phone:'+880 1'+(700000000+i*137913), department:DEPARTMENTS[r[3]], semester:r[4],
      previousGPA:r[5], attendance:r[6], studyHours:r[7], assignmentCompletion:r[8], examScore:r[9],
      subjectScores: subj(DEPARTMENTS[r[3]], r[9]), createdAt:'2026-09-0'+((i%9)+1)+'T09:00:00', updatedAt:'2026-11-1'+(i%9)+'T10:30:00'};
  });
}
function seedActivities(){
  var now = Date.now();
  return [
    {id:uid('act'), type:'system', text:'Demo dataset initialized with 20 fictional students.', at:new Date(now-86400000*2).toISOString()},
    {id:uid('act'), type:'prediction', text:'Performance analysis generated for Ayesha Rahman — score 94.59 (Excellent).', at:new Date(now-86400000-3600000*5).toISOString()},
    {id:uid('act'), type:'risk', text:'Risk status changed for Naimul Islam — now High Risk and needs support.', at:new Date(now-3600000*26).toISOString()},
    {id:uid('act'), type:'student', text:'New student added: Fatema Begum (STU-019).', at:new Date(now-3600000*9).toISOString()},
    {id:uid('act'), type:'report', text:'Class Performance Report exported as PDF.', at:new Date(now-3600000*3).toISOString()}
  ];
}
function seedTasks(){
  var t = todayISO();
  function plus(d){var x=new Date();x.setDate(x.getDate()+d);return x.toISOString().slice(0,10);}
  return [
    {id:uid('task'), studentId:'STU-014', title:'Revise Data Structures — Trees & Graphs', subject:'Data Structures', date:t, priority:'High', minutes:60, done:false},
    {id:uid('task'), studentId:'STU-014', title:'Complete Algorithms problem set 4', subject:'Algorithms', date:plus(1), priority:'High', minutes:90, done:false},
    {id:uid('task'), studentId:'STU-009', title:'Prepare Business Statistics formulas sheet', subject:'Business Statistics', date:t, priority:'Medium', minutes:45, done:true},
    {id:uid('task'), studentId:'STU-018', title:'Circuit Analysis chapter 3 exercises', subject:'Circuit Analysis', date:plus(-1), priority:'High', minutes:60, done:false},
    {id:uid('task'), studentId:'STU-001', title:'Database Systems — normalization practice', subject:'Database Systems', date:plus(2), priority:'Low', minutes:40, done:false}
  ];
}
function defaultSettings(){
  return { appName:'EduPredict AI', weights:{gpa:30, attendance:20, study:15, assignment:15, exam:20},
    gpaScale:4, thresholds:{attendanceWarn:60, examWarn:40, assignmentWarn:50, studyWarn:2},
    defaultDepartment:DEPARTMENTS[0], defaultSemester:5, theme:null };
}

/* ============================================================
   STATE + PERSISTENCE (localStorage, per master prompt §2/§16)
   ============================================================ */
const LS_KEY = 'edupredict-ai-v1';
let state = null;
function freshState(){
  return { students:seedStudents(), history:[], tasks:seedTasks(), activities:seedActivities(),
           settings:defaultSettings(), role:null, myStudentId:null, onboarded:true,
           cgpa:{name:'', sid:'', semester:'', rows:[{id:uid('cgr'), subject:'', credit:3, grade:''},{id:uid('cgr'), subject:'', credit:3, grade:''},{id:uid('cgr'), subject:'', credit:3, grade:''}]} };
}
function save(){ try{ localStorage.setItem(LS_KEY, JSON.stringify(state)); }catch(e){} }
function load(){
  try{ var raw = localStorage.getItem(LS_KEY); if(raw){ var p = JSON.parse(raw); if(p && Array.isArray(p.students)) return sanitizeState(p); } }catch(e){}
  return null;
}
/* Merge persisted state over current defaults, so a state saved by an older
   build (or a partially written one) can never crash the renderers. */
function sanitizeState(p){
  var d = defaultSettings(), s = (p.settings && typeof p.settings==='object') ? p.settings : {};
  s.weights = Object.assign({}, d.weights, (s.weights && typeof s.weights==='object') ? s.weights : {});
  s.thresholds = Object.assign({}, d.thresholds, (s.thresholds && typeof s.thresholds==='object') ? s.thresholds : {});
  if(typeof s.gpaScale !== 'number' || !(s.gpaScale > 0)) s.gpaScale = d.gpaScale;
  if(!s.appName) s.appName = d.appName;
  if(DEPARTMENTS.indexOf(s.defaultDepartment) < 0) s.defaultDepartment = d.defaultDepartment;
  if(!(s.defaultSemester >= 1 && s.defaultSemester <= 8)) s.defaultSemester = d.defaultSemester;
  if(s.theme !== 'dark' && s.theme !== 'light') s.theme = null;
  p.settings = s;
  if(!Array.isArray(p.history)) p.history = [];
  if(!Array.isArray(p.tasks)) p.tasks = [];
  if(!Array.isArray(p.activities)) p.activities = [];
  if(!p.cgpa || typeof p.cgpa !== 'object') p.cgpa = {name:'', sid:'', semester:'', rows:[]};
  if(typeof p.cgpa.name !== 'string') p.cgpa.name = '';
  if(typeof p.cgpa.sid !== 'string') p.cgpa.sid = '';
  if(typeof p.cgpa.semester !== 'string') p.cgpa.semester = '';
  if(!Array.isArray(p.cgpa.rows)) p.cgpa.rows = [];
  p.cgpa.rows = p.cgpa.rows.filter(function(r){ return r && typeof r === 'object'; }).map(function(r){
    return {id: r.id || uid('cgr'), subject: typeof r.subject === 'string' ? r.subject : '', credit: (r.credit===''||r.credit==null) ? '' : Number(r.credit), grade: typeof r.grade === 'string' ? r.grade : ''};
  });
  if(!p.cgpa.rows.length) p.cgpa.rows = [{id:uid('cgr'), subject:'', credit:3, grade:''},{id:uid('cgr'), subject:'', credit:3, grade:''},{id:uid('cgr'), subject:'', credit:3, grade:''}];
  var _allowedKeys = ['students','history','tasks','activities','settings','role','myStudentId','onboarded','cgpa'];
  Object.keys(p).forEach(function(k){ if(_allowedKeys.indexOf(k) < 0) delete p[k]; });
  if(['admin','teacher','student'].indexOf(p.role) < 0) p.role = null;
  if(p.role !== 'student') p.myStudentId = null;
  else if(p.myStudentId && !p.students.some(function(x){ return x && x.id === p.myStudentId; })) p.myStudentId = p.students.length ? p.students[0].id : null;
  return p;
}
state = load() || freshState(); save();
function logActivity(type, text){ state.activities.unshift({id:uid('act'), type:type, text:text, at:new Date().toISOString()}); state.activities = state.activities.slice(0,60); }
function resOf(s){ return analyze(s, state.settings); }
function findStudent(id){ return state.students.find(function(s){return s.id===id;}); }

/* theme */
function applyTheme(){
  var pref = state.settings.theme;
  var dark = pref ? pref==='dark' : (window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches);
  if(dark) document.documentElement.setAttribute('data-theme','dark'); else document.documentElement.removeAttribute('data-theme');
  return dark;
}
applyTheme();

/* ---------------- SVG chart helpers ---------------- */
function donutSVG(parts, size){
  size = size||190; var r=70, c=2*Math.PI*r, off=0, cx=size/2;
  var segs = parts.map(function(p){
    var frac = p.total? p.value/p.total : 0; if(frac<=0) return '';
    var len = frac*c - 3; var s='<circle class="dseg" data-dash="'+Math.max(len,0.5)+' '+c+'" data-c="'+c+'" cx="'+cx+'" cy="'+cx+'" r="'+r+'" fill="none" stroke="'+p.color+'" stroke-width="24" stroke-dasharray="'+Math.max(len,0.5)+' '+c+'" stroke-dashoffset="'+(-off)+'" transform="rotate(-90 '+cx+' '+cx+')" style="transition:stroke-dasharray 1s ease, stroke-dashoffset 1s ease"/>';
    off += frac*c; return s;
  }).join('');
  var total = parts.reduce(function(a,p){return a+p.value;},0);
  return '<svg viewBox="0 0 '+size+' '+size+'" width="100%" style="max-width:'+size+'px;display:block;margin:0 auto" role="img" aria-label="Donut chart">'+segs+
    '<text x="'+cx+'" y="'+(cx-4)+'" text-anchor="middle" font-family="Sora,sans-serif" font-weight="800" font-size="30" fill="var(--ink)">'+total+'</text>'+
    '<text x="'+cx+'" y="'+(cx+20)+'" text-anchor="middle" font-size="11" fill="var(--muted)">students</text></svg>';
}
function barChartSVG(items, color, maxV){
  maxV = maxV || Math.max.apply(null, items.map(function(i){return i.value;}).concat([1]));
  var W=520,H=210,pad=34,bw=Math.min(64,(W-pad*2)/items.length*0.55),gap=(W-pad*2)/items.length;
  var bars = items.map(function(it,i){
    var h=(it.value/maxV)*(H-pad-26), x=pad+gap*i+(gap-bw)/2, y=H-pad-h;
    return '<rect x="'+x+'" y="'+y+'" width="'+bw+'" height="'+h+'" rx="7" fill="'+(it.color||color)+'"><animate attributeName="height" from="0" to="'+h+'" dur="0.9s" begin="'+(i*0.07).toFixed(2)+'s" fill="freeze"/><animate attributeName="y" from="'+(H-pad)+'" to="'+y+'" dur="0.9s" begin="'+(i*0.07).toFixed(2)+'s" fill="freeze"/></rect>'+
      '<text x="'+(x+bw/2)+'" y="'+(y-7)+'" text-anchor="middle" font-size="12" font-weight="700" fill="var(--ink)">'+it.value+'</text>'+
      '<text x="'+(x+bw/2)+'" y="'+(H-10)+'" text-anchor="middle" font-size="10.5" fill="var(--muted)">'+esc(it.label)+'</text>';
  }).join('');
  return '<svg viewBox="0 0 '+W+' '+H+'" width="100%" role="img" aria-label="Bar chart"><line x1="'+pad+'" y1="'+(H-pad)+'" x2="'+(W-10)+'" y2="'+(H-pad)+'" stroke="var(--line)"/>'+bars+'</svg>';
}
function hBarChartSVG(items, maxV){
  maxV = maxV || 100;
  return items.map(function(it){
    return '<div class="bar-row"><span>'+esc(it.label)+'</span><div class="bar-track"><div class="bar-fill" style="width:'+Math.min(100,it.value/maxV*100)+'%;background:'+(it.color||'var(--blue2)')+'"></div></div><b>'+it.display+'</b></div>';
  }).join('');
}
function scatterSVG(points){
  var W=520,H=250,padL=38,padB=30,padT=12,padR=12;
  var dots = points.map(function(p,i){
    var x=padL+(p.x/100)*(W-padL-padR), y=padT+(1-p.y/100)*(H-padT-padB);
    return '<circle cx="'+x+'" cy="'+y+'" r="6" fill="'+p.color+'" fill-opacity="0.75" stroke="var(--surface)" stroke-width="1.5" style="transform-box:fill-box;transform-origin:center;animation:dotPop .5s cubic-bezier(.22,.9,.28,1) both;animation-delay:'+(i*35)+'ms"><title>'+esc(p.name)+': attendance '+p.x+'%, score '+p.y+'</title></circle>';
  }).join('');
  var grid='';
  [0,25,50,75,100].forEach(function(v){
    var y=padT+(1-v/100)*(H-padT-padB), x=padL+(v/100)*(W-padL-padR);
    grid+='<line x1="'+padL+'" y1="'+y+'" x2="'+(W-padR)+'" y2="'+y+'" stroke="var(--line)" stroke-dasharray="3 4"/><text x="'+(padL-6)+'" y="'+(y+4)+'" text-anchor="end" font-size="10" fill="var(--muted)">'+v+'</text>'+
          '<text x="'+x+'" y="'+(H-8)+'" text-anchor="middle" font-size="10" fill="var(--muted)">'+v+'</text>';
  });
  return '<svg viewBox="0 0 '+W+' '+H+'" width="100%" role="img" aria-label="Scatter chart of attendance versus performance score">'+grid+
    '<text x="14" y="'+(H/2)+'" transform="rotate(-90 14 '+(H/2)+')" text-anchor="middle" font-size="10.5" fill="var(--muted)">Performance score</text>'+
    '<text x="'+(W/2)+'" y="'+(H-0)+'" font-size="0" fill="none"></text>'+dots+'</svg><p style="text-align:center;font-size:.78rem;color:var(--muted);margin:.2rem 0 0">Attendance % (x-axis)</p>';
}
function lineChartSVG(points, color){
  var W=520,H=210,pad=34;
  var min=Math.min.apply(null,points.map(function(p){return p.value;}).concat([100]))-6, max=100;
  var step=(W-pad*2)/Math.max(points.length-1,1);
  var coords=points.map(function(p,i){return [pad+step*i, pad+(1-(p.value-min)/(max-min))*(H-pad*2)];});
  var path=coords.map(function(c,i){return (i?'L':'M')+c[0].toFixed(1)+' '+c[1].toFixed(1);}).join(' ');
  var area=path+' L'+coords[coords.length-1][0].toFixed(1)+' '+(H-pad)+' L'+pad+' '+(H-pad)+' Z';
  var dots=coords.map(function(c,i){return '<circle cx="'+c[0]+'" cy="'+c[1]+'" r="4.5" fill="'+color+'" stroke="var(--surface)" stroke-width="2" style="transform-box:fill-box;transform-origin:center;animation:dotPop .5s cubic-bezier(.22,.9,.28,1) both;animation-delay:'+(350+i*110)+'ms"><title>'+esc(points[i].label)+': '+points[i].value+'</title></circle><text x="'+c[0]+'" y="'+(H-10)+'" text-anchor="middle" font-size="10" fill="var(--muted)">'+esc(points[i].label)+'</text><text x="'+c[0]+'" y="'+(c[1]-10)+'" text-anchor="middle" font-size="11" font-weight="700" fill="var(--ink)">'+points[i].value+'</text>';}).join('');
  return '<svg viewBox="0 0 '+W+' '+H+'" width="100%" role="img" aria-label="Line chart"><path class="lc-area" d="'+area+'" fill="'+color+'" fill-opacity="0.1"/><path class="lc-path" d="'+path+'" fill="none" stroke="'+color+'" stroke-width="2.5" stroke-linecap="round"/>'+dots+'</svg>';
}
function ringSVG(score, size, color){
  size=size||190; var r=(size/2)-11, c=2*Math.PI*r, frac=Math.max(0,Math.min(1,score/100));
  return '<svg viewBox="0 0 '+size+' '+size+'" width="'+size+'" height="'+size+'" role="img" aria-label="Score '+score+' out of 100">'+
    '<circle cx="'+size/2+'" cy="'+size/2+'" r="'+r+'" fill="none" stroke="var(--line)" stroke-width="11"/>'+
    '<circle class="ring-arc" data-c="'+c+'" data-off="'+(c*(1-frac))+'" cx="'+size/2+'" cy="'+size/2+'" r="'+r+'" fill="none" stroke="'+color+'" stroke-width="11" stroke-linecap="round" stroke-dasharray="'+c+'" stroke-dashoffset="'+(c*(1-frac))+'" transform="rotate(-90 '+size/2+' '+size/2+')" style="transition:stroke-dashoffset 1.2s cubic-bezier(.2,.8,.3,1)"/></svg>';
}
const CAT_COLORS = {Excellent:'#059669', Good:'#2563eb', Average:'#d97706', Poor:'#e11d48'};
const RISK_COLORS = {Low:'#059669', Medium:'#d97706', High:'#e11d48'};
function catBadge(c){return '<span class="badge b-'+c.toLowerCase()+'">'+c+'</span>';}
function riskBadge(r){return '<span class="badge b-'+r.toLowerCase()+'">'+icon('alert',12)+' '+r+' Risk</span>';}
function countUp(el, target, decimals, dur, fmt){
  if(!el) return; decimals=decimals||0; dur=dur||1100;
  if(el._cuRaf) cancelAnimationFrame(el._cuRaf);
  var format = fmt || function(v){ return v.toFixed(decimals); };
  var reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  if(reduce){ el.textContent = format(target); return; }
  var start=null;
  function step(ts){ if(!start) start=ts; var p=Math.min(1,(ts-start)/dur); var e=1-Math.pow(1-p,4);
    el.textContent=format(target*e);
    if(p<1){ el._cuRaf=requestAnimationFrame(step); } else { el.textContent=format(target); el._cuRaf=null; } }
  el._cuRaf=requestAnimationFrame(step);
}
