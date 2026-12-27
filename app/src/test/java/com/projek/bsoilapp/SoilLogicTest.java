package com.projek.bsoilapp;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.projek.bsoilapp.model.ActuatorState;
import com.projek.bsoilapp.model.DeviceStatus;
import com.projek.bsoilapp.model.MonitoringSettings;
import com.projek.bsoilapp.model.SoilCondition;

import org.junit.Test;

/**
 * Unit tests for the documented thresholds and timeout-based online rule.
 */
public final class SoilLogicTest {

    @Test
    public void classify_usesConfiguredThresholds() {
        assertEquals(SoilCondition.KERING, SoilCondition.classify(0, 50, 800));
        assertEquals(SoilCondition.KERING, SoilCondition.classify(50, 50, 800));
        assertEquals(SoilCondition.BASAH, SoilCondition.classify(51, 50, 800));
        assertEquals(SoilCondition.BASAH, SoilCondition.classify(799, 50, 800));
        assertEquals(SoilCondition.BANJIR, SoilCondition.classify(800, 50, 800));
        assertEquals(SoilCondition.BANJIR, SoilCondition.classify(1023, 50, 800));
        assertEquals(SoilCondition.TIDAK_DIKETAHUI, SoilCondition.classify(null, 50, 800));
    }

    @Test
    public void deviceStatus_offlineWhenTimestampStopsUpdating() {
        long now = 1_700_000_000_000L;
        long freshSeconds = now / 1000L - 10L;
        DeviceStatus fresh = new DeviceStatus("online", freshSeconds);
        assertTrue(fresh.isOnline(now));

        long oldSeconds = now / 1000L - 20L;
        DeviceStatus old = new DeviceStatus("online", oldSeconds);
        assertFalse(old.isOnline(now));
        assertTrue(old.isStale(now));

        DeviceStatus connectionOffline = new DeviceStatus("offline", freshSeconds);
        assertFalse(connectionOffline.isOnline(now));
    }

    @Test
    public void deviceStatus_neverReportedIsOffline() {
        DeviceStatus empty = DeviceStatus.empty();
        assertFalse(empty.isOnline(System.currentTimeMillis()));
        assertTrue(empty.getUpdatedAtEpochSeconds() == 0L);
    }

    @Test
    public void firebaseFlags_fallbackToConditionString() {
        assertEquals(SoilCondition.KERING,
                SoilCondition.fromFirebase("Kering", null, null, null));
        assertEquals(SoilCondition.BASAH,
                SoilCondition.fromFirebase("Basah", null, null, null));
        assertEquals(SoilCondition.BANJIR,
                SoilCondition.fromFirebase("Banjir", null, null, null));
        assertEquals(SoilCondition.BASAH,
                SoilCondition.fromFirebase(null, false, true, false));
        assertEquals(SoilCondition.TIDAK_DIKETAHUI,
                SoilCondition.fromFirebase("", false, false, false));
    }

    @Test
    public void monitoringSettings_normalizesModeAndTracksManualCommand() {
        assertEquals(MonitoringSettings.MODE_OTOMATIS,
                MonitoringSettings.normalizeMode(" Otomatis "));
        assertEquals(MonitoringSettings.MODE_MANUAL,
                MonitoringSettings.normalizeMode("MANUAL"));
        assertNull(MonitoringSettings.normalizeMode("lainnya"));
        assertNull(MonitoringSettings.normalizeMode(null));

        MonitoringSettings manual =
                new MonitoringSettings(true, 50, 800, "manual", true);
        assertTrue(manual.isModeKnown());
        assertTrue(manual.isManualMode());
        assertFalse(manual.isOtomatisMode());
        assertTrue(manual.isPompaManualKnown());
        assertTrue(manual.isPompaManual());

        MonitoringSettings empty = MonitoringSettings.empty();
        assertFalse(empty.isModeKnown());
        assertFalse(empty.isManualMode());
        assertFalse(empty.isPompaManualKnown());
        assertFalse(empty.isPompaManual());
    }

    @Test
    public void actuatorState_booleanMappingIsNotInverted() {
        ActuatorState on = new ActuatorState(true, false, false);
        assertTrue(on.hasPompa());
        assertTrue(on.isPompaOn());

        ActuatorState off = new ActuatorState(false, false, false);
        assertTrue(off.hasPompa());
        assertFalse(off.isPompaOn());
    }
}
