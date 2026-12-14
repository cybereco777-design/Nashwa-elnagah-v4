// يجهّز الأصوات: ينسخها إلى www/sounds (للمعاينة) ويكتب www/sounds.json،
// ومع --android ينسخها إلى res/raw (لتُستخدم كصوت قنوات الإشعارات).
const fs = require('fs'), path = require('path');
const root = path.join(__dirname, '..');
const src = path.join(root, 'sounds'), www = path.join(root, 'www');
const wwwSounds = path.join(www, 'sounds');
let labels = {};
try { labels = JSON.parse(fs.readFileSync(path.join(src, 'labels.json'), 'utf8')); } catch (e) {}
const exts = ['.wav', '.mp3', '.ogg'];
fs.rmSync(wwwSounds, { recursive: true, force: true });
fs.mkdirSync(wwwSounds, { recursive: true });
const list = [], used = new Set();
for (const f of fs.readdirSync(src).sort()) {
  const ext = path.extname(f).toLowerCase();
  if (!exts.includes(ext)) continue;
  const base = path.basename(f, path.extname(f));
  let key = base.toLowerCase().replace(/[^a-z0-9_]/g, '_').replace(/^_+|_+$/g, '') || 'sound';
  if (/^[0-9]/.test(key)) key = 's_' + key;
  while (used.has(key)) key += '_x';
  used.add(key);
  const file = key + ext;
  fs.copyFileSync(path.join(src, f), path.join(wwwSounds, file));
  const meta = labels[base] || labels[key] || {};
  const cat = meta.cat || (key.startsWith('adhan') ? 'adhan' : key.startsWith('alarm') ? 'alarm' : 'tone');
  list.push({ key, file, label: meta.label || key.replace(/_/g, ' '), cat });
}
fs.writeFileSync(path.join(www, 'sounds.json'), JSON.stringify(list, null, 1));
if (process.argv.includes('--android')) {
  const raw = path.join(root, 'android/app/src/main/res/raw');
  fs.mkdirSync(raw, { recursive: true });
  for (const s of list) fs.copyFileSync(path.join(wwwSounds, s.file), path.join(raw, s.file));
}
console.log('sounds:', list.map(s => s.key + '(' + s.cat + ')').join(', '));
