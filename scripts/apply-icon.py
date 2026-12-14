# يطبّق أيقونة واسم "نحو النجاح" على مشروع أندرويد بعد cap add android
import os, re, shutil
res = "android/app/src/main/res"
src = "resources/android"
for d in os.listdir(src):
    os.makedirs(os.path.join(res, d), exist_ok=True)
    for f in os.listdir(os.path.join(src, d)):
        shutil.copy(os.path.join(src, d, f), os.path.join(res, d, f))
adaptive = ('<?xml version="1.0" encoding="utf-8"?>\n'
            '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
            '    <background android:drawable="@color/ic_launcher_background"/>\n'
            '    <foreground android:drawable="@mipmap/ic_launcher_foreground"/>\n'
            '</adaptive-icon>\n')
os.makedirs(res + "/mipmap-anydpi-v26", exist_ok=True)
for n in ("ic_launcher.xml", "ic_launcher_round.xml"):
    open(res + "/mipmap-anydpi-v26/" + n, "w", encoding="utf-8").write(adaptive)
os.makedirs(res + "/values", exist_ok=True)
open(res + "/values/ic_launcher_background.xml", "w", encoding="utf-8").write(
    '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <color name="ic_launcher_background">#184E5A</color>\n</resources>\n')
sp = res + "/values/strings.xml"
if os.path.exists(sp):
    s = open(sp, encoding="utf-8").read()
    s = re.sub(r'(<string name="app_name">)[^<]*(</string>)', r'\1نحو النجاح\2', s)
    s = re.sub(r'(<string name="title_activity_main">)[^<]*(</string>)', r'\1نحو النجاح\2', s)
    open(sp, "w", encoding="utf-8").write(s)
print("icon + name applied")
