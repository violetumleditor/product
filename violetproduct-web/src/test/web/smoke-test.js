// Opens a website made by "mvn package -Pweb" in Chrome, and checks that each application really starts, is used and keeps its
// file: node smoke-test.js <folder of the site> <application of the site: uml or home> [folder for the screenshots]
// Needs the module "playwright-core" and Google Chrome (or "playwright" with its own browser).
const fs = require("fs");
const http = require("http");
const path = require("path");

function findBrowser() {
  try {
    return { chromium: require("playwright").chromium, options: {} };
  } catch (e) {
    return { chromium: require("playwright-core").chromium, options: { channel: "chrome" } };
  }
}

const TYPES = { ".html": "text/html", ".js": "text/javascript", ".svg": "image/svg+xml" };

function serve(folder) {
  const server = http.createServer((request, response) => {
    const name = path.normalize(decodeURIComponent(new URL(request.url, "http://localhost").pathname)).slice(1) || "index.html";
    const file = path.join(folder, name);
    if (!file.startsWith(folder) || !fs.existsSync(file)) {
      response.writeHead(404);
      response.end();
      return;
    }
    response.writeHead(200, { "content-type": TYPES[path.extname(file)] || "application/octet-stream" });
    fs.createReadStream(file).pipe(response);
  });
  return new Promise(resolve => server.listen(0, "127.0.0.1", () => resolve(server)));
}

async function getStoredDiagrams(page) {
  return page.evaluate(() => new Promise((resolve, reject) => {
    const request = indexedDB.open("cjFS_/files/");
    request.onerror = () => reject(request.error);
    request.onsuccess = () => {
      const keys = request.result.transaction("files").objectStore("files").getAllKeys();
      keys.onsuccess = () => resolve(keys.result.filter(key => String(key).endsWith(".violet.html")));
    };
  }));
}

function check(isRight, message) {
  if (!isRight) {
    throw new Error(message);
  }
  console.log("ok: " + message);
}

// Steps of each application: draws something, on a window of 1200 x 800 in English
const DRAW = {
  // The tool "Exterior wall", then a wall from corner to corner
  home: async page => {
    await page.mouse.click(57, 315);
    await page.waitForTimeout(300);
    for (const x of [400, 750]) {
      await page.mouse.move(x, 200);
      await page.waitForTimeout(100);
      await page.mouse.click(x, 200);
      await page.waitForTimeout(300);
    }
    await page.keyboard.press("Escape");
  },
  // File > New > Blank diagram, then a rectangle
  uml: async page => {
    await page.mouse.click(54, 13);
    await page.waitForTimeout(300);
    await page.mouse.move(90, 40, { steps: 3 });
    await page.waitForTimeout(500);
    await page.mouse.move(240, 40, { steps: 3 });
    await page.mouse.click(240, 40);
    await page.waitForTimeout(1500);
    // The tool "Rectangle"
    await page.mouse.click(83, 234);
    await page.waitForTimeout(300);
    await page.mouse.click(700, 400);
  }
};

async function tryApplication(browser, base, siteApplication, application, screenshots) {
  const context = await browser.newContext({ viewport: { width: 1200, height: 800 }, locale: "en-US" });
  const page = await context.newPage();
  const errors = [];
  page.on("pageerror", error => errors.push(error.stack || error.message));
  page.on("console", message => message.type() === "error" && !/404/.test(message.text()) && errors.push(message.text()));
  const start = Date.now();
  const show = name => screenshots && page.screenshot({ path: path.join(screenshots, siteApplication + "-" + application + "-" + name + ".png") });
  try {
    await page.goto(base + (application === siteApplication ? "" : "?app=" + application));
    await page.waitForSelector(".awt-window", { timeout: 60000 });
    console.log("ok: first window of " + application + " after " + (Date.now() - start) + " ms");
    await page.waitForTimeout(2000);
    // The getting started guide
    await page.keyboard.press("Escape");
    await page.waitForTimeout(500);
    await DRAW[application](page);
    // Saved by itself after 2 seconds
    await page.waitForTimeout(3500);
    await show("drawn");
    const diagrams = await getStoredDiagrams(page);
    check(diagrams.length === 1, "one diagram kept by the browser: " + diagrams);
    await page.reload();
    await page.waitForSelector(".awt-window", { timeout: 60000 });
    await page.waitForTimeout(2000);
    await show("opened-again");
    const title = await page.title();
    check(title.includes(diagrams[0].split("/").pop()), "opened again: " + title);
    check(errors.length === 0, "no error in the page" + errors.map(error => "\n" + error).join(""));
  } catch (e) {
    await show("failed");
    errors.forEach(error => console.error(error));
    throw e;
  } finally {
    await context.close();
  }
}

async function trySkillPage(browser, base) {
  const page = await browser.newPage();
  await page.goto(base + "get-skill.html");
  await page.waitForSelector("#download:enabled", { timeout: 30000 });
  const [download] = await Promise.all([page.waitForEvent("download"), page.click("#download")]);
  check(/^violet-(uml|home)-editor-skill-.+\.zip$/.test(download.suggestedFilename()), "skill: " + download.suggestedFilename());
  await page.close();
}

(async () => {
  const [folder, application, screenshots] = process.argv.slice(2);
  if (screenshots) {
    fs.mkdirSync(screenshots, { recursive: true });
  }
  const server = await serve(path.resolve(folder));
  const { chromium, options } = findBrowser();
  const browser = await chromium.launch(options);
  try {
    const base = "http://127.0.0.1:" + server.address().port + "/";
    for (const tried of application === "uml" ? ["uml", "home"] : ["home"]) {
      await tryApplication(browser, base, application, tried, screenshots);
    }
    await trySkillPage(browser, base);
  } finally {
    await browser.close();
    server.close();
  }
})().catch(error => {
  console.error("FAILED: " + error.message);
  process.exit(1);
});
