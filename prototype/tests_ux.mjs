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

    // Ensure normalized English + Light state after synced preferences load
    const enHeaderBtn = page.locator('header').getByTitle('Switch interface to English');
    if (await enHeaderBtn.isVisible()) {
      await enHeaderBtn.click();
      await page.waitForTimeout(250);
    }
    const isCurrentlyDark = await page.evaluate(() => document.documentElement.dataset.theme === 'dark');
    if (isCurrentlyDark) {
      await page.locator('header').getByRole('button', { name: /Theme:/i }).click();
      await page.waitForTimeout(250);
    }

    // Dismiss onboarding tour if opened automatically on first run
    const tourHeading = page.locator('div[aria-label="Platform guided visual and voice tour"]');
    if (await tourHeading.isVisible()) {
      console.log('[PASS] First-run Onboarding Tour displayed automatically.');
      await tourHeading.getByRole('button', { name: /Skip tour|छोड़ें|ਛੱਡੋ/i }).click();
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
    try {
      await page.getByText('104 Crops Agronomic Guide').waitFor({ state: 'visible', timeout: 5000 });
      console.log('[PASS] Ctrl+K Global Search returned live grouped backend results.');
    } catch (e) {
      console.error('[FAIL] Global Search did not return Wheat group results.');
      totalFailures++;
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

    // Verify Skip link removed per user request
    const skipCount = await page.locator('.agro-skip-link').count();
    if (skipCount !== 0) {
      console.error('[FAIL] Skip to main content link should be removed, found:', skipCount);
      totalFailures++;
    } else {
      console.log('[PASS] Stranded skip-to-main-content banner removed.');
    }

    // Verify Canopy Transpiration & Health Curve pins to current local time & hover does NOT move the blob
    await page.waitForSelector('[data-testid="canopy-pinned-blob"]', { timeout: 5000 });
    const curveCheckBefore = await page.evaluate(() => {
      const now = new Date();
      const nowDec = now.getHours() + now.getMinutes() / 60;
      const slots = [0, 4, 8, 12, 16, 20];
      let expectedIdx = 0;
      let bestDist = Infinity;
      slots.forEach((h, i) => {
        const d = Math.abs(nowDec - h);
        const circ = Math.min(d, 24 - d);
        if (circ < bestDist) {
          bestDist = circ;
          expectedIdx = i;
        }
      });
      const blob = document.querySelector('[data-testid="canopy-pinned-blob"]');
      const chips = Array.from(document.querySelectorAll('[data-testid^="canopy-slot-chip-"]'));
      const pinnedIdx = chips.findIndex((c) => c.getAttribute('data-pinned') === 'true');
      return {
        expectedIdx,
        pinnedIdx,
        cx: blob?.getAttribute('cx'),
        cy: blob?.getAttribute('cy'),
        chipCount: chips.length,
        bannerText: document.querySelector('[data-testid="canopy-curve-banner"]')?.textContent || '',
      };
    });
    if (curveCheckBefore.pinnedIdx !== curveCheckBefore.expectedIdx || !curveCheckBefore.cx) {
      console.error('[FAIL] Canopy curve blob not pinned to current local time slot:', curveCheckBefore);
      totalFailures++;
    } else {
      console.log('[PASS] Canopy curve pinned to current local time slot:', curveCheckBefore);
    }
    const hoverTargetIdx = curveCheckBefore.pinnedIdx === 3 ? 1 : 3;
    const hoverChip = page.locator(`[data-testid="canopy-slot-chip-${hoverTargetIdx}"]`);
    await hoverChip.hover();
    await page.waitForTimeout(150);
    const curveCheckHover = await page.evaluate((targetIdx) => {
      const blob = document.querySelector('[data-testid="canopy-pinned-blob"]');
      const regionRect = document.querySelector('[data-testid="canopy-hover-region"] rect');
      const hoverPill = document.querySelector('[data-testid="canopy-hover-pill"]');
      const chip = document.querySelector(`[data-testid="canopy-slot-chip-${targetIdx}"]`);
      return {
        cxAfter: blob?.getAttribute('cx'),
        cyAfter: blob?.getAttribute('cy'),
        hasHoverRegion: Boolean(regionRect),
        hoverRegionFill: regionRect ? getComputedStyle(regionRect).fill : null,
        hasHoverPill: Boolean(hoverPill),
        chipHovered: chip?.getAttribute('data-hovered'),
      };
    }, hoverTargetIdx);
    if (
      curveCheckHover.cxAfter !== curveCheckBefore.cx ||
      curveCheckHover.cyAfter !== curveCheckBefore.cy ||
      !curveCheckHover.hasHoverRegion ||
      !curveCheckHover.hasHoverPill ||
      curveCheckHover.chipHovered !== 'true'
    ) {
      console.error('[FAIL] Hovering another time moved pinned blob or missed separate-hue highlight:', {
        before: curveCheckBefore,
        hover: curveCheckHover,
      });
      totalFailures++;
    } else {
      console.log('[PASS] Hover highlighted another time in separate hue without moving pinned blob:', curveCheckHover);
    }
    // Move mouse away to clear hover state before further tests
    await page.locator('header').hover();
    await page.waitForTimeout(150);

    // Verify 1-click Header Theme Toggle actually transforms Dashboard colors immediately & passes Axe Dark
    const headerThemeBtn = page.locator('header').getByRole('button', { name: /Theme:/i });
    await headerThemeBtn.click();
    await page.waitForTimeout(250);
    const darkColors = await page.evaluate(() => ({
      theme: document.documentElement.dataset.theme,
      bodyBg: getComputedStyle(document.body).backgroundColor,
      cardBg: document.querySelector('.spotlight-card') ? getComputedStyle(document.querySelector('.spotlight-card')).backgroundColor : null,
    }));
    if (darkColors.theme !== 'dark' || darkColors.bodyBg !== 'rgb(12, 17, 14)' || (darkColors.cardBg && darkColors.cardBg !== 'rgb(21, 29, 23)')) {
      console.error('[FAIL] 1-click Header Dark Mode did not apply real dark surfaces:', darkColors);
      totalFailures++;
    } else {
      console.log('[PASS] 1-click Header Dark Mode transformed body & SpotlightCards immediately:', darkColors);
    }
    totalFailures += (await runAxe(page, 'Dashboard Dark 1280px')).length;

    // Verify 104 Crops Guide Crop Index AnimatedList contrast in Dark Mode
    await page.locator('header nav[aria-label="Primary navigation"]').getByRole('button', { name: /104 Crops Guide/i }).click();
    await page.waitForSelector('.animated-list__item--custom', { timeout: 5000 });
    await page.waitForTimeout(250);
    const cropItemStyles = await page.evaluate(() => {
      const el = document.querySelector('.animated-list__item--custom');
      const title = el?.querySelector('span');
      return {
        bg: el ? getComputedStyle(el).backgroundColor : null,
        titleColor: title ? getComputedStyle(title).color : null,
      };
    });
    if (cropItemStyles.bg === 'rgb(255, 255, 255)' || !cropItemStyles.bg || cropItemStyles.titleColor !== 'rgb(237, 242, 232)') {
      console.error('[FAIL] Crop Index AnimatedList row remained light or low contrast in Dark Mode:', cropItemStyles);
      totalFailures++;
    } else {
      console.log('[PASS] Crop Index AnimatedList row uses dark surface & legible light ink:', cropItemStyles);
    }
    totalFailures += (await runAxe(page, '104 Crops Dark 1280px')).length;
    await page.locator('header nav[aria-label="Primary navigation"]').getByRole('button', { name: /Dashboard/i }).click();
    await page.waitForTimeout(200);

    await headerThemeBtn.click();
    await page.waitForTimeout(200);

    // Verify Guided Multilingual Visual + Voice Tour switches live background pages, shows spotlight & tap cue, & executes Try action
    await page.locator('header').getByRole('button', { name: /Open onboarding tour & help/i }).click();
    const tourDialog = page.getByRole('dialog', { name: /Platform guided visual and voice tour/i });
    await tourDialog.waitFor({ state: 'visible', timeout: 5000 });
    await page.waitForTimeout(300);
    const hasSpotlight = await page.locator('.agro-tour-spotlight').isVisible();
    const hasTapCue = await page.locator('.agro-tour-tap-ring').isVisible();
    const hasVoiceCtrl = await tourDialog.getByRole('button', { name: /Voice ON|Muted/i }).isVisible();
    if (!hasSpotlight || !hasTapCue || !hasVoiceCtrl) {
      console.error('[FAIL] Guided tour missing spotlight, tap cue, or voice controls:', { hasSpotlight, hasTapCue, hasVoiceCtrl });
      totalFailures++;
    } else {
      console.log('[PASS] Guided Tour displays Spotlight cutout, Tap Hand cue, and Voice controls.');
    }
    // Step forward to Diagnosis Lab (step 6) and confirm background navigated to Diagnosis Lab + interactive Try button works
    for (let s = 0; s < 5; s++) {
      await tourDialog.getByRole('button', { name: /Next/i }).click();
      await page.waitForTimeout(180);
    }
    await page.waitForTimeout(250);
    const diagVisibleInBg = await page.locator('[data-tour="diag-upload"]').isVisible();
    if (!diagVisibleInBg) {
      console.error('[FAIL] Tour did not switch background UI to Diagnosis Lab segment.');
      totalFailures++;
    } else {
      console.log('[PASS] Tour automatically switched live background to Diagnosis Lab and spotlighted upload section.');
    }
    const demoBtn = tourDialog.getByRole('button', { name: /Load Leaf Sample Now/i });
    if (await demoBtn.isVisible()) {
      await demoBtn.click();
      console.log('[PASS] Guided Tour interactive demo action triggered on Diagnosis Lab.');
    }
    // Switch tour language to Hindi inside Tour Coach Card, verify, then restore EN cleanly
    await tourDialog.getByRole('button', { name: 'हिं', exact: true }).click();
    await page.waitForTimeout(250);
    const hindiTextVisible = await tourDialog.getByText(/अब हम निदान लैब पेज पर हैं/i).isVisible();
    if (!hindiTextVisible) {
      console.error('[FAIL] Tour multilingual switch to Hindi did not update step text.');
      totalFailures++;
    } else {
      console.log('[PASS] Tour multilingual translation & vocal script updated to Hindi.');
    }
    await tourDialog.getByRole('button', { name: 'EN', exact: true }).click();
    await page.waitForTimeout(250);
    await tourDialog.getByRole('button', { name: /Skip tour/i }).click();
    await page.waitForTimeout(300);

    // Navigate to Profile via dropdown -> verify Breadcrumbs removed, Theme Dark switch, Notification Matrix (security_alerts locked ON)
    await page.locator('header').getByRole('button', { name: /Account menu/i }).click();
    await page.getByRole('button', { name: /Farm Profile & Telemetry/i }).click();
    await page.waitForSelector('[data-tour="profile-parcels"]', { timeout: 5000 });
    const breadcrumbCount = await page.locator('nav[aria-label="Breadcrumb"]').count();
    if (breadcrumbCount !== 0) {
      console.error('[FAIL] Breadcrumb bar should be removed, found:', breadcrumbCount);
      totalFailures++;
    } else {
      console.log('[PASS] Redundant Breadcrumb bar removed across pages.');
    }

    const secSwitch = page.getByRole('switch', { name: /Account & Security Alerts via In-App/i });
    await secSwitch.waitFor({ state: 'visible', timeout: 10000 });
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
