import re, sys
p = "android/app/src/main/AndroidManifest.xml"
s = open(p, encoding="utf-8").read()
perms = [
    "android.permission.INTERNET",
    "android.permission.ACCESS_COARSE_LOCATION",
    "android.permission.ACCESS_FINE_LOCATION",
    "android.permission.POST_NOTIFICATIONS",
    "android.permission.SCHEDULE_EXACT_ALARM",
    "android.permission.USE_EXACT_ALARM",
    "android.permission.VIBRATE",
    "android.permission.USE_FULL_SCREEN_INTENT",
    "android.permission.FOREGROUND_SERVICE",
    "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK",
    "android.permission.WAKE_LOCK",
    "android.permission.RECEIVE_BOOT_COMPLETED",
]
add = ""
for perm in perms:
    if perm not in s:
        add += '    <uses-permission android:name="%s" />\n' % perm
if add:
    s = s.replace("<application", add + "\n    <application", 1)
    open(p, "w", encoding="utf-8").write(s)
if "Alarm$Ring" not in s:
    s = s.replace("</application>", """    <service android:name=".Alarm$Ring" android:exported="false" android:foregroundServiceType="mediaPlayback" />
        <activity android:name=".Alarm$Screen" android:exported="false" android:showWhenLocked="true" android:turnScreenOn="true" android:excludeFromRecents="true" android:theme="@android:style/Theme.Black.NoTitleBar.Fullscreen" />
        <receiver android:name=".Alarm$Receiver" android:exported="false">
            <intent-filter><action android:name="android.intent.action.BOOT_COMPLETED" /></intent-filter>
        </receiver>
    </application>""")
    open(p, "w", encoding="utf-8").write(s)
print("manifest patched" if add else "manifest already has all permissions")
