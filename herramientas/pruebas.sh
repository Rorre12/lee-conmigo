#!/usr/bin/env bash
# Todas las pruebas sin internet: las de reglas en la PC y las de Android con adb (emulador o teléfono conectado).
cd "$(dirname "$0")/.." && export JAVA_HOME="C:/Program Files/Android/Android Studio/jbr"; A="$LOCALAPPDATA/Android/Sdk/platform-tools/adb"
./gradlew --offline testDebugUnitTest assembleDebug assembleDebugAndroidTest --continue --console=plain 2>&1 | grep -E "^e:|^w:|FAILED|Error|BUILD|What went|^> |Could not" | grep -v "^> Task [^ ]*$\|UP-TO\|NO-SO\|FROM-C" | head -40
python - <<'P'
import glob,xml.etree.ElementTree as E
t=f=0
for p in glob.glob('app/build/test-results/testDebugUnitTest/*.xml'):
    r=E.parse(p).getroot(); t+=int(r.get('tests')); f+=int(r.get('failures'))+int(r.get('errors')); print(r.get('name').split('.')[-1],r.get('tests'))
    for c in r.iter('testcase'):
        for x in c.findall('failure'): print('  FALLA',c.get('name'),x.get('message'))
print('EN LA PC:',t,'pruebas,',f,'fallan')
P
$A install -r -t app/build/outputs/apk/debug/app-debug.apk >/dev/null && $A install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk >/dev/null && $A shell am instrument -w com.leeconmigo.app.test/androidx.test.runner.AndroidJUnitRunner
