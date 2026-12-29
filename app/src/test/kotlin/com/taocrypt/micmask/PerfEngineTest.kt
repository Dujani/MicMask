package com.taocrypt.micmask

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fase 21: selector CPU/GPU/NPU, benchmark p95, opciones y parseo de métricas (lógica pura). */
class PerfEngineTest {
    private fun r(kind: EngineKind, vararg ms: Long) = BenchResult(kind, ms.toList())

    @Test fun percentileAndStability() {
        val b = r(EngineKind.GPU, 10, 11, 12, 13, 30)
        assertEquals(12L, b.p50)
        assertEquals(30L, b.p95)
        assertEquals(30L, b.max)
        assertFalse(b.stable) // p95 se dispara sobre la mediana
        assertTrue(r(EngineKind.GPU, 10, 11, 12, 12, 13).stable)
        assertFalse(r(EngineKind.GPU, 10, 11).stable) // menos de 3 muestras
        assertFalse(BenchResult.failed(EngineKind.GPU, "x").ok)
        assertEquals(-1L, BenchResult(EngineKind.ORT, emptyList()).p95)
    }

    @Test fun computeModePacking() {
        for (m in ComputeMode.entries) {
            // No.64: 32=AstraF0 y 64=HuBERT sin fusión deben sobrevivir al
            // empaquetado del modo (antes el modo ocupaba 32/64 y los pisaba)
            val packed = ComputeMode.pack(2 or 4 or 8 or 16 or 32 or 64, m)
            assertEquals(m, ComputeMode.unpack(packed))
            assertEquals(2, packed and 3)
            assertTrue(packed and 4 != 0 && packed and 8 != 0 && packed and 16 != 0)
            assertTrue(packed and 32 != 0 && packed and 64 != 0)
            assertEquals(LiveRvc.F0_ASTRA, LiveRvc.f0KindOf(packed))
            assertTrue(packed and LiveRvc.HUB_NOFUSE_FLAG != 0)
        }
        assertEquals(ComputeMode.AUTO, ComputeMode.of(99))
    }

    @Test fun candidateKinds() {
        // AUTO + vocoder automático: NEON + NPU + GPU si hay librerías
        assertEquals(
            listOf(EngineKind.NEON, EngineKind.NPU, EngineKind.GPU),
            EngineSelector.candidateKinds(ComputeMode.AUTO, 0, gpuLib = true, npuLib = true, neonOk = true),
        )
        // AUTO sin librería GPU: no se finge candidato GPU
        assertEquals(
            listOf(EngineKind.NEON, EngineKind.NPU),
            EngineSelector.candidateKinds(ComputeMode.AUTO, 0, gpuLib = false, npuLib = true, neonOk = true),
        )
        // AUTO respeta vocoder ORT fijo
        assertTrue(EngineSelector.candidateKinds(ComputeMode.AUTO, 1, true, true, true).isEmpty())
        // CPU forzado: solo NEON (ORT implícito)
        assertEquals(listOf(EngineKind.NEON), EngineSelector.candidateKinds(ComputeMode.CPU, 0, true, true, true))
        assertTrue(EngineSelector.candidateKinds(ComputeMode.CPU, 0, true, true, false).isEmpty())
        // GPU forzado sin librería: solo fallback NEON
        assertEquals(listOf(EngineKind.NEON), EngineSelector.candidateKinds(ComputeMode.GPU, 0, gpuLib = false, npuLib = true, neonOk = true))
        assertEquals(
            listOf(EngineKind.GPU, EngineKind.NEON),
            EngineSelector.candidateKinds(ComputeMode.GPU, 0, gpuLib = true, npuLib = true, neonOk = true),
        )
        assertEquals(
            listOf(EngineKind.NPU, EngineKind.NEON),
            EngineSelector.candidateKinds(ComputeMode.NPU, 0, gpuLib = true, npuLib = true, neonOk = true),
        )
    }

    @Test fun featureEngineChoice() {
        assertNull(EngineSelector.featureEngine(ComputeMode.CPU, true, true, true))
        assertEquals(EngineKind.GPU, EngineSelector.featureEngine(ComputeMode.GPU, false, true, true))
        assertNull(EngineSelector.featureEngine(ComputeMode.GPU, false, false, true))
        assertEquals(EngineKind.NPU, EngineSelector.featureEngine(ComputeMode.NPU, false, true, true))
        assertEquals(EngineKind.NPU, EngineSelector.featureEngine(ComputeMode.AUTO, true, true, true))
        assertNull(EngineSelector.featureEngine(ComputeMode.AUTO, false, true, true))
    }

    @Test fun autoPicksFastestStable() {
        val sel = EngineSelector.select(
            ComputeMode.AUTO,
            listOf(
                r(EngineKind.ORT, 90, 92, 95), r(EngineKind.NEON, 60, 61, 62),
                r(EngineKind.GPU, 40, 41, 42), r(EngineKind.NPU, 35, 36, 90),
            ),
            blockMs = 300,
        )
        // NPU tiene p95 inestable (90); gana GPU estable
        assertEquals(EngineKind.GPU, sel.engine)
        assertEquals(42L, sel.p95Ms)
        assertFalse(sel.fellBack)
    }

    @Test fun autoAvoidsHeat() {
        val results = listOf(r(EngineKind.NEON, 50, 51, 52), r(EngineKind.GPU, 45, 46, 47))
        val cool = EngineSelector.select(ComputeMode.AUTO, results, 300, HeatState(batteryTempC = 33f))
        assertEquals(EngineKind.GPU, cool.engine)
        val hot = EngineSelector.select(ComputeMode.AUTO, results, 300, HeatState(batteryTempC = 44f))
        assertEquals(EngineKind.NEON, hot.engine)
        assertEquals(SelectReason.AUTO_HEAT_AVOID, hot.reason)
    }

    @Test fun forcedGpuFallbacksAreHonest() {
        val cpu = listOf(r(EngineKind.ORT, 90, 90, 90), r(EngineKind.NEON, 60, 61, 62))
        // Sin candidato GPU (librería no descargada)
        var sel = EngineSelector.select(ComputeMode.GPU, cpu, 300)
        assertEquals(EngineKind.NEON, sel.engine)
        assertEquals(SelectReason.FALLBACK_MISSING, sel.reason)
        assertTrue(sel.fellBack)
        // GPU con error
        sel = EngineSelector.select(ComputeMode.GPU, cpu + BenchResult.failed(EngineKind.GPU, "sin lib"), 300)
        assertEquals(SelectReason.FALLBACK_ERROR, sel.reason)
        // GPU inestable
        sel = EngineSelector.select(ComputeMode.GPU, cpu + r(EngineKind.GPU, 30, 31, 120), 300)
        assertEquals(SelectReason.FALLBACK_UNSTABLE, sel.reason)
        assertEquals(EngineKind.NEON, sel.engine)
        // GPU bien: se usa GPU
        sel = EngineSelector.select(ComputeMode.GPU, cpu + r(EngineKind.GPU, 40, 41, 42), 300)
        assertEquals(EngineKind.GPU, sel.engine)
        assertEquals(SelectReason.FORCED_OK, sel.reason)
        // GPU no cabe en el bloque y CPU sí
        sel = EngineSelector.select(ComputeMode.GPU, cpu + r(EngineKind.GPU, 320, 321, 322), 300)
        assertEquals(EngineKind.NEON, sel.engine)
        assertEquals(SelectReason.FALLBACK_SLOW, sel.reason)
    }

    @Test fun forcedCpuAndNpu() {
        val all = listOf(
            r(EngineKind.ORT, 90, 90, 90), r(EngineKind.NEON, 60, 61, 62),
            r(EngineKind.GPU, 40, 41, 42), r(EngineKind.NPU, 35, 36, 37),
        )
        assertEquals(EngineKind.NEON, EngineSelector.select(ComputeMode.CPU, all, 300).engine)
        assertEquals(EngineKind.NPU, EngineSelector.select(ComputeMode.NPU, all, 300).engine)
        val noNeon = EngineSelector.select(ComputeMode.CPU, listOf(r(EngineKind.ORT, 90, 90, 90)), 300)
        assertEquals(EngineKind.ORT, noNeon.engine)
        assertEquals(SelectReason.CPU_ORT_ONLY, noNeon.reason)
        assertNull(EngineSelector.select(ComputeMode.AUTO, emptyList(), 300).engine)
    }

    @Test fun modelBenchStoreRoundTrip() {
        val results = listOf(r(EngineKind.GPU, 40, 41, 42), r(EngineKind.NEON, 60, 61, 62), BenchResult.failed(EngineKind.NPU, "x"))
        val enc = ModelBenchStore.encode(results)
        assertEquals("GPU:40,41,42;NEON:60,61,62", enc)
        val dec = ModelBenchStore.decode(enc)
        assertEquals(2, dec.size)
        assertEquals(42L, dec[0].p95)
        assertTrue(ModelBenchStore.decode(null).isEmpty())
        assertTrue(ModelBenchStore.decode("basura;;GPU:").isEmpty())
    }

    @Test fun latencyOptionsCatalogAndGuard() {
        // Todas las opciones pedidas están visibles con descripción/ganancia/coste
        val ids = LatencyOptions.ALL.map { it.id }.toSet()
        for (id in listOf(
            "prime_jitter", "hop_short", "parallel_feat", "crossfade_short", "decouple_io", "buffers_log",
            "index_pool", "tts_sentence", "engine_cache", "direct_16k", "vad_overlap", "short_model",
            "hubert_incremental", "int8", "no_extras", "aaudio", "server_gpu",
        )) assertTrue(id, id in ids)
        for (o in LatencyOptions.ALL) {
            assertTrue(o.titleKey.isNotEmpty() && o.descKey.isNotEmpty() && o.gainKey.isNotEmpty() && o.costKey.isNotEmpty())
            if (o.availability != Availability.REAL) assertTrue(o.id, o.noteKey.isNotEmpty())
        }
        // No disponible nunca se finge activa, ni en Manual
        val xf = LatencyOptions.byId("crossfade_short")!!
        assertEquals(LatencyOptions.Effective.UNAVAILABLE, LatencyOptions.effective(xf, OptionMode.MANUAL, QualityGuard.MANUAL))
        // Protección de calidad: riesgo en Automático bloqueado; Manual del usuario lo fuerza
        val hop = LatencyOptions.byId("hop_short")!!
        assertEquals(LatencyOptions.Effective.BLOCKED_QUALITY, LatencyOptions.effective(hop, OptionMode.AUTO, QualityGuard.AUTO))
        assertEquals(LatencyOptions.Effective.ON, LatencyOptions.effective(hop, OptionMode.MANUAL, QualityGuard.AUTO))
        assertEquals(LatencyOptions.Effective.ON, LatencyOptions.effective(hop, OptionMode.AUTO, QualityGuard.MANUAL))
        assertEquals(LatencyOptions.Effective.OFF, LatencyOptions.effective(hop, OptionMode.OFF, QualityGuard.MANUAL))
        // Sin riesgo: Automático activa
        val par = LatencyOptions.byId("parallel_feat")!!
        assertEquals(LatencyOptions.Effective.ON, LatencyOptions.effective(par, OptionMode.AUTO, QualityGuard.AUTO))
    }

    @Test fun latencyOptionsPacking() {
        val modes = mapOf("parallel_feat" to OptionMode.OFF, "hop_short" to OptionMode.MANUAL)
        val packed = LatencyOptions.pack(modes)
        val back = LatencyOptions.unpack(packed)
        assertEquals(OptionMode.OFF, back["parallel_feat"])
        assertEquals(OptionMode.MANUAL, back["hop_short"])
        assertEquals(OptionMode.AUTO, back["prime_jitter"])
        assertFalse(LatencyOptions.isOn("parallel_feat", packed, QualityGuard.AUTO))
        assertTrue(LatencyOptions.isOn("prime_jitter", packed, QualityGuard.AUTO))
        assertFalse(LatencyOptions.isOn("crossfade_short", packed, QualityGuard.MANUAL))
    }

    @Test fun stageLatencyParse() {
        val s = StageLatency.parse("blk:300;feat:45;syn:60;lag:20;fp95:55;sp95:70;lp95:30;eng:GPU;hub:NPU")
        assertEquals(300L, s.blockMs)
        assertEquals(45L, s.featMs)
        assertEquals(70L, s.synP95)
        assertEquals("GPU", s.engine)
        assertEquals("NPU", s.featureEngine)
        val empty = StageLatency.parse("")
        assertEquals(-1L, empty.blockMs)
        assertEquals("", empty.engine)
    }

    @Test fun metricsParse() {
        val a = MetricsParse.procStat("cpu  100 0 100 800 0 0 0 0 0 0")
        val b = MetricsParse.procStat("cpu  200 0 200 1400 0 0 0 0 0 0")
        assertEquals(1000L to 800L, a)
        // total +800, idle +600 -> busy 25%
        assertEquals(25f, MetricsParse.cpuPct(a, b)!!, 0.01f)
        assertNull(MetricsParse.procStat("cpu0 1 2 3 4"))
        assertNull(MetricsParse.procStat(null))
        assertNull(MetricsParse.cpuPct(a, a))
        assertEquals(12f, MetricsParse.kgslBusy("12 %")!!, 0.01f)
        assertEquals(12f, MetricsParse.kgslBusy("12")!!, 0.01f)
        assertNull(MetricsParse.kgslBusy("no expuesto"))
        assertNull(MetricsParse.kgslBusy("150"))
        assertEquals(50f, MetricsParse.devfreqPct(500, 1000)!!, 0.01f)
        assertNull(MetricsParse.devfreqPct(null, 1000))
        assertNull(MetricsParse.devfreqPct(500, 0))
        assertEquals(45f, MetricsParse.thermalZoneC("45000")!!, 0.01f)
        assertEquals(45f, MetricsParse.thermalZoneC("45")!!, 0.01f)
        assertNull(MetricsParse.thermalZoneC("999999"))
    }

    @Test fun metricHistoryRing() {
        val h = MetricHistory<Int>(3)
        for (i in 1..5) h.add(i)
        assertEquals(listOf(3, 4, 5), h.snapshot())
        h.clear()
        assertEquals(0, h.size)
    }

    @Test fun heatState() {
        assertFalse(HeatState().hot)
        assertFalse(HeatState(batteryTempC = 38f).warm)
        assertTrue(HeatState(batteryTempC = 40f).warm)
        assertTrue(HeatState(thermalHeadroom = 0.96f).hot)
    }
}
