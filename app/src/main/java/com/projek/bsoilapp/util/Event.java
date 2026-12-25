package com.projek.bsoilapp.util;

/**
 * One-shot event wrapper for LiveData messages that must not replay on rotation.
 */
public final class Event<T> {

    private final T content;
    private boolean handled;

    public Event(T content) {
        this.content = content;
    }

    public synchronized T getIfNotHandled() {
        if (handled) {
            return null;
        }
        handled = true;
        return content;
    }
}
