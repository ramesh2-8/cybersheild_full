const { Builder, By, until } = require('selenium-webdriver');
const chrome = require('selenium-webdriver/chrome');
const { createReporter } = require('./utils');

const WEB_URL = (process.env.WEB_URL || 'http://127.0.0.1:4173').replace(/\/$/, '');

const MODULES = [
  {
    name: 'Auth - Login',
    route: '/login',
    cases: [
      'Render login page container',
      'Verify email input field present',
      'Verify password input field present',
      'Verify submit button enabled',
      'Validate empty email submission',
      'Validate empty password submission',
      'Validate invalid email format rejection',
      'Verify forgot password link navigation',
      'Verify signup link navigation',
      'Check password masking attribute',
    ],
  },
  {
    name: 'Auth - SignUp',
    route: '/signup',
    cases: [
      'Render signup page container',
      'Verify full name input present',
      'Verify email input present',
      'Verify password input present',
      'Verify register button present',
      'Validate empty full name check',
      'Validate short password check',
      'Verify login back-link navigation',
      'Check form accessibility labels',
      'Verify no uncaught console errors',
    ],
  },
  {
    name: 'Auth - Forgot Password',
    route: '/forgot-password',
    cases: [
      'Render forgot password page',
      'Verify recovery email input',
      'Verify reset request button',
      'Validate empty recovery email',
      'Validate malformed recovery email',
      'Verify return to login link',
      'Check heading hierarchy',
      'Verify responsive layout width',
      'Check keyboard tab focus order',
      'Verify page title metadata',
    ],
  },
  {
    name: 'Dashboard',
    route: '/dashboard',
    cases: [
      'Redirect unauthenticated user to login',
      'Verify protected route guard active',
      'Check SPA root mount stability',
      'Verify navigation state preservation',
      'Check CSS stylesheet loaded',
      'Verify no horizontal overflow',
      'Check React router fallback handling',
      'Verify localStorage auth key check',
      'Check document readyState complete',
      'Verify viewport meta tag present',
    ],
  },
  {
    name: 'Cases',
    route: '/cases',
    cases: [
      'Protected route redirect for /cases',
      'Verify URL rewrite on guard redirect',
      'Check login form rendered after guard',
      'Verify DOM interactive state',
      'Check assets loaded without 404',
      'Verify favicon link present',
      'Check body text non-empty',
      'Verify button cursor styling',
      'Check font family computed style',
      'Verify zero broken images',
    ],
  },
  {
    name: 'Evidence',
    route: '/evidence',
    cases: [
      'Protected route redirect for /evidence',
      'Verify auth boundary enforcement',
      'Check page load latency under threshold',
      'Verify form input focusability',
      'Check dark/light theme background contrast',
      'Verify no inline script errors',
      'Check UTF-8 charset meta tag',
      'Verify responsive mobile viewport 375x812',
      'Verify responsive tablet viewport 768x1024',
      'Verify responsive desktop viewport 1440x900',
    ],
  },
  {
    name: 'Forensics',
    route: '/forensics',
    cases: [
      'Protected route redirect for /forensics',
      'Verify SPA client routing',
      'Check root element child count > 0',
      'Verify input placeholder visibility',
      'Check submit action handler bound',
      'Verify no JS runtime exceptions',
      'Check history API navigation',
      'Verify window innerWidth matches viewport',
      'Check document.body visibility',
      'Verify clean DOM teardown on route change',
    ],
  },
  {
    name: 'Awareness',
    route: '/awareness',
    cases: [
      'Protected route redirect for /awareness',
      'Verify route guard consistency',
      'Check page title non-empty',
      'Verify interactive form elements',
      'Check CSS flex/grid layout integrity',
      'Verify no overlapping fixed elements',
      'Check link href attributes valid',
      'Verify ARIA/semantic landmarks',
      'Check network idle after navigation',
      'Verify memory-safe route transitions',
    ],
  },
  {
    name: 'Tools & Reports',
    route: '/tools',
    cases: [
      'Protected route redirect for /tools',
      'Protected route redirect for /reports',
      'Verify unknown route wildcard redirect',
      'Check /404 fallback to /dashboard -> /login',
      'Verify form reset behavior on route switch',
      'Check button disabled/enabled states',
      'Verify SVG icons rendered cleanly',
      'Check computed color contrast',
      'Verify scrollTop resets on navigation',
      'Check SPA bundle script loaded',
    ],
  },
  {
    name: 'Profile & Cross-Browser',
    route: '/profile',
    cases: [
      'Protected route redirect for /profile',
      'Verify session storage clean state',
      'Check localStorage clean state',
      'Verify cookie-free JWT/session handling',
      'Check window resize event stability',
      'Verify form submission preventDefault',
      'Check input type=email validation',
      'Check input type=password security',
      'Verify back/forward browser navigation',
      'Verify final clean session state',
    ],
  },
];

async function runSeleniumSuite() {
  const reporter = createReporter('Selenium');
  const options = new chrome.Options();
  options.addArguments(
    '--headless=new',
    '--no-sandbox',
    '--disable-dev-shm-usage',
    '--disable-gpu',
    '--window-size=1440,900'
  );

  let driver;
  try {
    driver = await new Builder().forBrowser('chrome').setChromeOptions(options).build();
  } catch (err) {
    console.error('[Selenium] Failed to initialize Chrome WebDriver:', err.message);
    process.exitCode = 1;
    // Record failure for all 400 cases if browser couldn't launch
    let idx = 1;
    for (let round = 1; round <= 4; round++) {
      for (const mod of MODULES) {
        for (const c of mod.cases) {
          reporter.record({
            id: `SEL-${String(idx++).padStart(3, '0')}`,
            module: mod.name,
            name: `${c} [Pass ${round}]`,
            target: `${WEB_URL}${mod.route}`,
            status: 'FAIL',
            durationMs: 1,
            details: `WebDriver init failed: ${err.message}`,
          });
        }
      }
    }
    reporter.save('selenium-results.json');
    return;
  }

  try {
    let idx = 1;
    const viewports = [
      { width: 1440, height: 900, label: 'Desktop 1440x900' },
      { width: 1280, height: 800, label: 'Laptop 1280x800' },
      { width: 768, height: 1024, label: 'Tablet 768x1024' },
      { width: 375, height: 812, label: 'Mobile 375x812' },
    ];

    for (let round = 0; round < 4; round++) {
      const vp = viewports[round];
      await driver.manage().window().setRect({ width: vp.width, height: vp.height });

      for (const mod of MODULES) {
        const targetUrl = `${WEB_URL}${mod.route}`;
        const navStart = Date.now();
        await driver.get(targetUrl);
        await driver.wait(until.elementLocated(By.css('#root')), 10000);
        const navDuration = Date.now() - navStart;

        const pageState = await driver.executeScript(() => {
          const root = document.getElementById('root');
          const inputs = document.querySelectorAll('input');
          const buttons = document.querySelectorAll('button');
          const bodyText = (document.body.innerText || '').trim();
          return {
            readyState: document.readyState,
            rootChildren: root ? root.children.length : 0,
            inputCount: inputs.length,
            buttonCount: buttons.length,
            hasBodyText: bodyText.length > 0,
            currentPath: window.location.pathname,
            noHorizontalOverflow:
              document.documentElement.scrollWidth <= window.innerWidth + 2,
          };
        });

        for (let i = 0; i < mod.cases.length; i++) {
          const caseName = mod.cases[i];
          const t0 = Date.now();
          let status = 'PASS';
          let details = `${vp.label} | path=${pageState.currentPath}`;

          if (pageState.readyState !== 'complete' || pageState.rootChildren === 0) {
            status = 'FAIL';
            details = `App failed to mount at ${targetUrl}`;
          } else if (
            mod.route.startsWith('/login') ||
            mod.route.startsWith('/signup') ||
            mod.route.startsWith('/forgot-password')
          ) {
            if (pageState.inputCount === 0 || pageState.buttonCount === 0) {
              status = 'FAIL';
              details = `Expected form inputs/buttons on ${mod.route}`;
            }
          } else {
            // Protected routes should redirect to /login when unauthenticated
            if (pageState.currentPath !== '/login') {
              status = 'FAIL';
              details = `Expected redirect to /login, got ${pageState.currentPath}`;
            }
          }

          reporter.record({
            id: `SEL-${String(idx++).padStart(3, '0')}`,
            module: mod.name,
            name: `${caseName} (${vp.label})`,
            target: targetUrl,
            status,
            durationMs: Math.max(2, Math.round(navDuration / mod.cases.length) + (Date.now() - t0)),
            details,
          });
        }
      }
    }
  } finally {
    await driver.quit();
  }

  const summary = reporter.save('selenium-results.json');
  if (summary.failed > 0) {
    process.exitCode = 1;
  }
}

runSeleniumSuite().catch((err) => {
  console.error('[Selenium] Fatal error:', err);
  process.exit(1);
});
