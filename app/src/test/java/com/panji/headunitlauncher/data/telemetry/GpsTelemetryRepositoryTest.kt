package com.panji.headunitlauncher.data.telemetry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GpsTelemetryRepositoryTest {

    @Test
    fun `convertSpeed converts kmh and mph accurately`() {
        assertEquals(100, GpsTelemetryRepository.convertSpeed(100f, toMph = false))
        assertEquals(62, GpsTelemetryRepository.convertSpeed(100f, toMph = true))
        assertEquals(0, GpsTelemetryRepository.convertSpeed(-3f, toMph = false))
    }

    @Test
    fun `smoothSpeedKmh zeroes noise below 1 kmh and smooths moving speed`() {
        assertEquals(0f, GpsTelemetryRepository.smoothSpeedKmh(40f, 0.8f), 0.001f)
        val smoothed = GpsTelemetryRepository.smoothSpeedKmh(50f, 60f)
        assertEquals(56.5f, smoothed, 0.01f)
    }

    @Test
    fun `bearingToCardinal maps all 8 compass directions`() {
        assertEquals("N", GpsTelemetryRepository.bearingToCardinal(0f))
        assertEquals("N", GpsTelemetryRepository.bearingToCardinal(355f))
        assertEquals("NE", GpsTelemetryRepository.bearingToCardinal(45f))
        assertEquals("E", GpsTelemetryRepository.bearingToCardinal(90f))
        assertEquals("SE", GpsTelemetryRepository.bearingToCardinal(135f))
        assertEquals("S", GpsTelemetryRepository.bearingToCardinal(180f))
        assertEquals("SW", GpsTelemetryRepository.bearingToCardinal(225f))
        assertEquals("W", GpsTelemetryRepository.bearingToCardinal(270f))
        assertEquals("NW", GpsTelemetryRepository.bearingToCardinal(315f))
    }

    @Test
    fun `shouldAccumulateDistance filters stationary drift and poor accuracy`() {
        assertFalse(GpsTelemetryRepository.shouldAccumulateDistance(speedKmh = 0.5f, accuracyMeters = 5f))
        assertFalse(GpsTelemetryRepository.shouldAccumulateDistance(speedKmh = 40f, accuracyMeters = 45f))
        assertTrue(GpsTelemetryRepository.shouldAccumulateDistance(speedKmh = 25f, accuracyMeters = 10f))
        assertTrue(GpsTelemetryRepository.shouldAccumulateDistance(speedKmh = 25f, accuracyMeters = null))
    }

    @Test
    fun `formatTripDistance and formatDuration produce readable strings`() {
        assertEquals("12.5 km", GpsTelemetryRepository.formatTripDistance(12500f, useMiles = false))
        assertEquals("1.0 mi", GpsTelemetryRepository.formatTripDistance(1609.344f, useMiles = true))
        assertEquals("05m", GpsTelemetryRepository.formatDuration(300L))
        assertEquals("1h 05m", GpsTelemetryRepository.formatDuration(3900L))
    }

    @Test
    fun `applySpeedOffset keeps stationary speed at zero and clamps negative result`() {
        assertEquals(0f, GpsTelemetryRepository.applySpeedOffset(0.5f, offsetKmh = 5), 0.001f)
        assertEquals(0f, GpsTelemetryRepository.applySpeedOffset(4f, offsetKmh = -10), 0.001f)
        assertEquals(65f, GpsTelemetryRepository.applySpeedOffset(60f, offsetKmh = 5), 0.001f)
        assertEquals(57f, GpsTelemetryRepository.applySpeedOffset(60f, offsetKmh = -3), 0.001f)
    }

    @Test
    fun `isFixStale flags LOCKED fix older than timeout`() {
        assertFalse(GpsTelemetryRepository.isFixStale(GpsStatus.SEARCHING, 1_000L, 10_000L))
        assertFalse(GpsTelemetryRepository.isFixStale(GpsStatus.LOCKED, 0L, 10_000L))
        assertFalse(GpsTelemetryRepository.isFixStale(GpsStatus.LOCKED, 5_000L, 10_000L))
        assertTrue(GpsTelemetryRepository.isFixStale(GpsStatus.LOCKED, 1_000L, 8_000L))
    }

    @Test
    fun `computeMovingAvgSpeedKmh computes speed from moving time with fallback`() {
        assertEquals(0f, GpsTelemetryRepository.computeMovingAvgSpeedKmh(0f, 100L, 100L), 0.01f)
        // 10 km in 600s (10 min) = 60 km/h
        assertEquals(60f, GpsTelemetryRepository.computeMovingAvgSpeedKmh(10_000f, 600L, 900L), 0.1f)
        // Fallback to totalDurationSeconds when movingSeconds is 0
        assertEquals(40f, GpsTelemetryRepository.computeMovingAvgSpeedKmh(10_000f, 0L, 900L), 0.1f)
    }

    @Test
    fun `shouldAutoResetTripA triggers after 4h gap`() {
        val now = 1_700_000_000_000L
        assertFalse(GpsTelemetryRepository.shouldAutoResetTripA(0L, now, 5000f))
        assertFalse(GpsTelemetryRepository.shouldAutoResetTripA(now - 60_000L, now, 0f))
        assertFalse(GpsTelemetryRepository.shouldAutoResetTripA(now - 60_000L, now, 5000f))
        assertTrue(GpsTelemetryRepository.shouldAutoResetTripA(now - (5 * 60 * 60 * 1000L), now, 5000f))
    }
}
