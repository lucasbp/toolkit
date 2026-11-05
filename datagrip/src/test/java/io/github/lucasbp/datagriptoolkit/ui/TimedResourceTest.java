package io.github.lucasbp.datagriptoolkit.ui;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TimedResourceTest {
    @Test void timeoutCancelsOpeningAndClosesALateConnection() throws Exception {
        var release = new CountDownLatch(1);
        var closed = new CountDownLatch(1);
        var canceled = new AtomicInteger();
        try (var pool = Executors.newFixedThreadPool(2)) {
            try {
                assertThrows(TimeoutException.class, () -> TimedResource.open(() -> {
                    if (!release.await(3, TimeUnit.SECONDS)) throw new IllegalStateException("Test wait expired");
                    return (AutoCloseable) closed::countDown;
                }, canceled::incrementAndGet, pool, 30, TimeUnit.MILLISECONDS));
                assertEquals(1, canceled.get());
                assertEquals(1, closed.getCount());
            } finally { release.countDown(); }
            assertTrue(closed.await(2, TimeUnit.SECONDS));
        }
    }

    @Test void successfulConnectionIsNotCanceledOrClosedUntilItsOwnerClosesIt() throws Exception {
        var closed = new AtomicInteger();
        var canceled = new AtomicInteger();
        try (var pool = Executors.newFixedThreadPool(1)) {
            var connection = TimedResource.open(() -> (AutoCloseable) closed::incrementAndGet, canceled::incrementAndGet, pool, 2, TimeUnit.SECONDS);
            assertEquals(0, closed.get());
            assertEquals(0, canceled.get());
            connection.close();
            assertEquals(1, closed.get());
            assertThrows(java.sql.SQLException.class, () -> TimedResource.open(() -> { throw new java.sql.SQLException("Denied"); }, canceled::incrementAndGet, pool, 2, TimeUnit.SECONDS));
        }
    }

    @Test void timeoutErrorIsActionableWithoutLeakingDriverMessages() {
        assertTrue(OperationErrors.message(new ExecutionException(new java.sql.SQLTimeoutException("sensitive", "08001")), "fallback").contains("VPN"));
        assertFalse(OperationErrors.message(new java.sql.SQLTimeoutException("sensitive", "08001"), "fallback").contains("sensitive"));
        assertEquals("fallback", OperationErrors.message(new java.sql.SQLException("sensitive"), "fallback"));
    }
}
