package io.dataforstartups.sdk;

import java.time.Duration;

/**
 * Sleep strategy used between retry attempts.
 */
@FunctionalInterface
public interface Sleeper {
    void sleep(Duration duration) throws InterruptedException;
}
