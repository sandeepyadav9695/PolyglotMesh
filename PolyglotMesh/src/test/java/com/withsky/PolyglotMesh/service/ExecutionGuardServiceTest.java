package com.withsky.PolyglotMesh.service;
import com.withsky.PolyglotMesh.exception.ExecutionTimeoutException;
import com.withsky.PolyglotMesh.exception.RateLimitException;
import com.withsky.PolyglotMesh.monitoring.ExecutionMetrics;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExecutionGuardServiceTest {

    private ThreadPoolExecutor executor;
    private ExecutionMetrics metrics;
    private ExecutionGuardService service;

    @BeforeEach
    void setUp() {
        executor = new ThreadPoolExecutor(
                2,
                2,
                0L,
                TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>()
        );

        metrics = mock(ExecutionMetrics.class);
        service = new ExecutionGuardService(executor, metrics);
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
    }

    // POSITIVE TEST CASES

    @Test
    void execute_Success_Positive() {

        String result = service.execute(
                "client-1",
                () -> "Execution successful"
        );

        assertEquals("Execution successful", result);

        verify(metrics, times(1)).success();
        verify(metrics, never()).failure();
        verify(metrics, never()).timeout();
        verify(metrics, times(1)).recordDuration(anyLong());
    }

    @Test
    void execute_IntegerResult_Positive() {

        Integer result = service.execute(
                "client-2",
                () -> 100
        );

        assertEquals(100, result);

        verify(metrics).success();
    }

    @Test
    void execute_NullResult_Positive() {

        String result = service.execute(
                "client-3",
                () -> null
        );

        assertNull(result);

        verify(metrics).success();
    }

    @Test
    void execute_ExactlyTenRequests_Positive() {

        for (int i = 0; i < 10; i++) {
            String result = service.execute(
                    "client-4",
                    () -> "OK"
            );

            assertEquals("OK", result);
        }

        verify(metrics, times(10)).success();
        verify(metrics, never()).failure();
    }

    // NEGATIVE TEST CASES

    @Test
    void execute_NullClientId_Negative() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.execute(null, () -> "OK")
        );

        verifyNoInteractions(metrics);
    }

    @Test
    void execute_BlankClientId_Negative() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.execute(" ", () -> "OK")
        );

        verifyNoInteractions(metrics);
    }

    @Test
    void execute_NullTask_Negative() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.execute("client-5", null)
        );

        verifyNoInteractions(metrics);
    }

    @Test
    void execute_RateLimitExceeded_Negative() {

        for (int i = 0; i < 10; i++) {
            service.execute("client-6", () -> "OK");
        }

        assertThrows(
                RateLimitException.class,
                () -> service.execute("client-6", () -> "Blocked")
        );

        verify(metrics, times(10)).success();
        verify(metrics, times(1)).failure();
        verify(metrics, never()).timeout();
    }

    @Test
    void execute_TaskThrowsRuntimeException_Negative() {

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.execute(
                        "client-7",
                        () -> {
                            throw new IllegalStateException("Task failed");
                        }
                )
        );

        assertEquals("Task failed", exception.getMessage());

        verify(metrics).failure();
        verify(metrics, never()).success();
        verify(metrics, times(1)).recordDuration(anyLong());
    }

    @Test
    void execute_Timeout_Negative() {

        assertThrows(
                ExecutionTimeoutException.class,
                () -> service.execute(
                        "client-8",
                        () -> {
                            try {
                                Thread.sleep(5000);
                            } catch (InterruptedException ex) {
                                Thread.currentThread().interrupt();
                            }
                            return "Too late";
                        }
                )
        );

        verify(metrics).timeout();
        verify(metrics, never()).success();
        verify(metrics, times(1)).recordDuration(anyLong());
    }

    @Test
    void execute_DifferentClients_Positive() {

        String first = service.execute(
                "client-A",
                () -> "First"
        );

        String second = service.execute(
                "client-B",
                () -> "Second"
        );

        assertEquals("First", first);
        assertEquals("Second", second);

        verify(metrics, times(2)).success();
    }
}
