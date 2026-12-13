"use strict";
/* ============================================================
   EXPORT HELPERS — PDF (jsPDF) + CSV
   ============================================================ */
function downloadBlob(blob, filename){
  var a=document.createElement('a'); a.href=URL.createObjectURL(blob); a.download=filename; document.body.appendChild(a); a.click();
  setTimeout(function(){ URL.revokeObjectURL(a.href); a.remove(); }, 400);
}
/* ============================================================
   VISUAL PDF ENGINE — designed documents, not text dumps.
   Vector-drawn with jsPDF: branded header, KPI cards, charts,
   shaded tables, short tidy text, footers with page numbers.
   ============================================================ */
var PC = {blue:[29,78,216], indigo:[79,70,229], sky:[14,165,233], emerald:[5,150,105],
  amber:[217,119,6], rose:[225,29,72], ink:[11,27,51], ink2:[60,76,102], muted:[93,111,141],
  line:[221,229,241], bg:[243,246,251], white:[255,255,255], amberBg:[253,243,224], emeraldBg:[230,247,240], roseBg:[253,238,242]};
var PM = 14, PW = 182, PBOT = 272;
var PDFT = '';
function catRGB(c){ return c==='Excellent'?PC.emerald : c==='Good'?PC.blue : c==='Average'?PC.amber : PC.rose; }
function riskRGB(r){ return r==='Low'?PC.emerald : r==='Medium'?PC.amber : PC.rose; }
function pdfLibReady(){ return !!(window.jspdf && window.jspdf.jsPDF); }
function loadPdfLib(done, fail){
  if(pdfLibReady()){ done(); return; }
  var urls=['https://cdnjs.cloudflare.com/ajax/libs/jspdf/2.5.1/jspdf.umd.min.js','https://unpkg.com/jspdf@2.5.1/dist/jspdf.umd.min.js'];
  var i=0;
  (function next(){
    if(pdfLibReady()){ done(); return; }
    if(i>=urls.length){ fail(); return; }
    var sc=document.createElement('script'); sc.src=urls[i++];
    sc.onload=function(){ if(pdfLibReady()) done(); else next(); };
    sc.onerror=function(){ next(); };
    document.head.appendChild(sc);
  })();
}
function withPdf(build){
  loadPdfLib(build, function(){ toast('PDF library could not load — check your connection and try again.'); });
}
function fitT(doc, txt, maxW){
  txt=String(txt==null?'':txt);
  doc.setFontSize(doc.__fs||10);
  if(doc.getTextWidth(txt)<=maxW) return txt;
  while(txt.length>1 && doc.getTextWidth(txt+'...')>maxW) txt=txt.slice(0,-1);
  return txt+'...';
}
function pdfHeader(doc, title, subtitle){
  PDFT = title;
  doc.setFillColor(PC.blue[0],PC.blue[1],PC.blue[2]); doc.rect(0,0,210,29,'F');
  doc.setFillColor(PC.indigo[0],PC.indigo[1],PC.indigo[2]); doc.rect(148,0,62,29,'F');
  doc.setFillColor(PC.sky[0],PC.sky[1],PC.sky[2]); doc.rect(0,29,210,1.1,'F');
  doc.setTextColor(255,255,255); doc.setFont('helvetica','bold'); doc.setFontSize(15);
  doc.text('EduPredict AI', PM, 11.5);
  doc.setFont('helvetica','normal'); doc.setFontSize(8); doc.setTextColor(205,222,255);
  doc.text('Student Performance Prediction & Academic Risk Analysis', PM, 18.5);
  doc.setTextColor(255,255,255); doc.setFontSize(8.5);
  doc.text(new Date().toLocaleDateString('en-GB',{day:'numeric',month:'long',year:'numeric'}), 196, 11.5, {align:'right'});
  doc.setFontSize(7.5); doc.setTextColor(205,222,255);
  doc.text(new Date().toLocaleTimeString('en-GB',{hour:'numeric',minute:'2-digit'}), 196, 18.5, {align:'right'});
  doc.setTextColor(PC.ink[0],PC.ink[1],PC.ink[2]); doc.setFont('helvetica','bold'); doc.setFontSize(16);
  doc.text(title, PM, 41);
  doc.setFont('helvetica','normal'); doc.setFontSize(9); doc.setTextColor(PC.muted[0],PC.muted[1],PC.muted[2]);
  doc.text(fitT(doc, subtitle, PW), PM, 47.5);
  doc.setDrawColor(PC.line[0],PC.line[1],PC.line[2]); doc.setLineWidth(0.3); doc.line(PM,51,196,51);
  return 57;
}
function pdfMiniHeader(doc){
  doc.setFillColor(PC.blue[0],PC.blue[1],PC.blue[2]); doc.rect(0,0,210,11,'F');
  doc.setTextColor(255,255,255); doc.setFont('helvetica','bold'); doc.setFontSize(8);
  doc.text('EduPredict AI', PM, 7.2);
  doc.setFont('helvetica','normal'); doc.setFontSize(7.5); doc.setTextColor(205,222,255);
  doc.text(PDFT, 196, 7.2, {align:'right'});
  return 17;
}
function pdfEnsure(doc, y, need){
  if(y + need > PBOT){ doc.addPage(); return pdfMiniHeader(doc); }
  return y;
}
function pdfFooters(doc){
  var n = doc.getNumberOfPages(), w = state.settings.weights;
  for(var i=1;i<=n;i++){
    doc.setPage(i);
    doc.setDrawColor(PC.line[0],PC.line[1],PC.line[2]); doc.setLineWidth(0.3); doc.line(PM,282,196,282);
    doc.setFont('helvetica','normal'); doc.setFontSize(7.3); doc.setTextColor(PC.muted[0],PC.muted[1],PC.muted[2]);
    doc.text('Scoring: GPA '+w.gpa+'% · Attendance '+w.attendance+'% · Study '+w.study+'% · Assignments '+w.assignment+'% · Exam '+w.exam+'% — transparent weighted formula.', PM, 287);
    doc.text('EduPredict AI · Academic demonstration project', PM, 291.5);
    doc.setFont('helvetica','bold'); doc.setTextColor(PC.ink2[0],PC.ink2[1],PC.ink2[2]);
    doc.text('Page '+i+' of '+n, 196, 287, {align:'right'});
  }
}
function pdfSec(doc, y, text, color){
  y = pdfEnsure(doc, y, 12);
  color = color || PC.blue;
  doc.setFillColor(color[0],color[1],color[2]); doc.rect(PM, y-4, 1.7, 5.4, 'F');
  doc.setFont('helvetica','bold'); doc.setFontSize(11.5); doc.setTextColor(PC.ink[0],PC.ink[1],PC.ink[2]);
  doc.text(text, PM+4.5, y);
  return y + 7.5;
}
function pdfKpiRow(doc, y, cards){
  y = pdfEnsure(doc, y, 31);
  var gap=4, w=(PW-(cards.length-1)*gap)/cards.length, h=25;
  cards.forEach(function(c, i){
    var x = PM + i*(w+gap);
    doc.setFillColor(255,255,255); doc.setDrawColor(PC.line[0],PC.line[1],PC.line[2]); doc.setLineWidth(0.3);
    doc.roundedRect(x, y, w, h, 2, 2, 'FD');
    doc.setFillColor(c.color[0],c.color[1],c.color[2]); doc.circle(x+5.2, y+6, 1.5, 'F');
    doc.setFont('helvetica','bold'); doc.setFontSize(6.8); doc.setTextColor(PC.muted[0],PC.muted[1],PC.muted[2]);
    doc.__fs=6.8; doc.text(fitT(doc, c.label.toUpperCase(), w-11), x+8.6, y+7.3);
    doc.setFontSize(14.5); doc.setTextColor(c.color[0],c.color[1],c.color[2]);
    doc.__fs=14.5; doc.text(fitT(doc, c.value, w-7), x+3.6, y+16.8);
    doc.setFont('helvetica','normal'); doc.setFontSize(7.4); doc.setTextColor(PC.muted[0],PC.muted[1],PC.muted[2]);
    doc.__fs=7.4; doc.text(fitT(doc, c.sub||'', w-7), x+3.6, y+21.8);
  });
  return y + h + 6;
}
function pdfMiniCard(doc, x, y, w, h, label, value, color){
  doc.setFillColor(255,255,255); doc.setDrawColor(PC.line[0],PC.line[1],PC.line[2]); doc.setLineWidth(0.3);
  doc.roundedRect(x, y, w, h, 2, 2, 'FD');
  doc.setFont('helvetica','bold'); doc.setFontSize(6.8); doc.setTextColor(PC.muted[0],PC.muted[1],PC.muted[2]);
  doc.__fs=6.8; doc.text(fitT(doc, label.toUpperCase(), w-7), x+3.6, y+6.6);
  doc.setFontSize(12); doc.setTextColor(color[0],color[1],color[2]);
  doc.__fs=12; doc.text(fitT(doc, value, w-7), x+3.6, y+13.6);
}
function pdfHBars(doc, y, items){
  items.forEach(function(it){
    y = pdfEnsure(doc, y, 9);
    var max = it.max || 100, frac = Math.max(0, Math.min(1, it.value/max));
    doc.setFont('helvetica','normal'); doc.setFontSize(8.5); doc.setTextColor(PC.ink2[0],PC.ink2[1],PC.ink2[2]);
    doc.__fs=8.5; doc.text(fitT(doc, it.label, 37), PM, y+3.6);
    doc.setFillColor(238,242,249); doc.roundedRect(53, y, 100, 4.8, 2.4, 2.4, 'F');
    if(frac>0.01){ doc.setFillColor(it.color[0],it.color[1],it.color[2]); doc.roundedRect(53, y, Math.max(5, 100*frac), 4.8, 2.4, 2.4, 'F'); }
    doc.setFont('helvetica','bold'); doc.setFontSize(8.5); doc.setTextColor(PC.ink[0],PC.ink[1],PC.ink[2]);
    doc.__fs=8.5; doc.text(fitT(doc, it.display, 40), 157, y+3.6);
    y += 8.6;
  });
  return y + 2;
}
function pdfStacked(doc, y, parts){
  y = pdfEnsure(doc, y, 22);
  var total = parts.reduce(function(a,p){return a+p.value;},0) || 1;
  var x = PM;
  parts.forEach(function(p){
    var w = PW * p.value/total;
    if(w>0.4){ doc.setFillColor(p.color[0],p.color[1],p.color[2]); doc.rect(x, y, w, 8, 'F'); }
    x += w;
  });
  var ly = y + 14, lx = PM;
  doc.setFontSize(8.5);
  parts.forEach(function(p){
    var label = p.label+'  '+p.value+' ('+Math.round(p.value/total*100)+'%)';
    doc.setFont('helvetica','normal'); doc.__fs=8.5;
    var tw = doc.getTextWidth(label) + 9;
    if(lx + tw > 196){ lx = PM; ly += 6; }
    doc.setFillColor(p.color[0],p.color[1],p.color[2]); doc.rect(lx, ly-3, 3, 3, 'F');
    doc.setTextColor(PC.ink2[0],PC.ink2[1],PC.ink2[2]); doc.text(label, lx+4.5, ly);
    lx += tw + 4;
  });
  return ly + 7;
}
function pdfRing(doc, cx, cy, r, score, color, centerText, subText){
  var steps = 44, i, a1, a2;
  doc.setLineWidth(2.7);
  try{ doc.setLineCap('round'); }catch(e){}
  doc.setDrawColor(PC.line[0],PC.line[1],PC.line[2]);
  for(i=0;i<steps;i++){
    a1 = (i/steps)*Math.PI*2 - Math.PI/2; a2 = ((i+1)/steps)*Math.PI*2 - Math.PI/2;
    doc.line(cx+Math.cos(a1)*r, cy+Math.sin(a1)*r, cx+Math.cos(a2)*r, cy+Math.sin(a2)*r);
  }
  var frac = Math.max(0, Math.min(1, score/100)), n = Math.max(1, Math.round(steps*frac));
  doc.setDrawColor(color[0],color[1],color[2]);
  for(i=0;i<n;i++){
    a1 = (i/steps)*Math.PI*2 - Math.PI/2; a2 = ((i+1)/steps)*Math.PI*2 - Math.PI/2;
    if(a2 > frac*Math.PI*2 - Math.PI/2) a2 = frac*Math.PI*2 - Math.PI/2;
    doc.line(cx+Math.cos(a1)*r, cy+Math.sin(a1)*r, cx+Math.cos(a2)*r, cy+Math.sin(a2)*r);
  }
  doc.setFont('helvetica','bold'); doc.setFontSize(12.5); doc.setTextColor(PC.ink[0],PC.ink[1],PC.ink[2]);
  doc.text(centerText || String(Math.round(score*10)/10), cx, cy+1.6, {align:'center'});
  doc.setFont('helvetica','normal'); doc.setFontSize(6.3); doc.setTextColor(PC.muted[0],PC.muted[1],PC.muted[2]);
  doc.text(subText || 'OUT OF 100', cx, cy+6, {align:'center'});
}
function pdfTableHead(doc, y, cols){
  doc.setFillColor(PC.blue[0],PC.blue[1],PC.blue[2]); doc.rect(PM, y, PW, 8, 'F');
  doc.setFont('helvetica','bold'); doc.setFontSize(8); doc.setTextColor(255,255,255);
  var x = PM;
  cols.forEach(function(c){
    doc.__fs=8;
    if(c.align==='right') doc.text(fitT(doc, c.header, c.w-4), x+c.w-2, y+5.4, {align:'right'});
    else doc.text(fitT(doc, c.header, c.w-4), x+2, y+5.4);
    x += c.w;
  });
  return y + 8;
}
function pdfTable(doc, y, cols, rows){
  y = pdfEnsure(doc, y, 18);
  y = pdfTableHead(doc, y, cols);
  rows.forEach(function(row, ri){
    if(y + 8 > PBOT){ doc.addPage(); y = pdfMiniHeader(doc); y = pdfTableHead(doc, y, cols); }
    if(ri % 2 === 1){ doc.setFillColor(PC.bg[0],PC.bg[1],PC.bg[2]); doc.rect(PM, y, PW, 8, 'F'); }
    doc.setDrawColor(PC.line[0],PC.line[1],PC.line[2]); doc.setLineWidth(0.2); doc.line(PM, y+8, 196, y+8);
    var x = PM;
    row.forEach(function(cell, ci){
      var col = cols[ci], colr = col.color ? col.color(cell, row) : null;
      doc.setFont('helvetica', (ci===0 || colr) ? 'bold' : 'normal'); doc.setFontSize(8.4);
      if(colr) doc.setTextColor(colr[0],colr[1],colr[2]); else doc.setTextColor(PC.ink[0],PC.ink[1],PC.ink[2]);
      doc.__fs=8.4;
      var txt = fitT(doc, cell, col.w-4);
      if(col.align==='right') doc.text(txt, x+col.w-2, y+5.4, {align:'right'});
      else doc.text(txt, x+2, y+5.4);
      x += col.w;
    });
    y += 8;
  });
  return y + 4;
}
function pdfBullets(doc, y, items, color){
  color = color || PC.blue;
  items.forEach(function(item){
    doc.setFont('helvetica','normal'); doc.setFontSize(9);
    var wrapped = doc.splitTextToSize(String(item), 174);
    var h = wrapped.length*4.5 + 1.6;
    y = pdfEnsure(doc, y, h);
    doc.setFillColor(color[0],color[1],color[2]); doc.circle(PM+1.6, y+3.2, 1.05, 'F');
    doc.setTextColor(PC.ink2[0],PC.ink2[1],PC.ink2[2]); doc.setFontSize(9);
    wrapped.forEach(function(wline, wi){ doc.text(wline, PM+5.5, y+4.4+wi*4.5); });
    y += h;
  });
  return y + 2.5;
}
function pdfNote(doc, y, text){
  doc.setFont('helvetica','normal'); doc.setFontSize(8.6);
  var wrapped = doc.splitTextToSize(String(text), PW);
  wrapped.forEach(function(wline){
    y = pdfEnsure(doc, y, 6);
    doc.setTextColor(PC.muted[0],PC.muted[1],PC.muted[2]); doc.text(wline, PM, y);
    y += 4.8;
  });
  return y + 2;
}
function pdfBox(doc, y, title, items, color, bg){
  doc.setFont('helvetica','normal'); doc.setFontSize(9);
  var lines = [];
  items.forEach(function(item){ doc.splitTextToSize(String(item), 168).forEach(function(l){ lines.push(l); }); lines.push(''); });
  if(lines.length && lines[lines.length-1]==='') lines.pop();
  var h = 9 + lines.length*4.5 + 3.5;
  if(h > 90) return pdfBullets(doc, y, items, color);
  y = pdfEnsure(doc, y, h);
  doc.setFillColor(bg[0],bg[1],bg[2]); doc.roundedRect(PM, y, PW, h, 2, 2, 'F');
  doc.setFont('helvetica','bold'); doc.setFontSize(9.5); doc.setTextColor(color[0],color[1],color[2]);
  doc.text(title, PM+4, y+6.2);
  var ly = y + 12;
  doc.setFont('helvetica','normal'); doc.setFontSize(9); doc.setTextColor(PC.ink2[0],PC.ink2[1],PC.ink2[2]);
  var curItem = 0;
  lines.forEach(function(l, idx){
    if(l===''){ ly += 2; curItem++; return; }
    if(idx===0 || lines[idx-1]===''){ doc.setFillColor(color[0],color[1],color[2]); doc.circle(PM+5.6, ly-1.2, 1, 'F'); }
    doc.text(l, PM+9, ly);
    ly += 4.5;
  });
  return y + h + 6;
}
function pdfDuo(doc, y, left, right){
  var w = (PW-4)/2, h = 10 + Math.max(left.items.length, right.items.length)*5 + 4;
  y = pdfEnsure(doc, y, h);
  [left, right].forEach(function(box, bi){
    var x = PM + bi*(w+4);
    doc.setFillColor(255,255,255); doc.setDrawColor(PC.line[0],PC.line[1],PC.line[2]); doc.setLineWidth(0.3);
    doc.roundedRect(x, y, w, h, 2, 2, 'FD');
    doc.setFont('helvetica','bold'); doc.setFontSize(9.3); doc.setTextColor(box.color[0],box.color[1],box.color[2]);
    doc.text(box.title, x+4, y+7);
    doc.setFont('helvetica','normal'); doc.setFontSize(8.6); doc.setTextColor(PC.ink2[0],PC.ink2[1],PC.ink2[2]);
    box.items.forEach(function(it, ii){
      doc.setFillColor(box.color[0],box.color[1],box.color[2]); doc.circle(x+5.4, y+12.6+ii*5-1.1, 0.95, 'F');
      doc.__fs=8.6; doc.text(fitT(doc, it, w-12), x+8.6, y+12.6+ii*5);
    });
  });
  return y + h + 6;
}
function newPdf(){ return new window.jspdf.jsPDF({unit:'mm', format:'a4'}); }

/* ---------------- Individual Student Report ---------------- */
function exportStudentPDF(id){
  var s = findStudent(id); if(!s) return;
  withPdf(function(){
    var doc = newPdf();
    var r = resOf(s), rec = recommendations(s, state.settings);
    var y = pdfHeader(doc, 'Individual Student Report', s.name+'  ·  '+s.id+'  ·  '+(DEPT_SHORT[s.department]||'')+'  ·  Semester '+s.semester);
    /* profile card */
    doc.setFillColor(PC.bg[0],PC.bg[1],PC.bg[2]); doc.setDrawColor(PC.line[0],PC.line[1],PC.line[2]); doc.setLineWidth(0.3);
    doc.roundedRect(PM, y, PW, 19, 2, 2, 'FD');
    doc.setFillColor(PC.indigo[0],PC.indigo[1],PC.indigo[2]); doc.circle(PM+10, y+9.5, 6.8, 'F');
    doc.setFont('helvetica','bold'); doc.setFontSize(10.5); doc.setTextColor(255,255,255);
    doc.text(initials(s.name), PM+10, y+13, {align:'center'});
    doc.setFontSize(12.5); doc.setTextColor(PC.ink[0],PC.ink[1],PC.ink[2]);
    doc.__fs=12.5; doc.text(fitT(doc, s.name, 120), PM+21, y+8.4);
    doc.setFont('helvetica','normal'); doc.setFontSize(8.5); doc.setTextColor(PC.muted[0],PC.muted[1],PC.muted[2]);
    doc.__fs=8.5; doc.text(fitT(doc, s.department+'  ·  Semester '+s.semester+'  ·  '+s.email, 158), PM+21, y+14.6);
    doc.setFont('helvetica','bold'); doc.setFontSize(9.5); doc.setTextColor(catRGB(r.category)[0],catRGB(r.category)[1],catRGB(r.category)[2]);
    doc.__fs=9.5; doc.text(r.category.toUpperCase(), 192, y+8.4, {align:'right'});
    doc.setFontSize(8.5); doc.setTextColor(riskRGB(r.risk)[0],riskRGB(r.risk)[1],riskRGB(r.risk)[2]);
    doc.__fs=8.5; doc.text(r.risk+' Risk', 192, y+14.6, {align:'right'});
    y += 25;
    /* score ring + KPI mini cards */
    doc.setFillColor(PC.bg[0],PC.bg[1],PC.bg[2]); doc.setDrawColor(PC.line[0],PC.line[1],PC.line[2]);
    doc.roundedRect(PM, y, 56, 37, 2, 2, 'FD');
    pdfRing(doc, PM+28, y+14.5, 9.5, r.score, catRGB(r.category));
    doc.setFont('helvetica','bold'); doc.setFontSize(7); doc.setTextColor(PC.muted[0],PC.muted[1],PC.muted[2]);
    doc.text('PERFORMANCE SCORE', PM+28, y+29.5, {align:'center'});
    doc.setFontSize(9); doc.setTextColor(catRGB(r.category)[0],catRGB(r.category)[1],catRGB(r.category)[2]);
    doc.text(r.category, PM+28, y+34.3, {align:'center'});
    var gx = PM+62, gw = (PW-62-4)/2;
    pdfMiniCard(doc, gx, y, gw, 17, 'Risk Level', r.risk+' Risk', riskRGB(r.risk));
    pdfMiniCard(doc, gx+gw+4, y, gw, 17, 'Attendance', s.attendance+'%', PC.blue);
    pdfMiniCard(doc, gx, y+20, gw, 17, 'Previous GPA', s.previousGPA.toFixed(2)+' / 4.00', PC.indigo);
    pdfMiniCard(doc, gx+gw+4, y+20, gw, 17, 'Exam Score', s.examScore+' / 100', PC.sky);
    y += 43;
    /* factor breakdown */
    y = pdfSec(doc, y, 'Factor Breakdown — how the score is built');
    y = pdfHBars(doc, y, r.factors.map(function(f){
      return {label:f.label, value:f.normalized, max:100, display:f.normalized.toFixed(0)+' / 100   +'+f.contribution.toFixed(1)+' pts', color: f.status==='strength'?PC.emerald : f.status==='weakness'?PC.rose : PC.blue};
    }));
    /* subjects */
    if(s.subjectScores && s.subjectScores.length){
      y = pdfSec(doc, y, 'Subject Scores');
      var subs = s.subjectScores.slice().sort(function(a,b){return b.score-a.score;});
      y = pdfHBars(doc, y, subs.map(function(x){
        return {label:x.subject, value:x.score, max:100, display:x.score+' / 100', color: x.score>=75?PC.emerald : x.score>=50?PC.blue : PC.rose};
      }));
    }
    /* summary */
    y = pdfSec(doc, y, 'Summary');
    y = pdfNote(doc, y, summaryText(s.name, r));
    /* strengths / weaknesses */
    y = pdfDuo(doc, y,
      {title:'Strengths', color:PC.emerald, items: r.strengths.length? r.strengths.map(function(f){return f.label+' — '+f.normalized.toFixed(0)+'/100';}) : ['No standout strength yet']},
      {title:'Needs Attention', color:PC.rose, items: r.weaknesses.length? r.weaknesses.map(function(f){return f.label+' — '+f.normalized.toFixed(0)+'/100';}) : ['No critical weakness — all factors 50+']});
    /* warnings */
    if(r.warnings.length){
      y = pdfBox(doc, y, 'Active Support Warnings', r.warnings.map(function(w){return w.type+': '+w.detail;}), PC.amber, PC.amberBg);
    }
    /* recommendations */
    y = pdfSec(doc, y, 'Top Recommendations', PC.indigo);
    var recItems = [];
    rec.priorities.forEach(function(p){ recItems.push(p.area+': '+p.text); });
    rec.all.forEach(function(p){ if(recItems.length<5 && !rec.priorities.some(function(q){return q.area===p.area;})) recItems.push(p.area+': '+p.text); });
    if(!recItems.length) recItems.push('All factors meet their healthy targets — keep the current routine going.');
    y = pdfBullets(doc, y, recItems.slice(0,5), PC.indigo);
    /* positives */
    y = pdfBox(doc, y, 'What Is Going Well', rec.positive.slice(0,3), PC.emerald, PC.emeraldBg);
    pdfFooters(doc);
    doc.save('EduPredict_'+s.id+'_Report.pdf');
    logActivity('report','Individual report exported for '+s.name+'.'); save();
    toast('PDF report downloaded for '+s.name+'.');
  });
}

/* ---------------- Class / Department / Risk Reports ---------------- */
function cohortStats(results){
  var n = results.length;
  var avg = n? results.reduce(function(a,x){return a+x.r.score;},0)/n : 0;
  return {n:n, avg:avg,
    exc: results.filter(function(x){return x.r.category==='Excellent';}).length,
    high: results.filter(function(x){return x.r.risk==='High';}).length,
    med: results.filter(function(x){return x.r.risk==='Medium';}).length,
    low: results.filter(function(x){return x.r.risk==='Low';}).length};
}
function exportClassPDF(kind){
  withPdf(function(){
    var doc = newPdf();
    var results = state.students.map(function(s){return {s:s, r:resOf(s)};});
    var st = cohortStats(results);
    var pct = function(v){ return st.n? Math.round(v/st.n*100)+'%' : '0%'; };
    if(kind==='dept'){
      var y = pdfHeader(doc, 'Department Report', 'Per-department averages and member lists  ·  '+st.n+' students');
      y = pdfKpiRow(doc, y, [
        {label:'Departments', value:String(DEPARTMENTS.length), sub:'with enrolled students', color:PC.blue},
        {label:'Total Students', value:String(st.n), sub:'across all departments', color:PC.indigo},
        {label:'Overall Average', value:st.avg.toFixed(1), sub:'estimated score / 100', color:PC.sky},
        {label:'High Risk', value:String(st.high), sub:pct(st.high)+' of all students', color:PC.rose}
      ]);
      y = pdfSec(doc, y, 'Average Score by Department');
      var deptData = DEPARTMENTS.map(function(d){
        var rs = results.filter(function(x){return x.s.department===d;});
        var a = rs.length? rs.reduce(function(a2,x){return a2+x.r.score;},0)/rs.length : 0;
        return {d:d, rs:rs, avg:a};
      }).filter(function(x){return x.rs.length;});
      y = pdfHBars(doc, y, deptData.map(function(x){
        return {label:(DEPT_SHORT[x.d]||x.d), value:x.avg, max:100, display:x.avg.toFixed(1)+' avg  ·  '+x.rs.length+(x.rs.length===1?' student':' students'), color:PC.blue};
      }));
      deptData.forEach(function(x){
        y = pdfSec(doc, y, x.d, PC.indigo);
        y = pdfNote(doc, y, x.rs.length+' students  ·  average score '+x.avg.toFixed(1)+'  ·  high risk: '+x.rs.filter(function(z){return z.r.risk==='High';}).length);
        var rows = x.rs.slice().sort(function(a,b){return b.r.score-a.r.score;}).map(function(z){
          return [z.s.name+' ('+z.s.id+')', 'Sem '+z.s.semester, z.r.score.toFixed(1), z.r.category, z.r.risk, z.s.attendance+'%'];
        });
        y = pdfTable(doc, y, [
          {header:'Student', w:64},{header:'Semester', w:22},{header:'Score', w:20, align:'right'},
          {header:'Category', w:30, color:function(v){return catRGB(v);}},
          {header:'Risk', w:22, color:function(v){return riskRGB(v);}},{header:'Attendance', w:24, align:'right'}
        ], rows);
      });
    } else if(kind==='risk'){
      var y2 = pdfHeader(doc, 'Academic Risk Report', 'Students grouped by risk level, with recommended support actions');
      y2 = pdfKpiRow(doc, y2, [
        {label:'High Risk', value:String(st.high), sub:pct(st.high)+' — act this week', color:PC.rose},
        {label:'Medium Risk', value:String(st.med), sub:pct(st.med)+' — monitor weekly', color:PC.amber},
        {label:'Low Risk', value:String(st.low), sub:pct(st.low)+' — on track', color:PC.emerald},
        {label:'Average Score', value:st.avg.toFixed(1), sub:'cohort estimate / 100', color:PC.blue}
      ]);
      y2 = pdfSec(doc, y2, 'Risk Distribution');
      y2 = pdfStacked(doc, y2, [
        {label:'Low', value:st.low, color:PC.emerald},{label:'Medium', value:st.med, color:PC.amber},{label:'High', value:st.high, color:PC.rose}
      ]);
      ['High','Medium','Low'].forEach(function(lv){
        var rs = results.filter(function(x){return x.r.risk===lv;}).sort(function(a,b){return a.r.score-b.r.score;});
        y2 = pdfSec(doc, y2, lv+' Risk — '+rs.length+' student'+(rs.length===1?'':'s'), riskRGB(lv));
        y2 = pdfNote(doc, y2, riskAction({risk:lv}, null));
        if(!rs.length){ y2 = pdfNote(doc, y2, 'No students in this group.'); return; }
        var rows = rs.map(function(z){
          return [z.s.name+' ('+z.s.id+')', DEPT_SHORT[z.s.department]||'', z.r.score.toFixed(1), z.s.attendance+'%', String(z.s.examScore),
            z.r.warnings.length? z.r.warnings[0].type+(z.r.warnings.length>1?' +'+(z.r.warnings.length-1):'') : 'Score-based'];
        });
        y2 = pdfTable(doc, y2, [
          {header:'Student', w:58},{header:'Dept', w:16},{header:'Score', w:18, align:'right'},
          {header:'Att.', w:16, align:'right'},{header:'Exam', w:16, align:'right'},{header:'Main Warning', w:58}
        ], rows);
      });
      y = y2;
    } else {
      var y3 = pdfHeader(doc, 'Class Performance Report', 'Whole-cohort summary with full ranking  ·  '+st.n+' students');
      y3 = pdfKpiRow(doc, y3, [
        {label:'Total Students', value:String(st.n), sub:'in this cohort', color:PC.blue},
        {label:'Average Score', value:st.avg.toFixed(1), sub:'estimated / 100', color:PC.indigo},
        {label:'Excellent', value:String(st.exc), sub:pct(st.exc)+' of students', color:PC.emerald},
        {label:'High Risk', value:String(st.high), sub:pct(st.high)+' need support', color:PC.rose}
      ]);
      y3 = pdfSec(doc, y3, 'Performance Distribution');
      y3 = pdfHBars(doc, y3, ['Excellent','Good','Average','Poor'].map(function(c){
        var v = results.filter(function(x){return x.r.category===c;}).length;
        return {label:c, value:v, max:Math.max(st.n,1), display:v+' students  ·  '+pct(v), color:catRGB(c)};
      }));
      y3 = pdfSec(doc, y3, 'Risk Overview');
      y3 = pdfStacked(doc, y3, [
        {label:'Low Risk', value:st.low, color:PC.emerald},{label:'Medium Risk', value:st.med, color:PC.amber},{label:'High Risk', value:st.high, color:PC.rose}
      ]);
      var semMap = {};
      results.forEach(function(x){ (semMap[x.s.semester]=semMap[x.s.semester]||[]).push(x.r.score); });
      var semKeys = Object.keys(semMap).sort();
      if(semKeys.length>1){
        y3 = pdfSec(doc, y3, 'Average Score by Semester');
        y3 = pdfHBars(doc, y3, semKeys.map(function(k){
          var a = semMap[k].reduce(function(a2,b){return a2+b;},0)/semMap[k].length;
          return {label:'Semester '+k, value:a, max:100, display:a.toFixed(1)+' avg  ·  '+semMap[k].length+(semMap[k].length===1?' student':' students'), color:PC.sky};
        }));
      }
      y3 = pdfSec(doc, y3, 'Student Ranking');
      var ranked = results.slice().sort(function(a,b){return b.r.score-a.r.score;});
      var rows3 = ranked.map(function(z, i){
        return [String(i+1), z.s.name+' ('+z.s.id+')', DEPT_SHORT[z.s.department]||'', z.r.score.toFixed(2), z.r.category, z.r.risk+' Risk'];
      });
      y3 = pdfTable(doc, y3, [
        {header:'#', w:10},{header:'Student', w:66},{header:'Dept', w:18},
        {header:'Score', w:22, align:'right'},
        {header:'Category', w:32, color:function(v){return catRGB(v);}},
        {header:'Risk', w:34, color:function(v){return riskRGB(v.replace(' Risk',''));}}
      ], rows3);
      y = y3;
    }
    pdfFooters(doc);
    var titles = {class:'Class Performance Report', dept:'Department Report', risk:'Academic Risk Report'};
    doc.save('EduPredict_'+kind+'_Report.pdf');
    logActivity('report', (titles[kind]||'Class Performance Report')+' exported as PDF.'); save();
    toast('Report downloaded.');
  });
}

function toCSV(rows){
  return rows.map(function(r){ return r.map(function(c){ var v=String(c==null?'':c); return /[",\n]/.test(v)? '"'+v.replace(/"/g,'""')+'"' : v; }).join(','); }).join('\n');
}
function exportStudentsCSV(){
  var rows=[['id','name','email','phone','department','semester','previousGPA','attendance','studyHours','assignmentCompletion','examScore','performanceScore','category','risk']];
  state.students.forEach(function(s){ var r=resOf(s); rows.push([s.id,s.name,s.email,s.phone||'',s.department,s.semester,s.previousGPA,s.attendance,s.studyHours,s.assignmentCompletion,s.examScore,r.score.toFixed(2),r.category,r.risk]); });
  downloadBlob(new Blob([toCSV(rows)],{type:'text/csv'}), 'edupredict-students.csv');
  logActivity('report','Student data exported as CSV.'); save(); toast('Student CSV downloaded.');
}
function exportHistoryCSV(){
  var rows=[['predictionId','studentId','studentName','date','gpa','attendance','studyHours','assignmentCompletion','examScore','score','category','risk','summary']];
  state.history.forEach(function(h){ var s=findStudent(h.studentId); rows.push([h.id,h.studentId,s?s.name:'',h.at,h.inputs.previousGPA,h.inputs.attendance,h.inputs.studyHours,h.inputs.assignmentCompletion,h.inputs.examScore,h.score.toFixed(2),h.category,h.risk,h.summary]); });
  downloadBlob(new Blob([toCSV(rows)],{type:'text/csv'}), 'edupredict-prediction-history.csv');
  toast('Prediction history CSV downloaded.');
}
function parseCSV(text){
  var rows=[], row=[], cur='', inQ=false;
  for(var i=0;i<text.length;i++){ var ch=text[i];
    if(inQ){ if(ch==='"'){ if(text[i+1]==='"'){cur+='"';i++;} else inQ=false; } else cur+=ch; }
    else if(ch==='"') inQ=true;
    else if(ch===','){ row.push(cur); cur=''; }
    else if(ch==='\n'){ row.push(cur); rows.push(row); row=[]; cur=''; }
    else if(ch!=='\r') cur+=ch;
  }
  if(cur!==''||row.length){ row.push(cur); rows.push(row); }
  return rows.filter(function(r){ return r.length>1 || (r[0]&&r[0].trim()); });
}
function importStudentsCSV(file){
  var reader=new FileReader();
  reader.onload=function(){
    try{
      var rows=parseCSV(String(reader.result));
      if(rows.length<2) throw new Error('No data rows found.');
      var head=rows[0].map(function(h){return h.trim().toLowerCase();});
      function col(name){ return head.indexOf(name); }
      var ci={id:col('id'),name:col('name'),email:col('email'),dept:col('department'),sem:col('semester'),gpa:col('previousgpa'),att:col('attendance'),study:col('studyhours'),assign:col('assignmentcompletion'),exam:col('examscore'),phone:col('phone')};
      if(ci.id<0||ci.name<0||ci.gpa<0) throw new Error('Required columns missing: id, name, previousGPA.');
      var added=0, skipped=0;
      for(var i=1;i<rows.length;i++){
        var r=rows[i], id=(r[ci.id]||'').trim().toUpperCase(), name=(r[ci.name]||'').trim();
        var gpa=parseFloat(r[ci.gpa]), att=ci.att>=0?parseFloat(r[ci.att]):80, study=ci.study>=0?parseFloat(r[ci.study]):3, assign=ci.assign>=0?parseFloat(r[ci.assign]):80, exam=ci.exam>=0?parseFloat(r[ci.exam]):60;
        var dept=ci.dept>=0? (r[ci.dept]||'').trim():'', sem=ci.sem>=0?parseInt(r[ci.sem],10):1;
        var email=ci.email>=0? (r[ci.email]||'').trim():'';
        var valid = id && name.length>=3 && !isNaN(gpa)&&gpa>=0&&gpa<=4 && !isNaN(att)&&att>=0&&att<=100 && !isNaN(exam)&&exam>=0&&exam<=100 && !findStudent(id);
        if(DEPARTMENTS.indexOf(dept)<0) dept = state.settings.defaultDepartment;
        if(!(sem>=1&&sem<=8)) sem=1;
        if(!valid){ skipped++; continue; }
        if(isNaN(study)||study<0||study>12) study=3;
        if(isNaN(assign)||assign<0||assign>100) assign=80;
        var ns={id:id,name:name,email:email||id.toLowerCase()+'@demo.edu',phone:ci.phone>=0?(r[ci.phone]||'').trim():'',department:dept,semester:sem,previousGPA:gpa,attendance:att,studyHours:study,assignmentCompletion:assign,examScore:exam,subjectScores:subj(dept,exam),createdAt:new Date().toISOString(),updatedAt:new Date().toISOString()};
        state.students.push(ns); added++;
      }
      if(added) logActivity('student','CSV import added '+added+' student(s).');
      save(); renderApp();
      toast('Import complete: '+added+' added, '+skipped+' skipped (invalid or duplicate).');
    }catch(e){ toast('Import failed: '+e.message); }
  };
  reader.readAsText(file);
}

/* ============================================================
   PAGE: ANALYTICS & REPORTS
   ============================================================ */
function renderAnalytics(el){
  var results=state.students.map(function(s){return {s:s,r:resOf(s)};});
  var semMap={}; results.forEach(function(x){ (semMap[x.s.semester]=semMap[x.s.semester]||[]).push(x.r.score); });
  var semItems=Object.keys(semMap).sort().map(function(k){ var v=Math.round(semMap[k].reduce(function(a,b){return a+b;},0)/semMap[k].length*10)/10; return {label:'Sem '+k, value:v, display:v.toFixed(1)}; });
  var studyItems=state.students.slice().sort(function(a,b){return b.studyHours-a.studyHours;}).slice(0,8).map(function(s){return {label:s.name.split(' ')[0]+' '+ (s.name.split(' ')[1]?s.name.split(' ')[1][0]+'.':''), value:s.studyHours, display:s.studyHours+' hrs', color:'#7c3aed'};});
  var ranking=results.slice().sort(function(a,b){return b.r.score-a.r.score;});
  var rankingHtml = window.innerWidth<=700
    ? ranking.map(function(x,i){ return '<div class="mock-row" style="border-top:none;border-bottom:1px solid var(--line);cursor:pointer" data-action="go" data-arg="profile" data-arg2="'+x.s.id+'"><b style="width:1.4rem;flex:none">'+(i+1)+'</b><div style="flex:1;min-width:0"><b style="font-size:.92rem">'+esc(x.s.name)+'</b><br/><small style="color:var(--muted)">'+x.s.id+' · '+DEPT_SHORT[x.s.department]+'</small></div><span style="text-align:right"><b>'+x.r.score.toFixed(2)+'</b><br/>'+riskBadge(x.r.risk)+'</span></div>'; }).join('')
    : '<div class="tbl-wrap" style="box-shadow:none"><table class="tbl"><thead><tr><th>#</th><th>Student</th><th>Department</th><th>Score</th><th>Category</th><th>Risk</th></tr></thead><tbody>'+
      ranking.map(function(x,i){ return '<tr style="cursor:pointer" data-action="go" data-arg="profile" data-arg2="'+x.s.id+'"><td><b>'+(i+1)+'</b></td><td><b>'+esc(x.s.name)+'</b> <small style="color:var(--muted)">'+x.s.id+'</small></td><td>'+DEPT_SHORT[x.s.department]+'</td><td><b>'+x.r.score.toFixed(2)+'</b></td><td>'+catBadge(x.r.category)+'</td><td>'+riskBadge(x.r.risk)+'</td></tr>'; }).join('')+
      '</tbody></table></div>';
  var dist=['Excellent','Good','Average','Poor'].map(function(c){return {label:c, value:results.filter(function(x){return x.r.category===c;}).length, color:CAT_COLORS[c]};});
  var riskParts=[{label:'Low',value:results.filter(function(x){return x.r.risk==='Low';}).length,color:RISK_COLORS.Low,total:results.length},{label:'Medium',value:results.filter(function(x){return x.r.risk==='Medium';}).length,color:RISK_COLORS.Medium,total:results.length},{label:'High',value:results.filter(function(x){return x.r.risk==='High';}).length,color:RISK_COLORS.High,total:results.length}];
  el.innerHTML =
  '<div class="grid-2" style="margin-bottom:1rem"><div class="card"><h3>Performance Distribution</h3><p class="sub">All students by category</p>'+barChartSVG(dist,'#2563eb')+'</div>'+
  '<div class="card"><h3>Academic Risk Distribution</h3><p class="sub">Support priority overview</p>'+donutSVG(riskParts)+'</div></div>'+
  '<div class="grid-2" style="margin-bottom:1rem"><div class="card"><h3>Semester Comparison</h3><p class="sub">Average estimated score per semester</p>'+hBarChartSVG(semItems,100)+'</div>'+
  '<div class="card"><h3>Study Hours Comparison</h3><p class="sub">Top 8 students by daily study hours</p>'+hBarChartSVG(studyItems,10)+'</div></div>'+
  '<div class="card" style="margin-bottom:1rem"><h3>Student Ranking</h3><p class="sub">Ranked by estimated performance score</p>'+rankingHtml+'</div>'+
  '<div class="grid-2"><div class="card"><h3>Generate Reports (PDF)</h3><p class="sub">Visual reports — KPI cards, charts and clean tables</p><div style="display:flex;flex-direction:column;gap:.55rem">'+
    '<div class="field" style="margin:0"><label for="repStudent">Individual Student Report</label><div style="display:flex;gap:.5rem"><select id="repStudent" style="flex:1">'+state.students.map(function(s){return '<option value="'+s.id+'">'+esc(s.name)+' ('+s.id+')</option>';}).join('')+'</select><button class="btn btn-primary btn-sm" data-action="export-report-student">'+icon('download',15)+' PDF</button></div></div>'+
    repRow('Class Performance Report','Whole-cohort summary with full ranking','class')+
    repRow('Department Report','Per-department averages and member lists','dept')+
    repRow('Academic Risk Report','Students grouped by risk with recommended actions','risk')+
  '</div></div>'+
  '<div class="card"><h3>Data Exchange (CSV)</h3><p class="sub">Move data in and out of this browser workspace</p><div style="display:flex;flex-direction:column;gap:.55rem">'+
    '<button class="btn btn-ghost" style="justify-content:flex-start" data-action="export-students-csv">'+icon('download',16)+' Export Students CSV</button>'+
    '<button class="btn btn-ghost" style="justify-content:flex-start" data-action="export-history-csv">'+icon('download',16)+' Export Prediction History CSV</button>'+
    '<label class="btn btn-ghost" style="justify-content:flex-start;cursor:pointer">'+icon('upload',16)+' Import Students CSV<input type="file" accept=".csv,text/csv" style="display:none" data-action="import-csv"/></label>'+
    '<p style="font-size:.82rem;color:var(--muted);margin:.2rem 0 0">Import expects a header row with: id, name, email, department, semester, previousGPA, attendance, studyHours, assignmentCompletion, examScore. Invalid or duplicate rows are skipped and reported.</p>'+
  '</div></div></div>';
}
function repRow(t,d,fn){ return '<div style="display:flex;justify-content:space-between;gap:.8rem;align-items:center;border:1px solid var(--line);border-radius:12px;padding:.65rem .8rem"><div><b style="font-size:.92rem">'+t+'</b><br/><small style="color:var(--muted)">'+d+'</small></div><button class="btn btn-ghost btn-sm" data-action="export-class-pdf" data-arg="'+fn+'">'+icon('download',15)+' PDF</button></div>'; }

/* ============================================================
   PAGE: STUDY PLANNER
   ============================================================ */
let planStudent = '';
function renderPlanner(el){
  var me = state.role==='student' ? findStudent(state.myStudentId) : null;
  var sid = me ? me.id : (planStudent && findStudent(planStudent) ? planStudent : (state.students[0]||{}).id);
  planStudent = sid;
  var s = findStudent(sid);
  if(!s){ el.innerHTML='<div class="card empty">'+icon('calendar',44)+'<p><b>No students yet.</b></p><p>Planner tasks are attached to a student — add a student first, then plan their study tasks here.</p></div>'; return; }
  var tasks = state.tasks.filter(function(t){return t.studentId===sid;});
  var t = todayISO();
  var todays = tasks.filter(function(x){return x.date===t;});
  var upcoming = tasks.filter(function(x){return x.date>t && !x.done;}).sort(function(a,b){return a.date<b.date?-1:1;});
  var completed = tasks.filter(function(x){return x.done;});
  var weekAgo = new Date(); weekAgo.setDate(weekAgo.getDate()-7);
  var weekTasks = tasks.filter(function(x){return new Date(x.date)>=weekAgo && new Date(x.date)<=new Date();});
  var weekPct = weekTasks.length? Math.round(weekTasks.filter(function(x){return x.done;}).length/weekTasks.length*100):0;
  var subjMin = {}; tasks.forEach(function(x){ subjMin[x.subject]=(subjMin[x.subject]||0)+(x.minutes||0); });
  var subjItems = Object.keys(subjMin).map(function(k){return {label:k, value:subjMin[k], display:Math.floor(subjMin[k]/60)+'h '+(subjMin[k]%60)+'m', color:'#0ea5e9'};});
  var pct = tasks.length? Math.round(completed.length/tasks.length*100):0;
  function taskHTML(x){
    var canModify = state.role!=='student' || !x.assignedBy;
    var statusBadge = x.done ? '<span class="badge b-low">'+icon('check',11)+' Completed</span>' : (x.date<t ? '<span class="badge b-high">Overdue</span>' : '<span class="badge b-medium">Pending</span>');
    return '<div class="task-item'+(x.done?' done':'')+'"><button class="check'+(x.done?' on':'')+'" aria-label="Toggle complete" data-action="task-toggle" data-arg="'+x.id+'">'+(x.done?icon('check',15):'')+'</button>'+
    '<div style="flex:1;min-width:0"><div class="t-title" style="font-weight:600;font-size:.93rem">'+esc(x.title)+'</div>'+
    (x.description? '<div style="font-size:.86rem;color:var(--ink2)">'+esc(x.description)+'</div>' : '')+
    '<small style="color:var(--muted)">'+esc(x.subject)+' · Due '+fmtDate(x.date)+' · '+(x.minutes||0)+' min</small>'+
    '<div style="display:flex;gap:.4rem;flex-wrap:wrap;margin-top:.4rem">'+(x.assignedBy? '<span class="badge b-good">Assigned by '+esc(x.assignedBy)+'</span>' : '<span class="badge b-neutral">Personal task</span>')+statusBadge+'</div></div>'+
    '<span class="badge '+(x.priority==='High'?'b-high':x.priority==='Medium'?'b-medium':'b-low')+'">'+x.priority+'</span>'+
    (canModify? '<button class="icon-btn" aria-label="Edit task" data-action="task-edit" data-arg="'+x.id+'">'+icon('edit',15)+'</button><button class="icon-btn" aria-label="Delete task" data-action="task-delete" data-arg="'+x.id+'">'+icon('trash',15)+'</button>' : '')+'</div>';
  }
  el.innerHTML =
  '<div style="display:flex;gap:.8rem;flex-wrap:wrap;align-items:end;margin-bottom:1rem">'+
  (me? '' : '<div class="field" style="margin:0;min-width:230px"><label for="planStudentSel">Planner for</label><select id="planStudentSel">'+state.students.map(function(x){return '<option value="'+x.id+'" '+(x.id===sid?'selected':'')+'>'+esc(x.name)+' ('+x.id+')</option>';}).join('')+'</select></div>')+
  '<button class="btn btn-primary" data-action="task-new">'+icon('plus',16)+' Add Study Task</button>'+
  (canManage()? '<button class="btn btn-ghost" data-action="task-assign" data-arg="'+sid+'">'+icon('target',16)+' Assign Task to '+esc(s.name.split(' ')[0])+'</button>' : '')+
  '<span style="margin-left:auto" class="badge b-neutral">'+pct+'% complete overall</span></div>'+
  assignedCardHTML(s, tasks, t)+
  '<div class="grid-3" style="margin-bottom:1rem">'+
    statMini('Today\u2019s Tasks', todays.length, todays.filter(function(x){return x.done;}).length+' completed')+
    statMini('Upcoming Tasks', upcoming.length, 'not yet due')+
    statMini('Weekly Progress', weekPct+'%', weekTasks.filter(function(x){return x.done;}).length+' of '+weekTasks.length+' tasks this week done')+
  '</div>'+
  '<div class="grid-2" style="align-items:start"><div>'+
    '<div class="card" style="margin-bottom:1rem"><h3>Today</h3><p class="sub">'+fmtDate(t)+'</p>'+(todays.length? todays.map(taskHTML).join('') : '<div class="empty">No tasks scheduled for today.</div>')+'</div>'+
    '<div class="card"><h3>Upcoming</h3><p class="sub">Future study sessions</p>'+(upcoming.length? upcoming.map(taskHTML).join('') : '<div class="empty">Nothing upcoming. Add a task to plan ahead.</div>')+'</div>'+
  '</div><div>'+
    '<div class="card" style="margin-bottom:1rem"><h3>Subject-wise Planned Time</h3><p class="sub">Across all tasks for '+(s?esc(s.name.split(' ')[0]):'this student')+'</p>'+(subjItems.length? hBarChartSVG(subjItems, Math.max.apply(null, subjItems.map(function(i){return i.value;}))) : '<div class="empty">No tasks yet.</div>')+'</div>'+
    '<div class="card"><h3>Completed</h3><p class="sub">'+completed.length+' task(s) finished</p>'+(completed.length? completed.map(taskHTML).join('') : '<div class="empty">Completed tasks will appear here.</div>')+'</div>'+
  '</div></div>';
  var sel=document.getElementById('planStudentSel');
  if(sel) sel.addEventListener('change', function(){ planStudent=sel.value; renderApp(); });
}
function statMini(label, big, sub){ return '<div class="card" style="text-align:center"><b style="font-size:1.7rem;font-family:Sora,sans-serif;display:block">'+big+'</b><span style="font-weight:600;font-size:.9rem">'+label+'</span><br/><small style="color:var(--muted)">'+sub+'</small></div>'; }
function assignedCardHTML(s, tasks, t){
  var assigned = tasks.filter(function(x){return !!x.assignedBy;}).slice().sort(function(a,b){
    if(a.done!==b.done) return a.done?1:-1;
    return a.date<b.date?-1:1;
  });
  var mine = state.role==='student';
  var title = mine? 'Assigned to You' : 'Assigned by Staff';
  var sub = mine? 'Tasks your teachers have given you — tick the circle when one is done' : 'Tasks an Administrator or Teacher assigned to '+esc(s.name.split(' ')[0])+', with completion status';
  var body;
  if(!assigned.length){
    body = '<div class="empty">'+icon('target',44)+'<p><b>'+(mine? 'No tasks assigned to you yet.' : 'No assigned tasks for this student yet.')+'</b></p><p>'+(mine? 'When a teacher assigns you a task, it will appear here and in the lists below.' : 'Use the Assign Task button above to give '+esc(s.name.split(' ')[0])+' a task with a subject, deadline and priority.')+'</p></div>';
  } else {
    body = assigned.map(function(x){
      var status = x.done? '<span class="badge b-low">'+icon('check',11)+' Completed</span>' : (x.date<t? '<span class="badge b-high">Overdue</span>' : '<span class="badge b-medium">Pending</span>');
      var canModify = state.role!=='student';
      return '<div class="task-item'+(x.done?' done':'')+'"><button class="check'+(x.done?' on':'')+'" aria-label="Toggle complete" data-action="task-toggle" data-arg="'+x.id+'">'+(x.done?icon('check',15):'')+'</button>'+
      '<div style="flex:1;min-width:0"><div class="t-title" style="font-weight:600;font-size:.93rem">'+esc(x.title)+'</div>'+
      (x.description? '<div style="font-size:.86rem;color:var(--ink2)">'+esc(x.description)+'</div>' : '')+
      '<small style="color:var(--muted)">'+esc(x.subject)+' · Due '+fmtDate(x.date)+' · Assigned by '+esc(x.assignedBy)+(x.done&&x.completedAt?' · Completed '+fmtDate(x.completedAt):'')+'</small>'+
      '<div style="display:flex;gap:.4rem;flex-wrap:wrap;margin-top:.4rem">'+status+'</div></div>'+
      '<span class="badge '+(x.priority==='High'?'b-high':x.priority==='Medium'?'b-medium':'b-low')+'">'+x.priority+'</span>'+
      (canModify? '<button class="icon-btn" aria-label="Edit assigned task" data-action="task-edit" data-arg="'+x.id+'">'+icon('edit',15)+'</button><button class="icon-btn" aria-label="Delete assigned task" data-action="task-delete" data-arg="'+x.id+'">'+icon('trash',15)+'</button>' : '')+'</div>';
    }).join('');
  }
  return '<div class="card" style="margin-bottom:1rem"><h3>'+title+'</h3><p class="sub">'+sub+'</p>'+body+'</div>';
}
function taskForm(id){
  var x = id? state.tasks.find(function(t){return t.id===id;}) : null;
  var sid = x? x.studentId : planStudent;
  var s = findStudent(sid);
  var subjects = s? SUBJECTS[s.department] : SUBJECTS[DEPARTMENTS[0]];
  modalRoot.innerHTML =
  '<div class="modal-bg" data-action="modal-backdrop"><div class="modal" role="dialog" aria-modal="true" style="max-width:480px">'+
  '<div style="display:flex;justify-content:space-between;align-items:flex-start"><h3>'+(x?'Edit Study Task':'Add Study Task')+'</h3><button class="icon-btn" aria-label="Close" data-action="close-modal">'+icon('x')+'</button></div>'+
  '<form id="taskFormEl" novalidate style="margin-top:.8rem">'+
  (x&&x.assignedBy? '<p style="margin:0 0 .6rem"><span class="badge b-good">Assigned by '+esc(x.assignedBy)+'</span> <small style="color:var(--muted)">for '+esc(s?s.name:'')+'</small></p>' : '')+
  fld('tfTitle','Task title','text', x?x.title:'', 'e.g. Revise chapter 4')+
  '<div class="field"><label for="tfDesc">Description (optional)</label><textarea id="tfDesc" rows="2" placeholder="What exactly should be done?">'+esc(x&&x.description?x.description:'')+'</textarea><span class="err"></span></div>'+
  '<div class="field"><label for="tfSubject">Subject</label><select id="tfSubject">'+subjects.map(function(sb){return '<option '+(x&&x.subject===sb?'selected':'')+'>'+esc(sb)+'</option>';}).join('')+'</select><span class="err">Choose a subject.</span></div>'+
  '<div class="form-grid">'+ fld('tfDate','Date','date', x?x.date:todayISO(),'','') +
  '<div class="field"><label for="tfPriority">Priority</label><select id="tfPriority">'+['High','Medium','Low'].map(function(p){return '<option '+(x&&x.priority===p?'selected':'')+'>'+p+'</option>';}).join('')+'</select><span class="err"></span></div></div>'+
  fld('tfMinutes','Planned minutes','number', x?x.minutes:45,'45','min="5" max="600" step="5"')+
  '<div style="display:flex;gap:.6rem;justify-content:flex-end"><button type="button" class="btn btn-ghost" data-action="close-modal">Cancel</button><button class="btn btn-primary" type="submit">'+(x?'Save Task':'Add Task')+'</button></div></form></div></div>';
  document.getElementById('taskFormEl').addEventListener('submit', function(ev){
    ev.preventDefault();
    var title=document.getElementById('tfTitle').value.trim();
    var date=document.getElementById('tfDate').value;
    var mins=parseInt(document.getElementById('tfMinutes').value,10);
    var ok=true;
    ok=markInvalid('tfTitle', title.length<3)&&ok;
    ok=markInvalid('tfDate', !date)&&ok;
    ok=markInvalid('tfMinutes', !(mins>=5&&mins<=600))&&ok;
    if(!ok){ toast('Please fix the highlighted fields.'); return; }
    var desc=document.getElementById('tfDesc').value.trim();
    if(x){ Object.assign(x,{title:title, description:desc, subject:document.getElementById('tfSubject').value, date:date, priority:document.getElementById('tfPriority').value, minutes:mins}); toast('Task updated.'); }
    else { var byStaff = canManage(); state.tasks.push({id:uid('task'), studentId:sid, title:title, description:desc, subject:document.getElementById('tfSubject').value, date:date, priority:document.getElementById('tfPriority').value, minutes:mins, done:false, assignedBy: byStaff? roleLabel() : null, assignedAt: byStaff? new Date().toISOString() : null}); logActivity('task','Study task added for '+(s?s.name:'')+': '+title+'.'); toast('Task added.'); }
    save(); closeModal(); renderApp();
  });
}
function toggleTask(id){
  var x=state.tasks.find(function(t){return t.id===id;}); if(!x) return;
  x.done=!x.done;
  var st=findStudent(x.studentId);
  if(x.done){
    x.completedAt=new Date().toISOString();
    if(x.assignedBy) logActivity('task','Assigned task completed: '+(st?st.name:'A student')+' finished "'+x.title+'" (assigned by '+x.assignedBy+').');
    toast('Task marked complete. Well done!');
  } else {
    x.completedAt=null;
    toast('Task marked as not done.');
  }
  save(); renderApp();
}
function deleteTask(id){ state.tasks=state.tasks.filter(function(t){return t.id!==id;}); save(); toast('Task deleted.'); renderApp(); }
function assignTaskForm(studentId){
  if(!canManage()){ toast('Only Administrators and Teachers can assign tasks.'); return; }
  if(!state.students.length){ toast('Add a student first, then assign tasks.'); return; }
  var sid = (studentId && findStudent(studentId)) ? studentId : (planStudent && findStudent(planStudent) ? planStudent : state.students[0].id);
  function subjectOptions(forSid, selected){
    var st=findStudent(forSid); var subs = st? SUBJECTS[st.department] : SUBJECTS[DEPARTMENTS[0]];
    return subs.map(function(sb){return '<option '+(selected===sb?'selected':'')+'>'+esc(sb)+'</option>';}).join('');
  }
  modalRoot.innerHTML =
  '<div class="modal-bg" data-action="modal-backdrop"><div class="modal" role="dialog" aria-modal="true" aria-label="Assign task" style="max-width:520px">'+
  '<div style="display:flex;justify-content:space-between;align-items:flex-start"><div><h3>Assign Task to a Student</h3><p style="color:var(--muted);margin:.2rem 0 0">The task appears in that student\u2019s own Study Planner only.</p></div><button class="icon-btn" aria-label="Close" data-action="close-modal">'+icon('x')+'</button></div>'+
  '<form id="assignFormEl" novalidate style="margin-top:.9rem">'+
  '<div class="field"><label for="afStudent">Student</label><select id="afStudent">'+state.students.map(function(x){return '<option value="'+x.id+'" '+(x.id===sid?'selected':'')+'>'+esc(x.name)+' ('+x.id+')</option>';}).join('')+'</select><span class="err">Choose a student.</span></div>'+
  fld('afTitle','Task title','text','', 'e.g. Solve the chapter 5 problem set')+
  '<div class="field"><label for="afDesc">Description (optional)</label><textarea id="afDesc" rows="2" placeholder="Add details, chapters or instructions for the student"></textarea><span class="err"></span></div>'+
  '<div class="field"><label for="afSubject">Subject</label><select id="afSubject">'+subjectOptions(sid,'')+'</select><span class="err">Choose a subject.</span></div>'+
  '<div class="form-grid">'+
  '<div class="field"><label for="afDate">Deadline</label><input id="afDate" type="date" value="'+todayISO()+'"/><span class="err">Pick a deadline.</span></div>'+
  '<div class="field"><label for="afPriority">Priority</label><select id="afPriority">'+['High','Medium','Low'].map(function(p){return '<option '+(p==='Medium'?'selected':'')+'>'+p+'</option>';}).join('')+'</select><span class="err"></span></div></div>'+
  fld('afMinutes','Planned minutes','number',45,'45','min="5" max="600" step="5"')+
  '<div style="display:flex;gap:.6rem;justify-content:flex-end"><button type="button" class="btn btn-ghost" data-action="close-modal">Cancel</button><button class="btn btn-primary" type="submit">'+icon('check',15)+' Assign Task</button></div></form></div></div>';
  var stuSel=document.getElementById('afStudent');
  stuSel.addEventListener('change', function(){ document.getElementById('afSubject').innerHTML = subjectOptions(stuSel.value,''); });
  document.getElementById('assignFormEl').addEventListener('submit', function(ev){
    ev.preventDefault();
    var targetId=stuSel.value;
    var target=findStudent(targetId);
    var title=document.getElementById('afTitle').value.trim();
    var date=document.getElementById('afDate').value;
    var mins=parseInt(document.getElementById('afMinutes').value,10);
    var ok=true;
    ok=markInvalid('afTitle', title.length<3)&&ok;
    ok=markInvalid('afDate', !date)&&ok;
    ok=markInvalid('afMinutes', !(mins>=5&&mins<=600))&&ok;
    if(!ok){ toast('Please fix the highlighted fields.'); return; }
    var task={id:uid('task'), studentId:targetId, title:title, description:document.getElementById('afDesc').value.trim(),
      subject:document.getElementById('afSubject').value, date:date, priority:document.getElementById('afPriority').value,
      minutes:mins, done:false, assignedBy:roleLabel(), assignedAt:new Date().toISOString(), completedAt:null};
    state.tasks.push(task);
    logActivity('task','Task assigned to '+(target?target.name:targetId)+' by '+roleLabel()+': "'+title+'" — due '+fmtDate(date)+'.');
    save(); closeModal(); renderApp();
    toast('Task assigned to '+(target?target.name:targetId)+'.');
  });
}

/* ============================================================
   PAGE: HISTORY (predictions + activity, compare)
   ============================================================ */
let histUI = {q:'', student:'', compare:[]};
function renderHistory(el){
  if(state.role==='student'){
    var mine = state.history.filter(function(h){return h.studentId===state.myStudentId;});
    el.innerHTML = '<div class="card"><h3>My Assessment History</h3><p class="sub">Predictions your teachers have saved for you</p>'+
    (mine.length? mine.map(function(h){return histRow(h);}).join('') : '<div class="empty">No saved assessments yet.</div>')+'</div>';
    return;
  }
  var list = state.history.filter(function(h){
    var s=findStudent(h.studentId);
    if(histUI.student && h.studentId!==histUI.student) return false;
    if(histUI.q){ var q=histUI.q.toLowerCase(); if(!((s&&s.name.toLowerCase().indexOf(q)>-1)||h.studentId.toLowerCase().indexOf(q)>-1)) return false; }
    return true;
  });
  el.innerHTML =
  '<div class="seg" style="margin-bottom:1rem"><button class="on" id="tabPred">Prediction History ('+state.history.length+')</button><button id="tabAct">Activity Log ('+state.activities.length+')</button></div>'+
  '<div id="histBody"></div>';
  document.getElementById('tabPred').onclick=function(){ drawPredHistory(list); setTabs(true); };
  document.getElementById('tabAct').onclick=function(){ drawActivity(); setTabs(false); };
  function setTabs(pred){ document.getElementById('tabPred').classList.toggle('on',pred); document.getElementById('tabAct').classList.toggle('on',!pred); }
  drawPredHistory(list);
}
function histRow(h){
  var s=findStudent(h.studentId);
  return '<div class="mock-row" style="border-top:none;border-bottom:1px solid var(--line)"><span class="avatar">'+(s?initials(s.name):'?')+'</span><div style="min-width:0"><b style="font-size:.92rem">'+(s?esc(s.name):h.studentId)+'</b> · <b>'+h.score.toFixed(2)+'</b> '+catBadge(h.category)+' '+riskBadge(h.risk)+'<br/><small style="color:var(--muted)">'+fmtTime(h.at)+' · GPA '+h.inputs.previousGPA+' · Att '+h.inputs.attendance+'% · Study '+h.inputs.studyHours+'h · Assign '+h.inputs.assignmentCompletion+'% · Exam '+h.inputs.examScore+' · Priorities: '+esc(h.summary)+'</small></div></div>';
}
function drawPredHistory(list){
  var body=document.getElementById('histBody'); if(!body) return;
  var cmp = histUI.compare.map(function(id){ return state.history.find(function(h){return h.id===id;}); }).filter(Boolean);
  body.innerHTML =
  '<div class="filters"><div class="search-box">'+icon('search',17)+'<input id="hQ" type="search" placeholder="Search by student name or ID…" value="'+esc(histUI.q)+'"/></div>'+
  '<div class="field"><label for="hStudent">Student</label><select id="hStudent"><option value="">All students</option>'+state.students.map(function(s){return '<option value="'+s.id+'" '+(histUI.student===s.id?'selected':'')+'>'+esc(s.name)+'</option>';}).join('')+'</select></div></div>'+
  (cmp.length===2? '<div class="card" style="margin-bottom:1rem"><h3>Comparison</h3><div class="vs-grid"><div style="text-align:center"><b>'+(findStudent(cmp[0].studentId)||{}).name+'</b><div class="ring-num" style="font-size:2rem">'+cmp[0].score.toFixed(2)+'</div><small style="color:var(--muted)">'+fmtTime(cmp[0].at)+'</small><p>'+catBadge(cmp[0].category)+' '+riskBadge(cmp[0].risk)+'</p></div><div class="vs-badge">VS</div><div style="text-align:center"><b>'+(findStudent(cmp[1].studentId)||{}).name+'</b><div class="ring-num" style="font-size:2rem;color:var(--blue2)">'+cmp[1].score.toFixed(2)+'</div><small style="color:var(--muted)">'+fmtTime(cmp[1].at)+'</small><p>'+catBadge(cmp[1].category)+' '+riskBadge(cmp[1].risk)+'</p></div></div><p style="text-align:center;margin:.6rem 0 0">Difference: <b class="'+(cmp[1].score>=cmp[0].score?'delta-up':'delta-down')+'">'+(cmp[1].score-cmp[0].score>=0?'+':'')+(cmp[1].score-cmp[0].score).toFixed(2)+' points</b> (newer vs older selection order)</p></div>' : '<p style="color:var(--muted);font-size:.88rem">Tick “Compare” on any two records to see them side by side.</p>')+
  '<div class="card">'+(list.length? list.map(function(h){
    return '<div class="mock-row" style="border-top:none;border-bottom:1px solid var(--line)"><label style="display:flex;align-items:center;gap:.4rem;font-size:.85rem;cursor:pointer;min-height:2.25rem"><input type="checkbox" '+(histUI.compare.indexOf(h.id)>-1?'checked':'')+' data-action="hist-compare" data-arg="'+h.id+'"/> Compare</label><div style="flex:1;min-width:0">'+histRowInner(h)+'</div><button class="icon-btn" aria-label="Delete history record" data-action="hist-delete" data-arg="'+h.id+'">'+icon('trash',15)+'</button></div>';
  }).join('') : '<div class="empty">'+icon('history',44)+'<p><b>No saved predictions yet.</b></p><p>Run an analysis on the Prediction page and choose “Save Prediction”.</p></div>')+'</div>';
  document.getElementById('hQ').addEventListener('input', function(ev){ histUI.q=ev.target.value; renderApp();
    var q=document.getElementById('hQ'); if(q){ q.focus(); var v=q.value; q.value=''; q.value=v; } });
  document.getElementById('hStudent').addEventListener('change', function(ev){ histUI.student=ev.target.value; renderApp(); });
}
function histRowInner(h){
  var s=findStudent(h.studentId);
  return '<b style="font-size:.92rem">'+(s?esc(s.name):h.studentId)+'</b> · <b>'+h.score.toFixed(2)+'</b> '+catBadge(h.category)+' '+riskBadge(h.risk)+'<br/><small style="color:var(--muted)">'+fmtTime(h.at)+' · GPA '+h.inputs.previousGPA+' · Att '+h.inputs.attendance+'% · Study '+h.inputs.studyHours+'h · Assign '+h.inputs.assignmentCompletion+'% · Exam '+h.inputs.examScore+'</small>';
}
function toggleCompare(id){
  var i=histUI.compare.indexOf(id);
  if(i>-1) histUI.compare.splice(i,1); else { histUI.compare.push(id); if(histUI.compare.length>2) histUI.compare.shift(); }
  renderApp();
}
function deleteHistory(id){ state.history=state.history.filter(function(h){return h.id!==id;}); histUI.compare=histUI.compare.filter(function(x){return x!==id;}); save(); toast('History record deleted.'); renderApp(); }
function drawActivity(){
  var body=document.getElementById('histBody'); if(!body) return;
  var ic={student:'users',update:'edit',prediction:'target',risk:'alert',report:'file',system:'spark',task:'calendar'};
  body.innerHTML='<div class="card"><h3>Activity Log</h3><p class="sub">Everything that happened in this workspace, newest first</p>'+
  (state.activities.length? state.activities.map(function(a){ return '<div class="notif-item"><span class="logo-mark" style="width:34px;height:34px;border-radius:10px;background:var(--surface2);color:var(--blue2);box-shadow:none;border:1px solid var(--line)">'+icon(ic[a.type]||'bell',16)+'</span><div><p style="font-size:.9rem">'+esc(a.text)+'</p><small>'+fmtTime(a.at)+'</small></div></div>'; }).join('') : '<div class="empty">No activity recorded.</div>')+'</div>';
}

/* ============================================================
   PAGE: SETTINGS
   ============================================================ */
function renderSettings(el){
  var st=state.settings;
  el.innerHTML =
  '<div class="grid-2" style="align-items:start"><div>'+
  '<div class="card" style="margin-bottom:1rem"><h3>General</h3><p class="sub">Workspace identity and defaults for new students</p>'+
    '<div class="field"><label for="setAppName">Application Name</label><input id="setAppName" value="'+esc(st.appName)+'"/></div>'+
    '<div class="field"><label for="setDept">Default Department</label><select id="setDept">'+DEPARTMENTS.map(function(d){return '<option '+(st.defaultDepartment===d?'selected':'')+' value="'+esc(d)+'">'+esc(d)+'</option>';}).join('')+'</select></div>'+
    '<div class="field"><label for="setSem">Default Semester</label><input id="setSem" type="number" min="1" max="8" value="'+st.defaultSemester+'"/></div>'+
    '<button class="btn btn-primary btn-sm" data-action="save-general">Save General Settings</button></div>'+
  '<div class="card"><h3>Appearance</h3><p class="sub">Theme applies instantly across the whole app</p>'+
    '<div class="seg"><button class="'+(document.documentElement.getAttribute('data-theme')!=='dark'?'on':'')+'" data-action="set-theme" data-arg="light">'+icon('sun',15)+' Light</button><button class="'+(document.documentElement.getAttribute('data-theme')==='dark'?'on':'')+'" data-action="set-theme" data-arg="dark">'+icon('moon',15)+' Dark</button></div>'+
    '<p style="font-size:.85rem;color:var(--muted)">With no manual choice, EduPredict follows your device\u2019s light/dark setting.</p></div>'+
  '</div><div>'+
  '<div class="card" style="margin-bottom:1rem"><h3>Scoring Weights</h3><p class="sub">Weights must total exactly 100%. Changing them recalculates every score in the app immediately.</p>'+
    FACTORS.map(function(f){ return '<div class="field"><label for="w-'+f.key+'">'+f.label+' (%)</label><input id="w-'+f.key+'" type="number" min="0" max="100" value="'+st.weights[f.key]+'"/></div>'; }).join('')+
    '<p id="wTotal" style="font-weight:700"></p>'+
    '<button class="btn btn-primary btn-sm" data-action="save-weights">Apply Weights &amp; Recalculate</button></div>'+
  '<div class="card" style="margin-bottom:1rem"><h3>Warning Thresholds</h3><p class="sub">A warning appears when a factor falls below its threshold</p>'+
    '<div class="field"><label for="tAtt">Attendance warning below (%)</label><input id="tAtt" type="number" min="0" max="100" value="'+st.thresholds.attendanceWarn+'"/></div>'+
    '<div class="field"><label for="tExam">Exam warning below</label><input id="tExam" type="number" min="0" max="100" value="'+st.thresholds.examWarn+'"/></div>'+
    '<div class="field"><label for="tAssign">Assignment warning below (%)</label><input id="tAssign" type="number" min="0" max="100" value="'+st.thresholds.assignmentWarn+'"/></div>'+
    '<div class="field"><label for="tStudy">Study-habit warning below (hrs/day)</label><input id="tStudy" type="number" min="0" max="12" step="0.5" value="'+st.thresholds.studyWarn+'"/></div>'+
    '<div class="field"><label for="tScale">GPA Scale</label><input id="tScale" type="number" min="3" max="5" step="0.5" value="'+st.gpaScale+'"/></div>'+
    '<button class="btn btn-primary btn-sm" data-action="save-thresholds">Save Thresholds</button></div>'+
  '<div class="card"><h3>Data Management</h3><p class="sub">This demo stores everything locally in your browser</p><div style="display:flex;flex-direction:column;gap:.55rem">'+
    '<button class="btn btn-ghost" style="justify-content:flex-start" data-action="export-all">'+icon('download',16)+' Export All Data (JSON backup)</button>'+
    '<label class="btn btn-ghost" style="justify-content:flex-start;cursor:pointer">'+icon('upload',16)+' Import Students CSV<input type="file" accept=".csv,text/csv" style="display:none" data-action="import-csv"/></label>'+
    '<button class="btn btn-ghost" style="justify-content:flex-start" data-action="reset-demo">'+icon('history',16)+' Reset Demo Data (restore 20 students)</button>'+
    '<button class="btn btn-danger" style="justify-content:flex-start" data-action="clear-all">'+icon('trash',16)+' Clear Application Data</button>'+
  '</div></div></div></div>';
  updateWeightTotal();
  FACTORS.forEach(function(f){ document.getElementById('w-'+f.key).addEventListener('input', updateWeightTotal); });
}
function updateWeightTotal(){
  var total=FACTORS.reduce(function(a,f){ var v=parseFloat((document.getElementById('w-'+f.key)||{}).value); return a+(isNaN(v)?0:v); },0);
  var el=document.getElementById('wTotal'); if(!el) return;
  el.textContent='Current total: '+total+'% '+(total===100?'✓':'— must equal 100% to apply');
  el.style.color = total===100? 'var(--emerald)':'var(--rose)';
}
function saveWeights(){
  var total=0, w={};
  FACTORS.forEach(function(f){ var v=parseFloat(document.getElementById('w-'+f.key).value); w[f.key]=isNaN(v)?0:v; total+=w[f.key]; });
  if(total!==100){ toast('Weights must total exactly 100% (currently '+total+'%).'); return; }
  state.settings.weights=w; logActivity('system','Scoring weights updated — all scores recalculated.'); save(); renderApp();
  toast('Weights applied. Every score in the app has been recalculated.');
}
function saveThresholds(){
  state.settings.thresholds={attendanceWarn:parseFloat(document.getElementById('tAtt').value)||60, examWarn:parseFloat(document.getElementById('tExam').value)||40, assignmentWarn:parseFloat(document.getElementById('tAssign').value)||50, studyWarn:parseFloat(document.getElementById('tStudy').value)||2};
  state.settings.gpaScale=parseFloat(document.getElementById('tScale').value)||4;
  save(); renderApp(); toast('Thresholds saved and applied everywhere.');
}
function saveGeneral(){
  state.settings.appName=document.getElementById('setAppName').value.trim()||'EduPredict AI';
  state.settings.defaultDepartment=document.getElementById('setDept').value;
  var sem=parseInt(document.getElementById('setSem').value,10); state.settings.defaultSemester=(sem>=1&&sem<=8)?sem:5;
  save(); toast('General settings saved.');
}
function setTheme(t){ state.settings.theme=t; save(); applyTheme(); fxThemeAnim(); renderApp(); toast(t==='dark'?'Dark theme on.':'Light theme on.'); }
function exportAllData(){
  downloadBlob(new Blob([JSON.stringify(state,null,2)],{type:'application/json'}), 'edupredict-backup.json');
  logActivity('report','Full data backup exported (JSON).'); save(); toast('Backup downloaded.');
}
function resetDemo(){
  confirmDialog('Reset demo data?','This restores the original 20 fictional students, seed tasks and activity, and clears your changes, saved predictions and custom weights.','Reset Everything', function(){
    var role=state.role, theme=state.settings.theme;
    state=freshState(); state.role=role; state.settings.theme=theme;
    save(); page='overview'; toast('Demo data restored — 20 students loaded.'); renderApp();
  });
}
function clearAll(){
  confirmDialog('Clear application data?','This removes all students, tasks, history and settings stored in this browser. The app will restart with an empty workspace (demo data can be restored from Settings afterwards only by resetting).','Clear Data', function(){
    state.students=[]; state.history=[]; state.tasks=[]; state.activities=[]; state.settings=defaultSettings();
    logActivity('system','Application data cleared by the administrator.');
    save(); page='overview'; toast('All data cleared.'); renderApp();
  });
}

/* ============================================================
   PAGE: METHODOLOGY
   ============================================================ */
function renderMethodology(el){
  var st=state.settings;
  el.innerHTML =
  '<div class="card" style="margin-bottom:1rem"><h3 style="font-size:1.25rem">How EduPredict AI Calculates Scores</h3><p class="sub">Full transparency — the same rules the code runs, written in plain language</p>'+
  '<div class="method"><p><b>Step 1 — Normalize.</b> Each factor is converted to a 0–100 scale: GPA as <code>(GPA ÷ '+st.gpaScale+') × 100</code>, study hours as <code>(min(hours, 8) ÷ 8) × 100</code>, and attendance, assignment completion and exam score used directly as percentages.</p>'+
  '<p><b>Step 2 — Weight.</b> Score = <code>GPA<sub>norm</sub> × '+st.weights.gpa+'%</code> + <code>Attendance × '+st.weights.attendance+'%</code> + <code>Study<sub>norm</sub> × '+st.weights.study+'%</code> + <code>Assignments × '+st.weights.assignment+'%</code> + <code>Exam × '+st.weights.exam+'%</code>, rounded to two decimals. '+(canEdit()? 'Weights can be changed in Settings (they must total 100%).' : 'Weights are configured by the administrator.')+'</p>'+
  '<p><b>Step 3 — Classify.</b> Performance: 85+ Excellent · 70–84.99 Good · 50–69.99 Average · below 50 Poor. Academic risk indicator: 80+ Low · 60–79.99 Medium · below 60 High.</p>'+
  '<p><b>Step 4 — Warn.</b> Independent support warnings trigger when attendance &lt; '+st.thresholds.attendanceWarn+'%, exam score &lt; '+st.thresholds.examWarn+', assignment completion &lt; '+st.thresholds.assignmentWarn+'%, or study hours &lt; '+st.thresholds.studyWarn+' per day.</p>'+
  '<p><b>Step 5 — Recommend.</b> Deterministic rules map weak factors to advice (e.g. attendance below 75% → attend more consistently; exam below 60 → review past mistakes and weakest subjects). The three lowest-priority areas become the student\u2019s Top Priorities.</p></div></div>'+
  '<div class="grid-2"><div class="card"><h3>What this system is</h3><ul style="padding-left:1.15rem;color:var(--ink2);margin:0"><li style="margin:.4rem 0">A <b>rule-based academic analytics demonstration</b> with a manually designed weighted formula.</li><li style="margin:.4rem 0">Fully explainable — every point of every score can be traced to an input.</li><li style="margin:.4rem 0">Runs 100% in the browser with fictional demo data.</li></ul></div>'+
  '<div class="card"><h3>What it is not</h3><ul style="padding-left:1.15rem;color:var(--ink2);margin:0"><li style="margin:.4rem 0">Not a trained machine-learning model — there is no training data, no model accuracy, no SHAP values and no prediction probabilities.</li><li style="margin:.4rem 0">Scores are <b>illustrative estimates</b>, not guaranteed future GPAs or pass/fail outcomes.</li><li style="margin:.4rem 0">Risk indicators are <b>support signals</b> to start a conversation — never definitive judgments about a student. Validate against real outcomes before any real-world use.</li></ul></div></div>';
}

/* ============================================================
   EVENT DELEGATION — the ONLY click/change path in the app.
   No markup anywhere uses inline handler attributes (onclick,
   onchange, …) and nothing is published on window for handlers:
   some runtimes wrap this page's scripts in a bundle scope and/or
   block inline handlers, which silently kills every button that
   depends on global name lookup. Instead, every interactive
   element carries data-action (plus data-arg / data-arg2), and
   these two document-level listeners — registered from inside
   this same script scope, where every handler function is
   directly reachable — dispatch to the real functions. This
   works identically in the plain build, the bundled build, and
   under a CSP that forbids inline handlers.
   ============================================================ */
function actionTarget(node){
  while(node && node !== document){
    if(node.getAttribute && node.getAttribute('data-action')) return node;
    node = node.parentNode;
  }
  return null;
}
function runAction(action, el, ev){
  var arg = el.getAttribute('data-arg');
  var arg2 = el.getAttribute('data-arg2');
  switch(action){
    case 'scroll-top': ev.preventDefault(); window.scrollTo({top:0, behavior:'smooth'}); break;
    case 'login': ev.preventDefault(); showLogin(arg || undefined); break;
    case 'nav-toggle': var nl = document.getElementById('navLinks'); if(nl) nl.classList.toggle('open'); break;
    case 'theme': toggleTheme(); break;
    case 'modal-backdrop': if(ev.target === el) closeModal(); break;
    case 'close-modal': closeModal(); break;
    case 'close-go-profile': closeModal(); go('profile', arg); break;
    case 'do-login': doLogin(); break;
    case 'select-role': selectRole(arg); break;
    case 'go': ev.preventDefault(); go(arg, arg2 || undefined); break;
    case 'logout': ev.preventDefault(); logout(); break;
    case 'open-drawer': openDrawer(); break;
    case 'notif': toggleNotif(ev); break;
    case 'stu-prev': stuUI.page--; drawStudentTable(); break;
    case 'stu-next': stuUI.page++; drawStudentTable(); break;
    case 'student-new': studentForm(); break;
    case 'student-edit': studentForm(arg); break;
    case 'student-delete': deleteStudent(arg); break;
    case 'export-student-pdf': exportStudentPDF(arg); break;
    case 'export-report-student': var rs = document.getElementById('repStudent'); if(rs) exportStudentPDF(rs.value); break;
    case 'prefill-prediction': prefillPrediction(arg); break;
    case 'run-prediction': runPrediction(); break;
    case 'save-prediction': savePrediction(); break;
    case 'render-app': renderApp(); break;
    case 'risk-level': riskUI.level = arg; renderApp(); break;
    case 'risk-detail': riskDetail(arg); break;
    case 'export-class-pdf': exportClassPDF(arg); break;
    case 'export-students-csv': exportStudentsCSV(); break;
    case 'export-history-csv': exportHistoryCSV(); break;
    case 'task-toggle': toggleTask(arg); break;
    case 'task-edit': taskForm(arg); break;
    case 'task-new': taskForm(); break;
    case 'task-assign': assignTaskForm(arg); break;
    case 'open-cgpa': renderCgpaStandalone(); break;
    case 'go-landing': renderLanding(); window.scrollTo(0,0); break;
    case 'cgpa-add': cgpaAdd(); break;
    case 'cgpa-remove': cgpaRemove(arg); break;
    case 'cgpa-reset': cgpaReset(); break;
    case 'cgpa-pdf': exportCgpaPDF(); break;
    case 'task-delete': deleteTask(arg); break;
    case 'hist-delete': deleteHistory(arg); break;
    case 'save-general': saveGeneral(); break;
    case 'set-theme': setTheme(arg); break;
    case 'save-weights': saveWeights(); break;
    case 'save-thresholds': saveThresholds(); break;
    case 'export-all': exportAllData(); break;
    case 'reset-demo': resetDemo(); break;
    case 'clear-all': clearAll(); break;
  }
}
document.addEventListener('click', function(ev){
  var el = actionTarget(ev.target);
  if(el) runAction(el.getAttribute('data-action'), el, ev);
});
document.addEventListener('change', function(ev){
  var el = ev.target;
  if(!el || !el.getAttribute) return;
  var action = el.getAttribute('data-action');
  if(action === 'import-csv'){ if(el.files && el.files[0]) importStudentsCSV(el.files[0]); el.value = ''; }
  else if(action === 'hist-compare'){ toggleCompare(el.getAttribute('data-arg')); }
});

/* ============================================================
   BOOT — intentionally the last code in the file. Every renderer in every
   script block above is defined by now. The site ALWAYS opens on the
   landing homepage: any demo sign-in session saved by a previous visit
   is cleared here on load, so a fresh page load / revisit never jumps
   straight into the dashboard — the user signs in with a role from the
   homepage each visit. All other persisted data (students, tasks,
   planner, history, settings, theme, CGPA) is kept untouched.
   ============================================================ */
if(state.role || state.myStudentId){ state.role=null; state.myStudentId=null; save(); }
renderLanding();
