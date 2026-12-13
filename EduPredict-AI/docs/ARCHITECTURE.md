# EduPredict AI — Architecture & Developer Guide

This folder contains the complete source of the EduPredict AI website.
Open the `EduPredict-AI` folder in VS Code and run it with Live Server, or:

```bash
python -m http.server 8000
# then open http://localhost:8000
```

## How the app is put together

`index.html` is only the shell: it loads Google Fonts, the jsPDF CDN script,
three CSS files, and eight JavaScript files **in numbered order**. The scripts
are classic browser scripts (not modules), so load order matters — later files
use functions and state defined by earlier files. Keep the numbering.

| File | Responsibility |
|---|---|
| `css/01-base.css` | Minimum touch-target heights and safe-area padding. |
| `css/02-main.css` | Design tokens (colours, radius, shadows), layout, sidebar, cards, tables, forms, responsive breakpoints, dark theme. |
| `css/03-animation-glass.css` | Glassmorphism surfaces, ambient light, reveal/hover/card animations, reduced-motion rules. |
| `js/01-icons.js` | Inline SVG icon dictionary used across the UI. |
| `js/02-animation-engine.js` | Scroll reveal, number count-up, chart sweeps, card spotlight/ambient animation. Progressive enhancement only — content stays visible if it fails. |
| `js/03-scoring-engine.js` | The heart of the app: factor definitions and default weights, normalization, score/category/risk calculation, warnings, recommendation rules, chart helpers, and the 20-student demo dataset. |
| `js/04-app-shell.js` | App state + LocalStorage persistence, landing page, demo role login, sidebar/topbar shell, notifications. |
| `js/05-overview.js` | Dashboard overview KPIs/charts and analytics/report views. |
| `js/06-prediction.js` | Performance prediction page, factor explainability, risk analysis, What-If simulator. |
| `js/07-cgpa-calculator.js` | CGPA calculator, FCUB grading scale, CGPA PDF report. |
| `js/08-reports-actions-boot.js` | Visual PDF reports (jsPDF), CSV export/import, the global delegated click/change action handler, and the final boot code. |

All clicks use `data-action` attributes with one delegated listener in
`js/08-reports-actions-boot.js`. There are no inline `onclick` handlers — keep
it that way, so controls keep working however the files are served or bundled.

## Where to edit common things

- **Scoring weights / factors:** `FACTORS` at the top of `js/03-scoring-engine.js`
  (defaults: GPA 30, Attendance 20, Study 15, Assignment 15, Exam 20). Users can
  also adjust weights in the app Settings; they must total 100%.
- **Category / risk thresholds and warnings:** scoring and risk functions in
  `js/03-scoring-engine.js`.
- **Demo students:** the seed dataset in `js/03-scoring-engine.js`. Resetting demo
  data in Settings restores these 20 students.
- **Colours / theme:** CSS variables under `:root` and `[data-theme="dark"]` in
  `css/02-main.css`; glass/ambient values in `css/03-animation-glass.css`.
- **Landing text / page copy:** render functions in `js/04-app-shell.js` (landing,
  login, shell) and the page files `js/05`–`js/07`.
- **Photos used by the site:** `assets/team/member-1.jpg` … `member-3.jpg`.
- **CGPA grading scale:** `GRADES` at the top of `js/07-cgpa-calculator.js`.

## Data & dependencies

- No backend, no database, no build step, no `npm install`.
- App data (students, tasks, history, settings) persists in browser
  **LocalStorage** on the visitor's device.
- Only external CDN dependencies: **jsPDF 2.5.1** (cdnjs, with unpkg fallback
  in code) for PDF report generation, and **Google Fonts** (Inter + Sora).
  Without internet the app still runs; PDF export shows a toast and fonts fall
  back to system fonts.

## Deploy again

The folder is a plain static site. Upload the whole `EduPredict-AI` folder to
any static host (Hugging Face Static Space, GitHub Pages, Netlify, …) keeping
the folder structure intact, with `index.html` at the root of the deployed site.
