# CyberShield E2E, Load & Security QA Suite (1,600 Test Cases)

Automated Node.js QA suite covering the full CyberShield stack:
- **Selenium (`400` cases)**: Headless Chrome E2E tests for `web/` (React + Vite)
- **Appium (`400` cases)**: Android `UiAutomator2` E2E tests for `frontend/` (`com.example.cybershieldapp`)
- **Load (`400` cases)**: Concurrent burst & latency tests against `backend/` (PHP) & `web/`
- **Security (`400` cases)**: Dynamic SQLi/XSS probes + static security audit across PHP, React, and Android
- **Excel Master Report**: Consolidated multi-sheet `.xlsx` workbook (`reports/CyberShield_Master_QA_Report.xlsx`)

## Run Locally

```bash
cd tests
npm install
npm run test:all
```

Or run individual suites:
```bash
npm run test:selenium
npm run test:appium
npm run test:load
npm run test:security
npm run report:excel
```

## GitHub Actions (Virtual CI)

Workflow: `.github/workflows/full-regression-tests.yml`
- Runs `selenium`, `appium` (Android Emulator API 33 + Appium), `security`, and `load` in parallel.
- Runs `consolidate` to generate and upload `CyberShield-Master-QA-Excel-Report` as a downloadable artifact.
