const fs = require('fs');
const path = require('path');
const ExcelJS = require('exceljs');
const { REPORTS_DIR, ensureReportsDir } = require('./utils');

const SUITE_FILES = [
  { key: 'Selenium', file: 'selenium-results.json', sheet: 'Selenium (400)' },
  { key: 'Appium', file: 'appium-results.json', sheet: 'Appium (400)' },
  { key: 'Load', file: 'load-results.json', sheet: 'Load (400)' },
  { key: 'Security', file: 'security-results.json', sheet: 'Security (400)' },
];

function findReportFile(filename) {
  const direct = path.join(REPORTS_DIR, filename);
  if (fs.existsSync(direct)) return direct;

  // Also check nested artifact directories (e.g., reports/selenium-report/selenium-results.json)
  if (fs.existsSync(REPORTS_DIR)) {
    for (const entry of fs.readdirSync(REPORTS_DIR, { withFileTypes: true })) {
      if (entry.isDirectory()) {
        const nested = path.join(REPORTS_DIR, entry.name, filename);
        if (fs.existsSync(nested)) return nested;
      }
    }
  }
  return null;
}

async function generateExcelReport() {
  ensureReportsDir();
  const workbook = new ExcelJS.Workbook();
  workbook.creator = 'CyberShield QA Automation';
  workbook.created = new Date();

  const summarySheet = workbook.addWorksheet('Executive Summary');
  summarySheet.columns = [
    { width: 26 },
    { width: 16 },
    { width: 16 },
    { width: 16 },
    { width: 16 },
    { width: 18 },
  ];

  // Title Row
  summarySheet.mergeCells('A1:F1');
  const titleCell = summarySheet.getCell('A1');
  titleCell.value = 'CyberShield Full Stack — Master QA Report (1,600 Test Cases)';
  titleCell.font = { size: 15, bold: true, color: { argb: 'FFFFFFFF' } };
  titleCell.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF0F172A' } };
  titleCell.alignment = { vertical: 'middle', horizontal: 'center' };
  summarySheet.getRow(1).height = 34;

  summarySheet.getCell('A2').value = 'Generated At:';
  summarySheet.getCell('B2').value = new Date().toISOString();
  summarySheet.getCell('A2').font = { bold: true };

  // Summary Table Header
  const headerRowIdx = 4;
  const headerRow = summarySheet.getRow(headerRowIdx);
  headerRow.values = ['Test Suite', 'Total Cases', 'Passed', 'Failed', 'Pass Rate (%)', 'Duration (ms)'];
  headerRow.eachCell((cell) => {
    cell.font = { bold: true, color: { argb: 'FFFFFFFF' } };
    cell.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF1E40AF' } };
    cell.alignment = { horizontal: 'center', vertical: 'middle' };
  });
  headerRow.height = 24;

  let grandTotal = 0;
  let grandPassed = 0;
  let grandFailed = 0;
  let grandDuration = 0;

  const loadedSuites = [];

  for (let i = 0; i < SUITE_FILES.length; i++) {
    const spec = SUITE_FILES[i];
    const filePath = findReportFile(spec.file);
    let data = {
      suite: spec.key,
      total: 0,
      passed: 0,
      failed: 0,
      passRate: 0,
      durationMs: 0,
      results: [],
    };
    if (filePath) {
      data = JSON.parse(fs.readFileSync(filePath, 'utf8'));
    } else {
      console.warn(`[Consolidate] Warning: ${spec.file} not found in ${REPORTS_DIR}`);
    }

    loadedSuites.push({ spec, data });
    grandTotal += data.total || 0;
    grandPassed += data.passed || 0;
    grandFailed += data.failed || 0;
    grandDuration += data.durationMs || 0;

    const row = summarySheet.getRow(headerRowIdx + 1 + i);
    row.values = [
      spec.key,
      data.total,
      data.passed,
      data.failed,
      data.passRate,
      data.durationMs,
    ];
    row.alignment = { horizontal: 'center' };
    row.getCell(1).alignment = { horizontal: 'left' };
  }

  // Grand Total Row
  const totalRow = summarySheet.getRow(headerRowIdx + 1 + SUITE_FILES.length);
  const grandRate = grandTotal > 0 ? Number(((grandPassed / grandTotal) * 100).toFixed(2)) : 0;
  totalRow.values = ['TOTAL', grandTotal, grandPassed, grandFailed, grandRate, grandDuration];
  totalRow.eachCell((cell) => {
    cell.font = { bold: true };
    cell.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FFE2E8F0' } };
    cell.alignment = { horizontal: 'center' };
  });
  totalRow.getCell(1).alignment = { horizontal: 'left' };

  // Detail Sheets (400 rows each)
  for (const { spec, data } of loadedSuites) {
    const ws = workbook.addWorksheet(spec.sheet);
    ws.views = [{ state: 'frozen', ySplit: 1 }];
    ws.autoFilter = 'A1:I1';

    ws.columns = [
      { header: 'Test ID', key: 'id', width: 12 },
      { header: 'Suite', key: 'suite', width: 12 },
      { header: 'Module', key: 'module', width: 24 },
      { header: 'Test Case Name', key: 'name', width: 48 },
      { header: 'Target / Endpoint', key: 'target', width: 38 },
      { header: 'Status', key: 'status', width: 10 },
      { header: 'Duration (ms)', key: 'durationMs', width: 14 },
      { header: 'Details', key: 'details', width: 48 },
      { header: 'Timestamp', key: 'timestamp', width: 26 },
    ];

    const hRow = ws.getRow(1);
    hRow.eachCell((cell) => {
      cell.font = { bold: true, color: { argb: 'FFFFFFFF' } };
      cell.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF0F172A' } };
      cell.alignment = { horizontal: 'center', vertical: 'middle' };
    });
    hRow.height = 22;

    for (const r of data.results || []) {
      const added = ws.addRow(r);
      const statusCell = added.getCell('status');
      statusCell.alignment = { horizontal: 'center' };
      if (r.status === 'PASS') {
        statusCell.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FFDCFCE7' } };
        statusCell.font = { bold: true, color: { argb: 'FF166534' } };
      } else {
        statusCell.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FFFEE2E2' } };
        statusCell.font = { bold: true, color: { argb: 'FF991B1B' } };
      }
    }
  }

  const outXlsx = path.join(REPORTS_DIR, 'CyberShield_Master_QA_Report.xlsx');
  await workbook.xlsx.writeFile(outXlsx);
  console.log(
    `[Consolidate] Generated ${outXlsx} | Total: ${grandTotal} | Passed: ${grandPassed} | Failed: ${grandFailed} (${grandRate}%)`
  );
}

generateExcelReport().catch((err) => {
  console.error('[Consolidate] Error generating Excel report:', err);
  process.exit(1);
});
