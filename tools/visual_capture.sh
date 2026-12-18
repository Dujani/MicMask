#!/bin/bash
# No. 31: captura diseños 1-30; en el emulador efímero de CI (nunca un teléfono real).
# Uso: visual_capture.sh <apk> <salida_dir>
set -u
APK="$1"; OUT="$2"; PKG=com.taocrypt.micmask
mkdir -p "$OUT"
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
  sleep 8
  for i in $(seq 1 20); do
    sleep 2
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
    if adb shell cat /sdcard/ui.xml 2>/dev/null | grep -qi "CAMBIAR\|APARIENCIA"; then break; fi
  done
  sleep 3
  adb shell screencap -p /sdcard/$1.png && adb pull /sdcard/$1.png "$OUT/$1.png" >/dev/null
  ls -l "$OUT/$1.png"
}
shot "calentamiento" 1 ""
for n in $(seq 1 30); do shot "$(printf 'diseno-%02d' "$n")" "$n" ""; done
shot "lista-disenos" 1 theme
shot "principal" 0 ""
adb shell wm size reset; adb shell wm density reset
ls -l "$OUT"
