import fs from 'node:fs/promises';
import path from 'node:path';
import { Builder, By, until } from 'selenium-webdriver';
import firefox from 'selenium-webdriver/firefox.js';

const DRIVER_URL = process.env.DRIVER_URL ?? 'http://localhost:4173';
const ADMIN_URL = process.env.ADMIN_URL ?? 'http://localhost:4174';
const SCREENSHOT_DIR = path.resolve('e2e', 'artifacts');
const TIMEOUT_MS = 30000;

let driver;

try {
    await fs.mkdir(SCREENSHOT_DIR, { recursive: true });
    driver = await createDriver();

    console.log('Starting driver flow...');
    await runDriverFlow(driver);
    console.log('Starting admin flow...');
    await runAdminFlow(driver);

    console.log('ParkEase live end-to-end browser test passed.');
} catch (error) {
    if (driver) {
        const screenshot = await driver.takeScreenshot().catch(() => null);
        if (screenshot) {
            await fs.writeFile(path.join(SCREENSHOT_DIR, 'failure.png'), screenshot, 'base64');
        }
    }
    console.error(error instanceof Error ? error.message : String(error));
    process.exitCode = 1;
} finally {
    await driver?.quit().catch(() => undefined);
}

async function createDriver() {
    const options = new firefox.Options().addArguments('-headless');
    options.setBinary('/snap/firefox/current/usr/lib/firefox/firefox');
    return new Builder().forBrowser('firefox').setFirefoxOptions(options).build();
}

async function runDriverFlow(browser) {
    await browser.get(DRIVER_URL);

    await findVisible(browser, By.xpath("//h1[contains(., 'Parking inventory, bookings, host operations, and assistant booking')]") );
    console.log('Driver page loaded.');
    await browser.wait(async () => (await browser.findElements(By.css('.result-card'))).length > 0, TIMEOUT_MS);
    await waitForSelectValue(browser, By.xpath("//label[contains(., 'Booking vehicle')]//select"));
    await assertNoErrorBanner(browser, 'driver page load');
    console.log('Driver search results and vehicle selector are ready.');

    const initialBookings = (await browser.findElements(By.css('.booking-card'))).length;
    console.log(`Initial visible bookings: ${initialBookings}`);
    const bookButton = await findVisible(browser, By.xpath("//button[normalize-space()='Book this spot']"));
    await bookButton.click();
    console.log('Submitted direct booking.');

    try {
        await browser.wait(async () => {
            const cards = await browser.findElements(By.css('.booking-card'));
            return cards.length > initialBookings;
        }, TIMEOUT_MS, 'driver booking did not appear');
    } catch (error) {
        const currentBookings = (await browser.findElements(By.css('.booking-card'))).length;
        console.log(`Visible bookings after wait: ${currentBookings}`);
        throw error;
    }
    await assertNoErrorBanner(browser, 'direct booking');
    console.log('Driver booking rendered.');

    const chatInput = await findVisible(browser, By.css('.chat-input'));
    await chatInput.clear();
    await chatInput.sendKeys('Find covered parking near my city center for tomorrow morning under Rs 70 per hour');
    const sendButton = await findVisible(browser, By.xpath("//button[normalize-space()='Send to assistant']"));
    await sendButton.click();
    console.log('Submitted assistant request.');

    await browser.wait(async () => {
        const bubbles = await browser.findElements(By.css('.chat-bubble'));
        if (bubbles.length < 2) {
            return false;
        }
        for (const bubble of bubbles) {
            const text = await bubble.getText();
            if (text.includes('Here are the best matches I found')) {
                return true;
            }
        }
        return false;
    }, TIMEOUT_MS, 'assistant response did not render');
    await assertNoErrorBanner(browser, 'assistant flow');
    console.log('Assistant response rendered.');
}

async function runAdminFlow(browser) {
    await browser.get(ADMIN_URL);

    await findVisible(browser, By.xpath("//h1[contains(., 'Operational console across listing, booking, payment, trust, analytics, AI, and notification slices')]") );
    console.log('Admin page loaded.');
    await browser.wait(async () => (await browser.findElements(By.css('.admin-card'))).length >= 6, TIMEOUT_MS);
    await assertNoErrorBanner(browser, 'admin page load');
    console.log('Admin cards rendered.');

    const bodyText = await browser.findElement(By.css('body')).getText();
    const expectedSections = [
        'Host dashboard metrics',
        'Host inventory',
        'Host-side reservations',
        'Ledger preview',
        'Reviews and disputes',
        'Dispatch previews'
    ];
    for (const section of expectedSections) {
        if (!bodyText.includes(section)) {
            throw new Error(`admin page missing section: ${section}`);
        }
    }
    console.log('Admin sections verified.');
}

async function findVisible(browser, locator) {
    const element = await browser.wait(until.elementLocated(locator), TIMEOUT_MS);
    await browser.wait(until.elementIsVisible(element), TIMEOUT_MS);
    return element;
}

async function waitForSelectValue(browser, locator) {
    const select = await findVisible(browser, locator);
    await browser.wait(async () => Boolean(await select.getAttribute('value')), TIMEOUT_MS, 'select value was not populated');
    return select;
}

async function assertNoErrorBanner(browser, context) {
    const banners = await browser.findElements(By.css('.error-banner'));
    if (banners.length === 0) {
        return;
    }
    const text = (await banners[0].getText()).trim();
    if (text) {
        throw new Error(`${context}: ${text}`);
    }
}