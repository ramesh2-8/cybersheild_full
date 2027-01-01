const { createReporter } = require('./utils');

const API_URL = (process.env.API_URL || 'http://127.0.0.1:8000').replace(/\/$/, '');
const WEB_URL = (process.env.WEB_URL || 'http://127.0.0.1:4173').replace(/\/$/, '');

const TARGETS = [
  { module: 'Auth API', method: 'POST', url: `${API_URL}/login.php`, body: { email: 'load@test.local', password: 'Password123!' } },
  { module: 'Auth API', method: 'POST', url: `${API_URL}/signup.php`, body: { full_name: 'Load User', email: 'load@test.local', password: 'Password123!' } },
  { module: 'Auth API', method: 'POST', url: `${API_URL}/forgot_password.php`, body: { email: 'load@test.local' } },
  { module: 'Dashboard API', method: 'POST', url: `${API_URL}/dashboard.php`, body: { user_id: 1 } },
  { module: 'Cases API', method: 'POST', url: `${API_URL}/get_cases.php`, body: { user_id: 1, status: 'all', search: '' } },
  { module: 'Cases API', method: 'POST', url: `${API_URL}/create_case.php`, body: { user_id: 1, title: 'Load Test Case' } },
  { module: 'Cases API', method: 'POST', url: `${API_URL}/get_case.php`, body: { case_id: 1, user_id: 1 } },
  { module: 'Cases API', method: 'POST', url: `${API_URL}/update_case_status.php`, body: { case_id: 1, status: 'open', user_id: 1 } },
  { module: 'Evidence API', method: 'POST', url: `${API_URL}/get_evidence.php`, body: { case_id: 1, search: '' } },
  { module: 'Awareness API', method: 'GET', url: `${API_URL}/get_awareness.php` },
  { module: 'Alerts API', method: 'GET', url: `${API_URL}/get_live_alerts.php` },
  { module: 'Notes API', method: 'GET', url: `${API_URL}/get_notes.php?user_id=1` },
  { module: 'Tasks API', method: 'GET', url: `${API_URL}/get_tasks.php?user_id=1` },
  { module: 'Reports API', method: 'POST', url: `${API_URL}/generate_report.php`, body: { user_id: 1 } },
  { module: 'Profile API', method: 'POST', url: `${API_URL}/get_profile.php`, body: { user_id: 1 } },
  { module: 'Forensics API', method: 'POST', url: `${API_URL}/get_forensics.php`, body: { user_id: 1 } },
  { module: 'Web SPA', method: 'GET', url: `${WEB_URL}/` },
  { module: 'Web SPA', method: 'GET', url: `${WEB_URL}/login` },
  { module: 'Web SPA', method: 'GET', url: `${WEB_URL}/signup` },
  { module: 'Web SPA', method: 'GET', url: `${WEB_URL}/dashboard` },
];

async function hitTarget(target) {
  const t0 = Date.now();
  try {
    const opts = {
      method: target.method,
      headers: target.body ? { 'Content-Type': 'application/json' } : {},
      body: target.body ? JSON.stringify(target.body) : undefined,
      signal: AbortSignal.timeout(5000),
    };
    const res = await fetch(target.url, opts);
    await res.text();
    const durationMs = Date.now() - t0;
    const ok = res.status < 500 && durationMs < 4000;
    return {
      status: ok ? 'PASS' : 'FAIL',
      durationMs,
      details: `HTTP ${res.status} in ${durationMs}ms`,
    };
  } catch (err) {
    return {
      status: 'FAIL',
      durationMs: Date.now() - t0,
      details: `Request error: ${err.message}`,
    };
  }
}

async function runLoadSuite() {
  const reporter = createReporter('Load');
  let idx = 1;

  // 20 concurrent rounds x 20 targets = 400 load test cases
  for (let round = 1; round <= 20; round++) {
    const batch = await Promise.all(TARGETS.map((t) => hitTarget(t)));
    for (let i = 0; i < TARGETS.length; i++) {
      const target = TARGETS[i];
      const res = batch[i];
      reporter.record({
        id: `LOAD-${String(idx++).padStart(3, '0')}`,
        module: target.module,
        name: `Burst Round ${round}: ${target.method} ${target.url.replace(API_URL, '/api').replace(WEB_URL, '')}`,
        target: target.url,
        status: res.status,
        durationMs: res.durationMs,
        details: res.details,
      });
    }
  }

  const summary = reporter.save('load-results.json');
  if (summary.failed > 0) {
    process.exitCode = 1;
  }
}

runLoadSuite().catch((err) => {
  console.error('[Load] Fatal error:', err);
  process.exit(1);
});
