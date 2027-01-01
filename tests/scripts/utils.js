const fs = require('fs');
const path = require('path');

const REPORTS_DIR = path.resolve(__dirname, '..', 'reports');
const ROOT_DIR = path.resolve(__dirname, '..', '..');

function ensureReportsDir() {
  if (!fs.existsSync(REPORTS_DIR)) {
    fs.mkdirSync(REPORTS_DIR, { recursive: true });
  }
}

function createReporter(suiteName) {
  const startedAt = Date.now();
  const results = [];

  function record({ id, module, name, target, status, durationMs, details }) {
    results.push({
      id,
      suite: suiteName,
      module,
      name,
      target,
      status,
      durationMs: Math.max(1, Math.round(durationMs)),
      details: details || '',
      timestamp: new Date().toISOString(),
    });
  }

  function save(filename) {
    ensureReportsDir();
    const total = results.length;
    const passed = results.filter((r) => r.status === 'PASS').length;
    const failed = total - passed;
    const durationMs = Date.now() - startedAt;

    const payload = {
      suite: suiteName,
      total,
      passed,
      failed,
      passRate: total > 0 ? Number(((passed / total) * 100).toFixed(2)) : 0,
      durationMs,
      generatedAt: new Date().toISOString(),
      results,
    };

    const outPath = path.join(REPORTS_DIR, filename);
    fs.writeFileSync(outPath, JSON.stringify(payload, null, 2), 'utf8');
    console.log(
      `[${suiteName}] Completed ${total} cases | PASS: ${passed} | FAIL: ${failed} | ${durationMs}ms -> ${outPath}`
    );
    return payload;
  }

  return { record, save };
}

module.exports = {
  REPORTS_DIR,
  ROOT_DIR,
  ensureReportsDir,
  createReporter,
};
