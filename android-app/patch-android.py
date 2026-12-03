#!/usr/bin/env python3
"""Налаштовує згенерований Capacitor-проєкт android/: ландшафт, дозволи, плагін, іконки, заставка.
Запускається з папки android-app після `npx cap add android`."""
import glob, os, re, shutil

A = 'android'
PKG_DIR = os.path.join(A, 'app', 'src', 'main', 'java', 'com', 'novavisuals', 'mobile')
MAN = os.path.join(A, 'app', 'src', 'main', 'AndroidManifest.xml')
RES = os.path.join(A, 'app', 'src', 'main', 'res')

# 1) Java: головна активність і плагін
os.makedirs(PKG_DIR, exist_ok=True)
for f in ('MainActivity.java', 'NovaPlatformPlugin.java'):
    shutil.copy(os.path.join('native', f), os.path.join(PKG_DIR, f))

# 2) маніфест: ландшафт, дозволи на файли, видимість Java-лаунчерів
s = open(MAN, encoding='utf8').read()
assert '<activity' in s and '<application' in s, 'Незвичний AndroidManifest.xml'
s = s.replace('<activity', '<activity android:screenOrientation="sensorLandscape"', 1)
s = s.replace('<application', '<application android:requestLegacyExternalStorage="true" android:usesCleartextTraffic="true"', 1)
extra = '''
    <uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" />
    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" android:maxSdkVersion="32" />
    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" android:maxSdkVersion="32" />
    <queries>
        <package android:name="net.kdt.pojavlaunch" />
        <package android:name="net.kdt.pojavlaunch.debug" />
        <package android:name="org.angelauramc.amethyst" />
        <package android:name="com.movtery.zalithlauncher" />
        <package android:name="com.movtery.pojavzh" />
        <package android:name="com.tungsten.fcl" />
    </queries>
'''
s = s.replace('</manifest>', extra + '</manifest>', 1)
open(MAN, 'w', encoding='utf8').write(s)

# 3) іконки (поверх стандартних)
if os.path.isdir('res'):
    for src in glob.glob('res/**/*', recursive=True):
        if os.path.isfile(src):
            dst = os.path.join(RES, os.path.relpath(src, 'res'))
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            shutil.copy(src, dst)

# 4) заставка: суцільний темний фон замість стандартної картинки
for p in glob.glob(os.path.join(RES, 'drawable*', 'splash.png')):
    os.remove(p)
os.makedirs(os.path.join(RES, 'drawable'), exist_ok=True)
shutil.copy(os.path.join('native', 'splash.xml'), os.path.join(RES, 'drawable', 'splash.xml'))

# 5) версія застосунку 1.0
g = os.path.join(A, 'app', 'build.gradle')
t = open(g, encoding='utf8').read()
t = re.sub(r'versionName\s+"[^"]*"', 'versionName "1.0"', t)
open(g, 'w', encoding='utf8').write(t)
print('Android-проєкт налаштовано')
