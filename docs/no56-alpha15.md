# No. 56 — Base oficial alpha.15

Merge de upstream 4c0970b (alpha.15, vc207 oficial) sobre No. 55; fork es.56/vc261, sin tomar versión/CHANGELOG/patrocinadores oficiales, README/main intactos.

- Snapdragon: PCM retenido en inyección (PcmWrite) y escucha (MonitorOutput), conservando anti-feedback del fork.
- Volumen de escucha 0–100 % y volumen de sonidos 1 % con entrada directa (NumberInput).
- Espera de llamada: máximo de condiciones, objetivo que grabó hace poco espera 8 s (CallWait).
- Silencio: aviso solo con silencio del sistema o 8 s de ceros con objetivo grabando (MicZeroHint).
- MeanVC2 agudos LavaSR/NovaSR (Bwe*): apagado por defecto, motor/precisión, modelo descargable, A/B en escucha; protocolo tune añade bwe tras perf/quality del fork.
- Confirmaciones al borrar FCPE, NPU y modelos de agudos; restaurar por defecto lista lo personalizado y apaga agudos.
- Claves nuevas traducidas al español; pendiente comprobación RedMagic (Snapdragon, agudos con modelo real, llamada).
