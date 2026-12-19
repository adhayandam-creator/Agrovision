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

    // Sync to static/prototype if present
    const staticJsPath = path.join(__dirname, '..', 'Data', 'agrovision', 'app', 'static', 'prototype', 'js', 'app.js');
    if (fs.existsSync(path.dirname(staticJsPath))) {
      fs.writeFileSync(staticJsPath, output, 'utf-8');
      console.log(`[SUCCESS] Synced to static/prototype/js/app.js`);
    }
    process.exit(0);
  } catch (err) {
    console.error('[ERROR] Compilation failed:', err);
    process.exit(1);
  }
}

build();
