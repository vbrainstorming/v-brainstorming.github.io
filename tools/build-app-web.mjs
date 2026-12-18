// Makes the Android app's copy of the game: android/app/src/main/assets/www/
//
//   node tools/build-app-web.mjs
//
// From web/index.html (the game, the same file that runs in any browser) it:
//   - swaps the Google Fonts links for the fonts bundled in android/app-web/fonts (works offline),
//   - adds window.FLORA_BUILD (version, privacy link, test-build switches) and native.js
//     (window.FloraNative, the bridge to the app) before the game's script, which reads both once.
// The Android build (and the GitHub workflow) runs this first. The output is not kept in git.
import { readFileSync, writeFileSync, mkdirSync, rmSync, cpSync, existsSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const src = join(root, 'web', 'index.html');
const extra = join(root, 'android', 'app-web');
const out = join(root, 'android', 'app', 'src', 'main', 'assets', 'www');

const fail = (msg) => { console.error('build-app-web: ' + msg); process.exit(1); };

// The app's version comes from android/app/build.gradle.kts, so there is one place to change it.
const gradle = readFileSync(join(root, 'android', 'app', 'build.gradle.kts'), 'utf8');
const vm = gradle.match(/versionName\s*=\s*"([^"]+)"/);
if (!vm) fail('versionName not found in android/app/build.gradle.kts');

const repo = process.env.GITHUB_REPOSITORY || 'vbrainstorming/v-brainstorming.github.io';
const build = {
  version: vm[1],
  vipProductId: 'vip_automerge',
  privacyPolicyUrl: 'https://github.com/' + repo + '/blob/main/PRIVACY.md',
  boosts: 'free', // closed-test build: no ads SDK yet, so a Sun Boost needs no ad
};

let html = readFileSync(src, 'utf8');

const fonts = /<!-- @@FONTS -->[\s\S]*?<!-- @@\/FONTS -->/;
if (!fonts.test(html)) fail('the <!-- @@FONTS --> block is missing from web/index.html');
html = html.replace(fonts, '<link rel="stylesheet" href="fonts/fonts.css">');

const firstScript = html.indexOf('<script>', html.indexOf('<body>'));
if (firstScript < 0) fail("the game's <script> was not found in web/index.html");
const inject =
  '<script>window.FLORA_BUILD = ' + JSON.stringify(build) + ';</script>\n' +
  '<script src="native.js"></script>\n';
html = html.slice(0, firstScript) + inject + html.slice(firstScript);

if (/https?:\/\/fonts\.(googleapis|gstatic)\.com/.test(html)) fail('a Google Fonts link is still in the page');

if (existsSync(out)) rmSync(out, { recursive: true, force: true });
mkdirSync(out, { recursive: true });
writeFileSync(join(out, 'index.html'), html);
cpSync(join(extra, 'native.js'), join(out, 'native.js'));
cpSync(join(extra, 'fonts'), join(out, 'fonts'), { recursive: true });
console.log('build-app-web: wrote ' + out + ' (version ' + build.version + ', privacy ' + build.privacyPolicyUrl + ')');
