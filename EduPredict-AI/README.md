<div align="center">

<img src="assets/banner.svg" alt="EduPredict AI — Logic-Driven Student Performance Prediction and Academic Risk Analysis" width="100%"/>

<br/>

[![Live Demo](https://img.shields.io/badge/%F0%9F%9A%80_Live_Demo-Try_EduPredict_AI-6d28d9?style=for-the-badge)](https://fcub-cse-edupredict-ai.static.hf.space/)
[![Static Web App](https://img.shields.io/badge/Static_Web_App-No_Backend-4f46e5?style=for-the-badge)](#-run-it-locally-in-vs-code)
[![Rule-Based](https://img.shields.io/badge/Engine-Rule--Based_%26_Explainable-0ea5e9?style=for-the-badge)](#-how-the-scoring-engine-works)
[![LocalStorage](https://img.shields.io/badge/Data-Browser_LocalStorage-059669?style=for-the-badge)](#-tech-stack)

<br/>

[![HTML5](https://img.shields.io/badge/HTML5-E34F26?style=flat-square&logo=html5&logoColor=white)](#-tech-stack)
[![CSS3](https://img.shields.io/badge/CSS3-1572B6?style=flat-square&logo=css3&logoColor=white)](#-tech-stack)
[![JavaScript](https://img.shields.io/badge/JavaScript-F7DF1E?style=flat-square&logo=javascript&logoColor=black)](#-tech-stack)
[![jsPDF](https://img.shields.io/badge/jsPDF-Visual_PDF_Reports-e11d48?style=flat-square)](#-tech-stack)
[![Responsive](https://img.shields.io/badge/Responsive-Mobile_%C2%B7_Tablet_%C2%B7_Desktop-7c3aed?style=flat-square)](#-features)

### 🎓 Predict earlier. Explain clearly. Support sooner.

**EduPredict AI** turns five everyday academic signals — GPA, attendance, study hours,
assignment completion and previous exam score — into an estimated performance score,
a performance category, an academic risk indicator and a factor-by-factor explanation
that anyone can read, check and act on.

<br/>

<a href="https://fcub-cse-edupredict-ai.static.hf.space/">
  <img src="https://img.shields.io/badge/%E2%96%B6%EF%B8%8F%20%20OPEN%20THE%20LIVE%20WEBSITE-6d28d9?style=for-the-badge&labelColor=1e1b6e" alt="Open the live EduPredict AI website" height="42"/>
</a>

**Live website:** [https://fcub-cse-edupredict-ai.static.hf.space/](https://fcub-cse-edupredict-ai.static.hf.space/)

</div>

---

## 📑 Contents

- [Overview](#-overview)
- [Screenshots](#-screenshots)
- [Features](#-features)
- [How the Scoring Engine Works](#-how-the-scoring-engine-works)
- [Verified Demo Numbers](#-verified-demo-numbers)
- [Tech Stack](#-tech-stack)
- [Run It Locally in VS Code](#-run-it-locally-in-vs-code)
- [Project Structure](#-project-structure)
- [Honest Scope: Rule-Based, Not Trained ML](#-honest-scope-rule-based-not-trained-ml)
- [Limitations & Future Work](#-limitations--future-work)

---

## 🌐 Overview

Academic risk is usually noticed too late — after a failed exam, when recovery is hardest.
EduPredict AI is a **complete, browser-only web application** built to notice it earlier.

Enter a student's academic data once, and the app immediately estimates:

| Output | What it tells you |
|---|---|
| 🎯 **Estimated performance score** | A single 0–100 score combining all five factors |
| 🏅 **Performance category** | Excellent · Good · Average · Poor |
| ⚠️ **Academic risk indicator** | Low · Medium · High |
| 🔍 **Factor-by-factor explanation** | Exactly how many points each factor contributed, and why |
| 🧭 **Recommendations** | Prioritised, practical next steps for improvement |
| 🔔 **Support warnings** | Independent alerts when attendance, exam, assignments or study time fall below safe thresholds |

Everything runs **entirely in the browser** — no backend server, no database, no account
required to explore. Records, settings, tasks and prediction history are saved in the
browser's **LocalStorage**, so the app works as a self-contained static website that can
be opened from VS Code, hosted on any static host, or shared as a folder.

> **How it flows:** &nbsp; ① Enter student information &nbsp;→&nbsp; ② Analyze academic data
> &nbsp;→&nbsp; ③ Generate performance insights &nbsp;→&nbsp; ④ Improve with recommendations,
> What-If simulation and a study plan.

---

## 📸 Screenshots

| Landing Page | Dashboard |
|:---:|:---:|
| <img src="assets/screenshots/landing.jpg" alt="EduPredict AI landing page" width="100%"/> | <img src="assets/screenshots/dashboard.jpg" alt="EduPredict AI dashboard with KPIs and charts" width="100%"/> |
| **Explainable Prediction** | **Student Management** |
| <img src="assets/screenshots/prediction.jpg" alt="EduPredict AI explainable prediction result" width="100%"/> | <img src="assets/screenshots/students.jpg" alt="EduPredict AI student management page" width="100%"/> |

---

## ✨ Features

### 📊 Dashboard — KPIs & Charts
- At-a-glance KPI cards: total students, average estimated score, high-risk count and excellent performers, with animated count-up numbers.
- Performance-distribution and risk-distribution charts drawn as lightweight inline SVG.
- A "students who need attention" list (medium/high risk or active warnings, lowest scores first) so support starts where it matters most.
- Recent activity feed for predictions, risk changes and record updates.

### 👥 Student Management
- Full create / read / update / delete for student records.
- Live search, plus filtering by category, risk level, department and semester.
- Sorting and pagination for larger cohorts.
- Individual student profiles with score ring, factor breakdown, warnings, recommendations and prediction history.

### 🎯 Explainable Prediction
- Run an analysis for an existing student or with manually entered values.
- Animated score ring with category and risk badges.
- Every factor shows its raw value, normalized 0–100 value, weight and exact point contribution — nothing is a black box.
- A plain-language summary names the strongest contributor and the area with the most room to grow.
- Saved prediction history, so progress can be compared over time.

### ⚠️ Risk Analysis
- Low / Medium / High risk bands derived directly from the estimated score.
- A dedicated risk page grouping students by level, with the active support warnings and a suggested action for each student.
- Independent warning thresholds for attendance, exam score, assignment completion and study hours — adjustable in Settings.

### 🔮 What-If Simulator
- Move sliders for GPA, attendance, study hours, assignments and exam score and watch the simulated score, category and risk update side-by-side against the current assessment.
- Shows the exact point difference, making "what should I improve first?" a measurable question.

### 🧭 Recommendations
- Prioritised improvement actions generated from the weakest factors (attendance, study routine, assignments, exam preparation, foundations).
- Positive reinforcement for existing strengths, plus a weekly study routine suggestion.

### 🗓️ Study Planner & Task Assignment
- A personal study planner for organising study tasks.
- Admin/Teacher roles can assign tasks to individual students; only that student sees and completes their own tasks.
- Staff views track pending, overdue and completed tasks.

### 📈 Analytics & Reports (PDF / CSV)
- Cohort analytics: averages, category and risk distributions, department/semester breakdowns and ranked lists.
- **Visual PDF reports** — branded header, KPI cards, score ring, factor bars, zebra tables and page footers — for individual students, analytics summaries and CGPA results.
- **CSV export and import** for moving student data in and out of the app.

### 🧮 CGPA Calculator
- Opens directly from the landing page, no sign-in needed.
- Unlimited subject rows with credit hours and marks/grades, calculated in real time.
- Grading scale from **A+ (4.00, 80–100)** down to **F (0.00, 0–39)**; CGPA = Σ(credit × grade point) ÷ total credits.
- One-click visualized PDF of the result.

### 🎨 Animated Glass UI & Dark Mode
- Glassmorphism cards with ambient light, blur-reveal entrances and staggered one-by-one card animation.
- Animated numbers, charts and score rings; CPU-light animation that only runs on visible cards and pauses when the tab is hidden.
- Full **dark mode** alongside the light theme.
- Fully responsive layout for desktop, tablet and mobile with no horizontal overflow.

### 🔐 Demo Roles & Settings
- Demo sign-in for **Admin**, **Teacher** and **Student** roles, each with its own view of the same data.
- Adjustable scoring weights (must total 100%), GPA scale and warning thresholds.
- Settings for theme, data export/import, reset to demo data, and clearing saved data.

---

## 🧮 How the Scoring Engine Works

The engine is a **transparent weighted model**. Five factors are normalized to a common
0–100 scale, multiplied by fixed, visible weights, and summed into one estimated score.

### 1️⃣ Factors & default weights

| Factor | Input | Default weight |
|---|---|---:|
| 🎓 Previous GPA | GPA on a 4.00 scale (scale adjustable in Settings) | **30%** |
| 🏫 Attendance | Percentage of classes attended | **20%** |
| 📚 Study Hours | Average study hours per day | **15%** |
| 📝 Assignment Completion | Percentage of assignments completed | **15%** |
| 🧪 Previous Exam Score | Score out of 100 | **20%** |
| | **Total** | **100%** |

Weights can be adjusted in Settings; the app requires them to total 100% and
proportionally applies whatever valid set is saved.

### 2️⃣ Normalization (every factor → 0–100)

| Factor | Normalization rule |
|---|---|
| Previous GPA | `(GPA ÷ GPA scale) × 100`, capped at 100 — e.g. 3.50 ÷ 4.00 → 87.50 |
| Attendance | Used directly as a percentage (0–100) |
| Study Hours | `(min(hours, 8) ÷ 8) × 100` — 8 hrs/day is the full-marks reference, e.g. 4 hrs → 50 |
| Assignment Completion | Used directly as a percentage (0–100) |
| Previous Exam Score | Used directly (0–100) |

### 3️⃣ Score formula

```text
contribution(factor)  =  normalized value × weight ÷ total weight
estimated score       =  Σ contribution of all five factors        (0–100)
```

Each factor is also labelled a **strength** (normalized ≥ 75), **steady** (50–74) or
**weakness** (< 50), which drives the explanation and recommendations.

### 4️⃣ Performance categories

| Estimated score | Category |
|---:|---|
| 85 – 100 | 🟢 **Excellent** |
| 70 – <85 | 🔵 **Good** |
| 50 – <70 | 🟠 **Average** |
| < 50 | 🔴 **Poor** |

### 5️⃣ Academic risk bands

| Estimated score | Risk indicator | Meaning |
|---:|---|---|
| 80 – 100 | 🟢 **Low** | On track |
| 60 – <80 | 🟠 **Medium** | Monitor and support |
| < 60 | 🔴 **High** | Needs support soonest |

### 6️⃣ Independent support warnings

Warnings trigger **separately from the score**, so a single critical weakness is never
hidden by a good average. Defaults (all adjustable in Settings):

| Warning | Default trigger |
|---|---|
| 🏫 Attendance Warning | Attendance below **60%** |
| 🧪 Exam Warning | Previous exam score below **40** |
| 📝 Assignment Warning | Assignment completion below **50%** |
| 📚 Study Habit Warning | Study time below **2 hrs/day** |

---

## ✅ Verified Demo Numbers

The app ships with **20 built-in demo students** so every page works immediately.
Running the scoring engine over that exact demo cohort gives:

| Metric | Verified value |
|---|---:|
| Demo students | **20** |
| Average estimated score | **69.20** |
| 🟢 Low risk | **7** students |
| 🟠 Medium risk | **7** students |
| 🔴 High risk | **6** students |
| Highest demo score | **94.59** (Excellent · Low risk) |
| Lowest demo score | **38.18** (Poor · High risk) |

These numbers are reproduced by the engine itself from the demo data — open the live
site, sign in with a demo role, and the dashboard shows the same average and risk split.

---

## 🛠️ Tech Stack

| Layer | Technology | Notes |
|---|---|---|
| Structure | **HTML5** | Semantic, single-page application shell |
| Styling | **CSS3** | Custom properties, glassmorphism, ambient light, keyframe animation, dark mode, responsive breakpoints |
| Logic | **Vanilla JavaScript** | Scoring engine, routing, charts (inline SVG), state management — no framework, no build step |
| Persistence | **Browser LocalStorage** | Students, settings, tasks, history and theme survive reloads on the same browser |
| PDF reports | **jsPDF 2.5.1** (CDN) | Loaded from cdnjs with an unpkg fallback; a toast explains if the CDN is unreachable |
| Fonts | **Google Fonts** (CDN) | Inter for UI text, Sora for headings |
| Hosting | **Static hosting** | Any static host works; the live site runs as a static page |

> **CDN honesty note:** the only external dependencies are **jsPDF** (for PDF export,
> cdnjs primary + unpkg fallback) and **Google Fonts** (Inter + Sora). Everything else —
> engine, charts, UI, data — is self-contained in the project files. Without internet,
> the app still runs; fonts fall back to system fonts and PDF export asks you to reconnect.

---

## 💻 Run It Locally in VS Code

The complete source in this folder recreates the full website — **A to Z, nothing else
to install**. No Node.js, no build step, no backend.

### Step 1 — Get the code

**Option A: Clone with Git**

```bash
git clone https://github.com/Sadhin404/Projects.git
cd Projects/EduPredict-AI
```

**Option B: Download ZIP**

1. Open the repository on GitHub and click **Code → Download ZIP**.
2. Extract the ZIP.
3. Open the extracted **`EduPredict-AI`** folder — that folder is the complete website.

### Step 2 — Open the folder in VS Code

1. Launch **Visual Studio Code**.
2. **File → Open Folder…** and select the **`EduPredict-AI`** folder.
3. You should see `index.html` (the app entry point), `README.md` and the `assets/` folder in the Explorer.

### Step 3 — Start a local server

**Option A: Live Server extension (recommended)**

1. Install the **Live Server** extension from the VS Code Extensions panel (one-time).
2. Right-click **`index.html`** → **Open with Live Server**.
3. The site opens at `http://127.0.0.1:5500/index.html` and auto-reloads when you edit files.

**Option B: Python (no extension needed)**

```bash
# from inside the EduPredict-AI folder
python -m http.server 8000
```

Then open **http://localhost:8000** in your browser. Stop the server with `Ctrl + C`.

> 💡 **Why a local server instead of double-clicking the file?** Serving over
> `http://localhost` matches how the live site behaves — LocalStorage, relative asset
> paths and CDN loading all work exactly as they do online.

### Step 4 — Explore

1. Browse the landing page, or open the **CGPA Calculator** straight from the navbar.
2. Sign in with a demo **Admin / Teacher / Student** role shown on the sign-in screen.
3. Try the dashboard, run a prediction, move the What-If sliders, assign a task,
   and export a PDF or CSV report.
4. Your changes persist in that browser's LocalStorage; use **Settings** to reset
   back to the original 20 demo students at any time.

---

## 🗂️ Project Structure

The complete website source is organised A to Z so it can be opened in VS Code and run again exactly as the live site:

```text
EduPredict-AI/
├── index.html                         # Entry point — page shell, loads CSS + JS in order
├── README.md                          # This documentation
├── .vscode/
│   └── settings.json                  # Live Server port/root settings for VS Code
├── css/
│   ├── 01-base.css                    # Touch-target + safe-area base rules
│   ├── 02-main.css                    # Main design system, layout, components, responsive rules
│   └── 03-animation-glass.css         # Glassmorphism, ambient light, reveal/card animations
├── js/
│   ├── 01-icons.js                    # Inline SVG icon set
│   ├── 02-animation-engine.js         # Reveal, count-up, chart/card animation engine
│   ├── 03-scoring-engine.js           # Factors, weights, scoring/risk/recommendation engine, demo data
│   ├── 04-app-shell.js                # State, landing page, demo login, sidebar/app shell
│   ├── 05-overview.js                 # Dashboard overview, charts, analytics views
│   ├── 06-prediction.js               # Prediction, explainability, risk and What-If pages
│   ├── 07-cgpa-calculator.js          # CGPA calculator + grading scale
│   └── 08-reports-actions-boot.js     # PDF/CSV reports, global actions, app boot
├── assets/
│   ├── banner.svg                     # Animated banner at the top of this README
│   ├── team/
│   │   ├── member-1.jpg               # Photo asset used by the website
│   │   ├── member-2.jpg               # Photo asset used by the website
│   │   └── member-3.jpg               # Photo asset used by the website
│   └── screenshots/
│       ├── landing.jpg                # Landing page screenshot
│       ├── dashboard.jpg              # Dashboard screenshot
│       ├── prediction.jpg             # Explainable prediction screenshot
│       └── students.jpg               # Student management screenshot
└── docs/
    └── ARCHITECTURE.md                # Module map + where to edit weights, data, colours and text
```

| Path | What it is |
|---|---|
| `index.html` | Entry point. It contains the page shell and loads the three CSS files and eight JavaScript files **in numbered order** — keep that order. |
| `css/` | All styling, split into base rules, the main design system, and the animation/glass layer. |
| `js/` | All application logic, split by responsibility and numbered in load order. Start with `docs/ARCHITECTURE.md` to find where a feature lives. |
| `assets/team/` | Photo assets referenced by the website itself. |
| `assets/screenshots/` | Screenshots of the live website used in the gallery above. |
| `assets/banner.svg` | Self-contained animated SVG banner referenced at the top of this README. |
| `docs/ARCHITECTURE.md` | Developer guide: module map, data flow, common edits, deployment notes. |
| `.vscode/settings.json` | Ready-made Live Server settings so **Go Live** in VS Code serves this folder on port 5500. |

> Apart from the two CDN dependencies named in [Tech Stack](#-tech-stack)
> (jsPDF for PDF reports and Google Fonts), everything needed to run the
> complete website lives in this folder. No build step, no package install.

---

## 🔎 Honest Scope: Rule-Based, Not Trained ML

EduPredict AI is **logic-driven by design**:

- ✅ The score comes from **visible rules and fixed weights** that anyone can inspect,
  reproduce by hand, and adjust in Settings.
- ✅ Every result is **explainable**: each factor's normalized value, weight and point
  contribution are shown on screen and in PDF reports.
- ❌ It is **not a trained machine-learning model**. There is no training dataset, no
  learned parameters, and therefore **no accuracy, precision, recall or probability
  claims** anywhere in the app or this README.
- ❌ The "risk indicator" is a rule-based early-warning signal for support and
  monitoring — not a statistical probability of failure, and not a substitute for
  teacher judgement.

This transparency is the point: a teacher or student can always answer
*"why did it give this score?"* — factor by factor, point by point.

---

## 🚧 Limitations & Future Work

**Current limitations**

- Data lives in one browser's LocalStorage — there is no shared database, real
  authentication, or multi-device sync; demo roles are for demonstration of the workflow.
- The five factors and default weights are sensible academic heuristics, not values
  fitted to outcome data from a real institution.
- PDF export needs internet access for the jsPDF CDN (with an unpkg fallback);
  everything else works offline after first load.

**Future directions**

- A real backend with authenticated accounts and institution-wide data.
- Validating and tuning the weights against real (anonymised, consented) outcome data,
  with honestly reported evaluation before any predictive claim is made.
- Semester-over-semester trend tracking per student and early-warning digests for advisors.
- Additional factors such as subject-level performance patterns and engagement signals.

---

<div align="center">

### 🎓 EduPredict AI

*Predict earlier. Explain clearly. Support sooner.*

<a href="https://fcub-cse-edupredict-ai.static.hf.space/">
  <img src="https://img.shields.io/badge/%F0%9F%9A%80%20%20TRY%20THE%20LIVE%20DEMO-6d28d9?style=for-the-badge&labelColor=1e1b6e" alt="Try the live EduPredict AI demo" height="38"/>
</a>

<br/><br/>

<sub>Static web application · Rule-based &amp; explainable · Runs entirely in your browser</sub>

</div>
