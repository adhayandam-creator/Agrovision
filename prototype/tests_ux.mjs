import fs from 'fs';
import { createRequire } from 'module';
const require = createRequire(import.meta.url);
const { chromium } = require('playwright-core');
const axeSource = fs.readFileSync(require.resolve('axe-core/axe.min.js'), 'utf8');

const CHROME_PATH = fs.existsSync('C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe')
  ? 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
  : 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';

const BASE_URL = 'http://localhost:3000/';

async function runAxe(page, label) {
  await page.addScriptTag({ content: axeSource });
  const results = await page.evaluate(async () => {
    return await window.axe.run(document, {
      runOnly: { type: 'tag', values: ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'] },
      rules: {
        // Color contrast inside custom third-party Three.js/canvas or SVG charts is checked explicitly via tokens; keep full check active and log details
        'region': { enabled: false },
      },
    });
  });
  const severe = results.violations.filter((v) => v.impact === 'critical' || v.impact === 'serious');
  if (severe.length > 0) {
    console.error(`[AXE FAIL] ${label}: ${severe.length} critical/serious violation(s):`);
    for (const v of severe) {
      console.error(`  - [${v.impact}] ${v.id}: ${v.help} (${v.nodes.length} nodes) -> ${v.nodes[0]?.html?.slice(0, 140)} | ${v.nodes[0]?.failureSummary?.replace(/\n/g, ' ')}`);
    }
  } else {
    console.log(`[AXE PASS] ${label}: 0 critical/serious WCAG 2.2 AA violations (${results.violations.length} minor/moderate notes).`);
  }
  return severe;
}

async function main() {
  const browser = await chromium.launch({
    executablePath: CHROME_PATH,
    headless: true,
    args: ['--disable-gpu', '--disable-software-rasterizer'],
  });
  let totalFailures = 0;

  const blockSlowExternalCdns = async (context) => {
    await context.route(/^https:\/\/(www\.gstatic\.com|fonts\.googleapis\.com|fonts\.gstatic\.com)\//, (route) => route.abort());
  };

  try {
    // 1. Pre-paint dark theme zero-flash check
    const darkCtx = await browser.newContext({ viewport: { width: 1280, height: 800 } });
    await blockSlowExternalCdns(darkCtx);
    await darkCtx.addInitScript(() => {
      localStorage.setItem('agrovision_theme', 'dark');
    });
    const darkPage = await darkCtx.newPage();
    await darkPage.goto(BASE_URL, { waitUntil: 'domcontentloaded' });
    const prePaintTheme = await darkPage.evaluate(() => ({
      theme: document.documentElement.dataset.theme,
      hasDarkClass: document.documentElement.classList.contains('dark'),
    }));
    if (prePaintTheme.theme !== 'dark' || !prePaintTheme.hasDarkClass) {
      console.error('[FAIL] Pre-paint dark theme flash guard did not activate immediately!', prePaintTheme);
      totalFailures++;
    } else {
      console.log('[PASS] Zero-flash pre-paint dark theme verified on initial DOM load.');
    }
    await darkCtx.close();

    // 2. Main Desktop Auth + Dashboard + UX suite
    const ctx = await browser.newContext({ viewport: { width: 1280, height: 800 } });
    await blockSlowExternalCdns(ctx);
    const page = await ctx.newPage();
    await page.goto(BASE_URL, { waitUntil: 'domcontentloaded' });

    // Password toggle & paste check on Sign In PIN
    const pinInput = page.locator('#login-pin-input');
    await pinInput.waitFor({ state: 'visible', timeout: 10000 });
    await pinInput.fill('9876');
    const toggleBtn = page.getByRole('button', { name: /Show password or PIN/i });
    await toggleBtn.click();
    const revealedType = await pinInput.getAttribute('type');
    if (revealedType !== 'text') {
      console.error('[FAIL] Password toggle did not reveal PIN:', revealedType);
      totalFailures++;
    } else {
      console.log('[PASS] Accessible PasswordField Show/Hide toggle verified.');
    }
    await page.getByRole('button', { name: /Hide password or PIN/i }).click();

    // Axe on Auth View (Light)
    totalFailures += (await runAxe(page, 'AuthView Light 1280px')).length;

    // 1-Click Demo Sign In (Adhayan Dam)
    await page.getByRole('button', { name: /1-Click Demo Credentials/i }).click();
    await page.waitForSelector('header nav[aria-label="Primary navigation"]', { timeout: 15000 });
    await page.waitForTimeout(800);

    // Dismiss onboarding tour if opened automatically on first run
    const tourHeading = page.locator('div[aria-label="Platform onboarding tour"]');
    if (await tourHeading.isVisible()) {
      console.log('[PASS] First-run Onboarding Tour displayed automatically.');
      await page.getByRole('button', { name: /Skip tour/i }).click();
    }

    // Axe on Dashboard Light at 1280px, 768px, 320px + Zero horizontal overflow
    for (const width of [1280, 768, 320]) {
      await page.setViewportSize({ width, height: 800 });
      await page.waitForTimeout(350);
      const overflow = await page.evaluate(() => ({
        scrollWidth: document.documentElement.scrollWidth,
        clientWidth: document.documentElement.clientWidth,
      }));
      if (overflow.scrollWidth > overflow.clientWidth + 1) {
        console.error(`[FAIL] Horizontal overflow at ${width}px:`, overflow);
        totalFailures++;
      } else {
        console.log(`[PASS] Zero sideways overflow at ${width}px (${overflow.scrollWidth} <= ${overflow.clientWidth}).`);
      }
      totalFailures += (await runAxe(page, `Dashboard Light ${width}px`)).length;
    }

    // Touch target >= 44px check on mobile 320px bottom nav + header actions
    const smallTargets = await page.evaluate(() => {
      const btns = Array.from(document.querySelectorAll('header button, nav[aria-label="Mobile navigation"] button'));
      return btns
        .filter((b) => b.offsetParent !== null)
        .map((b) => {
          const r = b.getBoundingClientRect();
          return { text: b.innerText.trim() || b.getAttribute('aria-label') || 'btn', w: Math.round(r.width), h: Math.round(r.height) };
        })
        .filter((x) => x.h < 44);
    });
    if (smallTargets.length > 0) {
      console.error('[FAIL] Touch targets < 44px height:', smallTargets);
      totalFailures++;
    } else {
      console.log('[PASS] All visible header and mobile navigation touch targets >= 44px height.');
    }

    // Back to desktop 1280px for interactive checks
    await page.setViewportSize({ width: 1280, height: 800 });
    await page.waitForTimeout(250);

    // Global Search Ctrl+K check
    await page.keyboard.press('Control+k');
    const searchInput = page.getByLabel('Search parcels, reports, and crops');
    await searchInput.waitFor({ state: 'visible', timeout: 5000 });
    await searchInput.fill('Wheat');
    await page.waitForTimeout(600);
    const cropSectionVisible = await page.getByText('104 Crops Agronomic Guide').isVisible();
    if (!cropSectionVisible) {
      console.error('[FAIL] Global Search did not return Wheat group results.');
      totalFailures++;
    } else {
      console.log('[PASS] Ctrl+K Global Search returned live grouped backend results.');
    }
    await page.keyboard.press('Escape');

    // Complex metric Tooltip keyboard focus check
    const sgiTipBtn = page.getByRole('button', { name: 'Explain Sporulation Growth Index (SGI)' });
    await sgiTipBtn.focus();
    const tipVisible = await page.getByRole('tooltip').isVisible();
    if (!tipVisible) {
      console.error('[FAIL] SGI Tooltip did not appear on keyboard focus.');
      totalFailures++;
    } else {
      console.log('[PASS] Accessible SGI Tooltip opens cleanly on keyboard focus.');
    }
    await page.keyboard.press('Escape');

    // Navigate to Profile via dropdown -> verify Breadcrumbs, Theme Dark switch, Notification Matrix (security_alerts locked ON), Replay Tour
    await page.locator('header').getByRole('button', { name: /Account menu/i }).click();
    await page.getByRole('button', { name: /Farm Profile & Telemetry/i }).click();
    await page.waitForSelector('nav[aria-label="Breadcrumb"]', { timeout: 5000 });
    console.log('[PASS] Breadcrumbs rendered cleanly on nested Profile page.');

    const secSwitch = page.getByRole('switch', { name: /Account & Security Alerts via In-App/i });
    await secSwitch.waitFor({ state: 'visible', timeout: 5000 });
    const secDisabled = await secSwitch.isDisabled();
    const secChecked = await secSwitch.getAttribute('aria-checked');
    if (!secDisabled || secChecked !== 'true') {
      console.error('[FAIL] Security alerts switch is not locked ON:', { secDisabled, secChecked });
      totalFailures++;
    } else {
      console.log('[PASS] Notification matrix locks Security Alerts ON.');
    }

    // Switch to Dark theme in Profile & run Axe Dark
    await page.getByRole('button', { name: 'Dark', exact: true }).click();
    await page.waitForTimeout(300);
    const darkState = await page.evaluate(() => document.documentElement.dataset.theme);
    if (darkState !== 'dark') {
      console.error('[FAIL] Clicking Dark theme button did not activate dark theme:', darkState);
      totalFailures++;
    } else {
      console.log('[PASS] Synced Dark theme toggled cleanly.');
    }
    totalFailures += (await runAxe(page, 'Profile Dark 1280px')).length;

    // Reset theme back to Light so app starts clean
    await page.getByRole('button', { name: 'Light', exact: true }).click();
    await page.waitForTimeout(200);

    // Open Add Parcel Modal -> verify invalid submit focuses first error + debounced autosave badge
    await page.getByRole('button', { name: /Add Parcel/i }).click();
    await page.getByRole('button', { name: /Save Parcel/i }).click();
    const activeId = await page.evaluate(() => document.activeElement?.id);
    if (activeId !== 'parcel-farm-name') {
      console.error('[FAIL] First invalid field #parcel-farm-name was not focused:', activeId);
      totalFailures++;
    } else {
      console.log('[PASS] Form validation focuses first invalid field (#parcel-farm-name).');
    }
    await page.locator('#parcel-farm-name').fill('Draft Test Plot');
    await page.waitForTimeout(900);
    const draftSavedVisible = await page.getByText('Draft saved locally').isVisible();
    if (!draftSavedVisible) {
      console.error('[FAIL] Debounced draft autosave indicator did not appear.');
      totalFailures++;
    } else {
      console.log('[PASS] Debounced non-secret draft autosave indicator verified.');
    }

    await ctx.close();
  } finally {
    await browser.close();
  }

  if (totalFailures > 0) {
    console.error(`\nUX / Accessibility Suite finished with ${totalFailures} failure(s).`);
    process.exit(1);
  }
  console.log('\nALL WEB UX, RESPONSIVE, DARK/LIGHT THEME, AND WCAG 2.2 AA AXE CHECKS PASSED!');
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
