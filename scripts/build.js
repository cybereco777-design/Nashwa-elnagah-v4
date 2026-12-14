// يجهّز الأصوات ثم ينسخ الواجهة الجاهزة إلى dist
const fs = require('fs'), path = require('path'), cp = require('child_process');
cp.execSync('node ' + JSON.stringify(path.join(__dirname, 'prepare-sounds.js')), { stdio: 'inherit' });
const src = path.join(__dirname, '..', 'www'), out = path.join(__dirname, '..', 'dist');
fs.rmSync(out, { recursive: true, force: true });
fs.cpSync(src, out, { recursive: true });
console.log('dist ready:', fs.readdirSync(out).join(', '));
