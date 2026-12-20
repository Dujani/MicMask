#!/bin/bash
# No. 31: captura diseños 1-30; en el emulador efímero de CI (nunca un teléfono real).
# Uso: visual_capture.sh <apk> <salida_dir>
set -u
APK="$1"; OUT="$2"; PKG=com.taocrypt.micmask
mkdir -p "$OUT"
trap 'adb logcat -d > "$OUT/logcat-final.txt" 2>/dev/null || true' EXIT
adb install -r "$APK" || exit 1
# Misma resolución que las referencias 21-30 (1008x2240); densidad 420.
adb shell wm size 1008x2240
adb shell wm density 420
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true
adb shell pm grant $PKG android.permission.RECORD_AUDIO || true
# No. 33: el ANR de Pixel Launcher tapaba las capturas (diálogo + velo).
adb shell settings put global hide_error_dialogs 1 || true
adb shell pm disable com.google.android.apps.nexuslauncher || true
shot() { # nombre diseño pantalla
  adb shell am force-stop $PKG
  if [ -n "$3" ]; then
    adb shell am start -n $PKG/.MainActivity --ez visual_ci true --ei visual_design "$2" --es visual_screen "$3" >/dev/null
  else
    adb shell am start -n $PKG/.MainActivity --ez visual_ci true --ei visual_design "$2" >/dev/null
  fi
  # Esperar a que la interfaz real sustituya al splash (emulador lento):
  sleep 6
  for i in $(seq 1 10); do
    sleep 2
    timeout 12 adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
    if timeout 8 adb shell cat /sdcard/ui.xml 2>/dev/null | grep -qi "CAMBIAR\|APARIENCIA"; then break; fi
  done
  sleep 2
  if [ "$1" = "calentamiento" ]; then adb logcat -d -t 800 > "$OUT/logcat-calentamiento.txt" 2>/dev/null || true; fi
  adb shell screencap -p /sdcard/$1.png && adb pull /sdcard/$1.png "$OUT/$1.png" >/dev/null
  ls -l "$OUT/$1.png"
}
shot "calentamiento" 1 ""
adb shell pm clear $PKG >/dev/null || true
for n in $(seq 1 30); do shot "$(printf 'diseno-%02d' "$n")" "$n" ""; done
shot "lista-disenos" 1 theme
shot "otros-lista" 1 others
shot "apariencia-sin-futurista" 1 theme
shot "diseno-01-reinicio" 1 ""
# No. 45: panel FREELLMAPI en Online (emulador CI, datos reales sin claves)
adb shell am force-stop $PKG
adb shell am start -n $PKG/.MainActivity --ez visual_ci true --ei visual_design 1 --es visual_screen online >/dev/null
sleep 8
for i in $(seq 1 80); do
  timeout 12 adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
  if timeout 8 adb shell cat /sdcard/ui.xml 2>/dev/null | grep -qi "PANEL DE CONTROL\|Panel de control"; then break; fi
  adb shell input swipe 504 1900 504 300 250; sleep 1
done
adb shell screencap -p /sdcard/panel-freellmapi.png && adb pull /sdcard/panel-freellmapi.png "$OUT/panel-freellmapi.png" >/dev/null
ls -l "$OUT/panel-freellmapi.png"
# No. 48: las 4 pestañas tras repetidos visibles (diseño 0, emulador CI)
for t in 0 1 2 3; do
  adb shell am force-stop $PKG
  adb shell am start -n $PKG/.MainActivity --ez visual_ci true --ei visual_design 0 --ei visual_tab "$t" >/dev/null
  sleep 18
  adb shell screencap -p /sdcard/no48-pestana-$t.png && adb pull /sdcard/no48-pestana-$t.png "$OUT/no48-pestana-$t.png" >/dev/null
  ls -l "$OUT/no48-pestana-$t.png"
done
shot "no48-online" 0 online
shot "no48-tema" 0 theme
shot "principal" 0 ""
adb shell wm size reset; adb shell wm density reset
ls -l "$OUT"
adb logcat -d > "$OUT/logcat-final.txt" 2>/dev/null || true
