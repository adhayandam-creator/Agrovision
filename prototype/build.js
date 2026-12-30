/**
 * Build script to compile app.jsx to app.js
 * Usage: node build.js
 */
const fs = require('fs');
const path = require('path');
const https = require('https');
const vm = require('vm');

function fetchUrl(url) {
  return new Promise((resolve, reject) => {
    https.get(url, (res) => {
      if (res.statusCode >= 300 && res.statusCode < 400 && res.headers.location) {
        const nextUrl = res.headers.location.startsWith('http') 
          ? res.headers.location 
          : 'https://unpkg.com' + res.headers.location;
        return fetchUrl(nextUrl).then(resolve).catch(reject);
      }
      let data = '';
      res.on('data', chunk => data += chunk);
      res.on('end', () => resolve(data));
    }).on('error', reject);
  });
}

async function getBabel() {
  const localBabel = path.join(__dirname, 'js', 'babel.min.js');
  if (fs.existsSync(localBabel)) {
    return fs.readFileSync(localBabel, 'utf-8');
  }
  const data = await fetchUrl('https://unpkg.com/@babel/standalone/babel.min.js');
  fs.writeFileSync(localBabel, data, 'utf-8');
  return data;
}

async function build() {
  console.log('Compiling app.jsx -> app.js ...');
  try {
    const babelCode = await getBabel();
    const sandbox = { window: {}, console: console };
    vm.createContext(sandbox);
    vm.runInContext(babelCode, sandbox);
    const Babel = sandbox.Babel || sandbox.window.Babel;

    const jsxPath = path.join(__dirname, 'js', 'app.jsx');
    const jsPath = path.join(__dirname, 'js', 'app.js');
    const jsx = fs.readFileSync(jsxPath, 'utf-8');

    const output = Babel.transform(jsx, {
      presets: [
        ['react', { runtime: 'classic' }]
      ]
    }).code;

    fs.writeFileSync(jsPath, output, 'utf-8');
    console.log(`[SUCCESS] Compiled app.js (${output.length} bytes)`);

    // Cache-bust js/api_client.js and js/app.js in index.html & sync static/prototype
    const stamp = Date.now().toString(36);
    const indexPath = path.join(__dirname, 'index.html');
    if (fs.existsSync(indexPath)) {
      let html = fs.readFileSync(indexPath, 'utf-8');
      html = html
        .replace(/css\/style\.css(\?v=[a-z0-9_]+)?/g, `css/style.css?v=${stamp}`)
        .replace(/js\/translations\.js(\?v=[a-z0-9_]+)?/g, `js/translations.js?v=${stamp}`)
        .replace(/js\/api_client\.js(\?v=[a-z0-9_]+)?/g, `js/api_client.js?v=${stamp}`)
        .replace(/js\/app\.js(\?v=[a-z0-9_]+)?/g, `js/app.js?v=${stamp}`);
      fs.writeFileSync(indexPath, html, 'utf-8');
    }

    // Sync to static/prototype if present
    const staticRoot = path.join(__dirname, '..', 'Data', 'agrovision', 'app', 'static', 'prototype');
    const staticJsPath = path.join(staticRoot, 'js', 'app.js');
    if (fs.existsSync(path.dirname(staticJsPath))) {
      fs.writeFileSync(staticJsPath, output, 'utf-8');
      const srcApi = path.join(__dirname, 'js', 'api_client.js');
      const srcCss = path.join(__dirname, 'css', 'style.css');
      if (fs.existsSync(srcApi)) fs.copyFileSync(srcApi, path.join(staticRoot, 'js', 'api_client.js'));
      if (fs.existsSync(srcCss) && fs.existsSync(path.join(staticRoot, 'css'))) {
        fs.copyFileSync(srcCss, path.join(staticRoot, 'css', 'style.css'));
      }
      if (fs.existsSync(indexPath)) fs.copyFileSync(indexPath, path.join(staticRoot, 'index.html'));
      console.log(`[SUCCESS] Synced app.js, api_client.js, style.css & index.html (v=${stamp})`);
    }
    process.exit(0);
  } catch (err) {
    console.error('[ERROR] Compilation failed:', err);
    process.exit(1);
  }
}

build();
