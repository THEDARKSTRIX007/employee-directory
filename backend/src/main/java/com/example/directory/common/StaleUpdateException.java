package com.example.directory.common;

/**
 * The client edited an older copy of the record: someone else saved changes after it was
 * loaded. Maps to 409 Conflict with code STALE_VERSION.
 */
public class StaleUpdateException extends RuntimeException {

    public StaleUpdateException() {
        super("This employee was changed by someone else after you opened it. "
                + "Load the latest details and make your changes again.");
    }
}
