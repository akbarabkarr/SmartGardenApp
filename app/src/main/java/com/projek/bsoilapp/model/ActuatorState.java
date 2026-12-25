package com.projek.bsoilapp.model;

/**
 * State of the pump and the two indicator LEDs controlled by the ESP8266.
 * A null value means the node has not been received yet.
 */
public final class ActuatorState {

    private final Boolean pompa;
    private final Boolean ledKering;
    private final Boolean ledBasah;

    public ActuatorState(Boolean pompa, Boolean ledKering, Boolean ledBasah) {
        this.pompa = pompa;
        this.ledKering = ledKering;
        this.ledBasah = ledBasah;
    }

    public boolean hasPompa() {
        return pompa != null;
    }

    public boolean isPompaOn() {
        return Boolean.TRUE.equals(pompa);
    }

    public boolean hasLedKering() {
        return ledKering != null;
    }

    public boolean isLedKeringOn() {
        return Boolean.TRUE.equals(ledKering);
    }

    public boolean hasLedBasah() {
        return ledBasah != null;
    }

    public boolean isLedBasahOn() {
        return Boolean.TRUE.equals(ledBasah);
    }

    public static ActuatorState empty() {
        return new ActuatorState(null, null, null);
    }
}
