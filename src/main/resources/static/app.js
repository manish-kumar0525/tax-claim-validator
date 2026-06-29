/* ─── Tax & Claim Validator — Frontend ───────────────────────────── */

const API_BASE = '/api';

let currentReport = null;

// ─── DOM refs ──────────────────────────────────────────────────────
const $ = id => document.getElementById(id);
const uploadPanel   = $('uploadPanel');
const progressPanel = $('progressPanel');
const resultsPanel  = $('resultsPanel');
const validateBtn   = $('validateBtn');
const excelFile     = $('excelFile');
const xmlFile       = $('xmlFile');
const excelFileName = $('excelFileName');
const xmlFileName   = $('xmlFileName');

// ─── File selection ────────────────────────────────────────────────
excelFile.addEventListener('change', () => {
  excelFileName.textContent = excelFile.files[0]?.name || '';
  updateValidateBtn();
});
xmlFile.addEventListener('change', () => {
  xmlFileName.textContent = xmlFile.files[0]?.name || '';
  updateValidateBtn();
});

function updateValidateBtn() {
  validateBtn.disabled = !(excelFile.files[0] && xmlFile.files[0]);
}

// ─── Validate ──────────────────────────────────────────────────────
validateBtn.addEventListener('click', async () => {
  uploadPanel.classList.add('hidden');
  showProgress();

  const formData = new FormData();
  formData.append('excel', excelFile.files[0]);
  formData.append('xml',   xmlFile.files[0]);

  try {
    const res = await fetch(`${API_BASE}/validate`, { method: 'POST', body: formData });
    if (!res.ok) throw new Error(`Server error: ${res.status}`);
    currentReport = await res.json();
    showResults(currentReport);
  } catch (err) {
    progressPanel.classList.add('hidden');
    uploadPanel.classList.remove('hidden');
    alert('Validation failed: ' + err.message);
  }
});

// ─── Progress ──────────────────────────────────────────────────────
const STEPS = [
  'Parsing Excel file…',
  'Parsing XML file…',
  'Mapping fields with AI…',
  'Comparing field values…',
  'Generating explanations…',
  'Building summary…',
];

function showProgress() {
  progressPanel.classList.remove('hidden');
  const container = $('progressSteps');
  container.innerHTML = '';

  STEPS.forEach((label, i) => {
    const div = document.createElement('div');
    div.className = 'progress-step';
    div.id = `step-${i}`;
    div.innerHTML = `
      <span class="step-icon"><i class="ti ti-clock"></i></span>
      <span class="step-label">${label}</span>`;
    container.appendChild(div);
  });

  // Animate steps sequentially
  animateSteps(0);
}

function animateSteps(index) {
  if (index >= STEPS.length) return;
  const step = $(`step-${index}`);
  step.querySelector('.step-icon').innerHTML = '<i class="ti ti-loader spin"></i>';
  step.className = 'progress-step step-active';

  setTimeout(() => {
    step.querySelector('.step-icon').innerHTML = '<i class="ti ti-check"></i>';
    step.className = 'progress-step step-done';
    animateSteps(index + 1);
  }, 600 + Math.random() * 400);
}

// ─── Results ───────────────────────────────────────────────────────
function showResults(report) {
  setTimeout(() => {
    progressPanel.classList.add('hidden');
    resultsPanel.classList.remove('hidden');
    renderSummaryTiles(report.summary);
    renderExecutiveSummary(report.executiveSummary);
    renderSimpleView(report.results);
    renderDetailTable(report.results);
  }, 500);
}

function renderSummaryTiles(s) {
  $('summaryTiles').innerHTML = `
    <div class="tile tile-pass">
      <div class="tile-value">${s.passRate}%</div>
      <div class="tile-label">Pass Rate</div>
    </div>
    <div class="tile tile-ok">
      <div class="tile-value">${s.passed}</div>
      <div class="tile-label">Passed</div>
    </div>
    <div class="tile tile-mismatch">
      <div class="tile-value">${s.mismatches}</div>
      <div class="tile-label">Mismatches</div>
    </div>
    <div class="tile tile-missing">
      <div class="tile-value">${s.missing}</div>
      <div class="tile-label">Missing</div>
    </div>
    <div class="tile tile-format">
      <div class="tile-value">${s.formatIssues}</div>
      <div class="tile-label">Format Issues</div>
    </div>`;
}

function renderExecutiveSummary(text) {
  $('executiveSummary').textContent = text || '';
}

function statusClass(status) {
  return { OK: 'ok', MISMATCH: 'mismatch', MISSING_XML: 'missing', MISSING_EXCEL: 'missing', FORMAT: 'format' }[status] || 'ok';
}

function statusPill(status) {
  const cls = statusClass(status);
  const label = { OK: 'OK', MISMATCH: 'Mismatch', MISSING_XML: 'Missing in XML', MISSING_EXCEL: 'Missing in Excel', FORMAT: 'Format' }[status] || status;
  return `<span class="status-pill pill-${cls}">${label}</span>`;
}

function renderSimpleView(results) {
  const container = $('simpleCards');
  const nonOk = results.filter(r => r.status !== 'OK');
  const ok    = results.filter(r => r.status === 'OK');

  container.innerHTML = '';

  if (nonOk.length === 0) {
    container.innerHTML = '<p style="color:var(--color-ok);font-weight:600;padding:12px 0">All fields validated successfully.</p>';
  }

  nonOk.forEach(r => {
    const cls = statusClass(r.status);
    const div = document.createElement('div');
    div.className = `issue-card ${cls}`;
    div.innerHTML = `
      <div class="issue-card-title">${r.excelColumn} ${statusPill(r.status)}</div>
      <div class="issue-card-meta">
        Excel: <strong>${r.excelValue ?? '–'}</strong> &nbsp;|&nbsp;
        XML: <strong>${r.xmlValue ?? '–'}</strong> &nbsp;|&nbsp;
        Category: ${r.category}
      </div>
      ${r.explanation ? `<div class="issue-card-explanation">${r.explanation}</div>` : ''}`;
    container.appendChild(div);
  });

  if (ok.length > 0) {
    const summary = document.createElement('p');
    summary.style.cssText = 'margin-top:16px;color:var(--color-muted);font-size:13px';
    summary.textContent = `${ok.length} field(s) passed without issues.`;
    container.appendChild(summary);
  }
}

function renderDetailTable(results) {
  const tbody = $('detailTableBody');
  tbody.innerHTML = '';
  results.forEach(r => {
    const cls = statusClass(r.status);
    const tr = document.createElement('tr');
    tr.innerHTML = `
      <td>${statusPill(r.status)}</td>
      <td>${r.excelColumn}</td>
      <td><code>${r.xmlTag}</code></td>
      <td>${r.category}</td>
      <td>${r.excelValue ?? '–'}</td>
      <td>${r.xmlValue ?? '–'}</td>
      <td>${r.explanation ?? ''}</td>`;
    tbody.appendChild(tr);
  });
}

// ─── View toggle ───────────────────────────────────────────────────
$('simpleViewBtn').addEventListener('click', () => {
  $('simpleView').classList.remove('hidden');
  $('detailView').classList.add('hidden');
  $('simpleViewBtn').classList.add('active');
  $('detailViewBtn').classList.remove('active');
});
$('detailViewBtn').addEventListener('click', () => {
  $('detailView').classList.remove('hidden');
  $('simpleView').classList.add('hidden');
  $('detailViewBtn').classList.add('active');
  $('simpleViewBtn').classList.remove('active');
});

// ─── Download CSV ──────────────────────────────────────────────────
$('downloadBtn').addEventListener('click', async () => {
  if (!currentReport) return;
  const res = await fetch(`${API_BASE}/validate/${currentReport.jobId}/report`);
  const blob = await res.blob();
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = `validation-${currentReport.jobId}.csv`;
  a.click();
  URL.revokeObjectURL(url);
});

// ─── Reset ─────────────────────────────────────────────────────────
$('resetBtn').addEventListener('click', () => {
  currentReport = null;
  excelFile.value = '';
  xmlFile.value = '';
  excelFileName.textContent = '';
  xmlFileName.textContent = '';
  validateBtn.disabled = true;
  resultsPanel.classList.add('hidden');
  uploadPanel.classList.remove('hidden');
});

// ─── Load active provider ──────────────────────────────────────────
(async () => {
  try {
    const res = await fetch(`${API_BASE}/config/provider`);
    const data = await res.json();
    $('providerBadge').textContent = data.provider;
  } catch (_) { /* ignore */ }
})();
