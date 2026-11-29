package com.withsky.PolyglotMesh.service;

import com.withsky.PolyglotMesh.dto.ExecutionResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class CExecutionServiceTest {

    private DockerProcessRunner dockerProcessRunner;
    private CExecutionService cExecutionService;

    @BeforeEach
    void setUp() {
        dockerProcessRunner = mock(DockerProcessRunner.class);

        cExecutionService = new CExecutionService(
                "gcc:13",
                10,
                dockerProcessRunner
        );
    }

    // =========================================================
    // POSITIVE TEST CASES
    // =========================================================

    @Test
    void executeCCode_Success_Positive() throws Exception {

        Process process = mock(Process.class);

        when(dockerProcessRunner.start(anyList(), any(Path.class)))
                .thenAnswer(invocation -> {
                    Path outputFile = invocation.getArgument(1);

                    Files.writeString(
                            outputFile,
                            "Hello from C\nAddition: 30\n"
                    );

                    return process;
                });

        when(process.waitFor(anyLong(), any(TimeUnit.class)))
                .thenReturn(true);

        when(process.exitValue()).thenReturn(0);

        ExecutionResponse response = cExecutionService.execute(
                """
                #include <stdio.h>

                int main() {
                    printf("Hello from C\\n");
                    printf("Addition: %d\\n", 10 + 20);
                    return 0;
                }
                """
        );

        assertNotNull(response);
        assertTrue(response.success());
        assertEquals("c", response.language());
        assertEquals("Hello from C\nAddition: 30\n", response.output());
        assertNull(response.error());

        verify(dockerProcessRunner).start(anyList(), any(Path.class));
        verify(process).exitValue();
    }

    @Test
    void executeCCode_EmptyOutput_Positive() throws Exception {

        Process process = mock(Process.class);

        when(dockerProcessRunner.start(anyList(), any(Path.class)))
                .thenReturn(process);

        when(process.waitFor(anyLong(), any(TimeUnit.class)))
                .thenReturn(true);

        when(process.exitValue()).thenReturn(0);

        ExecutionResponse response = cExecutionService.execute(
                """
                int main() {
                    return 0;
                }
                """
        );

        assertNotNull(response);
        assertTrue(response.success());
        assertEquals("c", response.language());
        assertEquals("", response.output());
        assertNull(response.error());

        verify(dockerProcessRunner).start(anyList(), any(Path.class));
    }

    // =========================================================
    // NEGATIVE TEST CASES
    // =========================================================

    @Test
    void executeCCode_CompilationFailure_Negative() throws Exception {

        Process process = mock(Process.class);

        when(dockerProcessRunner.start(anyList(), any(Path.class)))
                .thenAnswer(invocation -> {
                    Path outputFile = invocation.getArgument(1);

                    Files.writeString(
                            outputFile,
                            "main.c: error: expected ';' before '}'"
                    );

                    return process;
                });

        when(process.waitFor(anyLong(), any(TimeUnit.class)))
                .thenReturn(true);

        when(process.exitValue()).thenReturn(1);

        ExecutionResponse response = cExecutionService.execute(
                """
                #include <stdio.h>

                int main() {
                    printf("Hello")
                    return 0;
                }
                """
        );

        assertNotNull(response);
        assertFalse(response.success());
        assertEquals("c", response.language());
        assertTrue(response.output().contains("error"));
        assertEquals(response.output(), response.error());

        verify(dockerProcessRunner).start(anyList(), any(Path.class));
    }

    @Test
    void executeCCode_RuntimeFailure_Negative() throws Exception {

        Process process = mock(Process.class);

        when(dockerProcessRunner.start(anyList(), any(Path.class)))
                .thenAnswer(invocation -> {
                    Path outputFile = invocation.getArgument(1);

                    Files.writeString(
                            outputFile,
                            "Segmentation fault\n"
                    );

                    return process;
                });

        when(process.waitFor(anyLong(), any(TimeUnit.class)))
                .thenReturn(true);

        when(process.exitValue()).thenReturn(139);

        ExecutionResponse response = cExecutionService.execute(
                """
                #include <stdio.h>

                int main() {
                    printf("Runtime failure");
                    return 1;
                }
                """
        );

        assertNotNull(response);
        assertFalse(response.success());
        assertEquals("c", response.language());
        assertTrue(response.output().contains("Segmentation fault"));
        assertEquals(response.output(), response.error());

        verify(process).exitValue();
    }

    @Test
    void executeCCode_Timeout_Negative() throws Exception {

        Process process = mock(Process.class);

        when(dockerProcessRunner.start(anyList(), any(Path.class)))
                .thenReturn(process);

        when(process.waitFor(anyLong(), any(TimeUnit.class)))
                .thenReturn(false);

        ExecutionResponse response = cExecutionService.execute(
                """
                int main() {
                    while (1) {
                    }
                }
                """
        );

        assertNotNull(response);
        assertFalse(response.success());
        assertEquals("c", response.language());
        assertTrue(response.error().contains("C execution exceeded"));

        verify(process).destroyForcibly();
        verify(dockerProcessRunner).killContainer(anyString());
    }

    @Test
    void executeCCode_DockerStartFailure_Negative() throws Exception {

        when(dockerProcessRunner.start(anyList(), any(Path.class)))
                .thenThrow(new IOException("Docker is unavailable"));

        ExecutionResponse response = cExecutionService.execute(
                """
                #include <stdio.h>

                int main() {
                    printf("Hello");
                    return 0;
                }
                """
        );

        assertNotNull(response);
        assertFalse(response.success());
        assertEquals("c", response.language());
        assertEquals("", response.output());
        assertTrue(response.error().contains("Docker is unavailable"));

        verify(dockerProcessRunner).start(anyList(), any(Path.class));
    }

    @Test
    void executeCCode_Interrupted_Negative() throws Exception {

        Process process = mock(Process.class);

        when(dockerProcessRunner.start(anyList(), any(Path.class)))
                .thenReturn(process);

        when(process.waitFor(anyLong(), any(TimeUnit.class)))
                .thenThrow(new InterruptedException("Interrupted"));

        try {
            ExecutionResponse response = cExecutionService.execute(
                    """
                    #include <stdio.h>

                    int main() {
                        printf("Hello");
                        return 0;
                    }
                    """
            );

            assertNotNull(response);
            assertFalse(response.success());
            assertEquals("c", response.language());
            assertEquals("C execution interrupted", response.error());

            assertTrue(Thread.currentThread().isInterrupted());

        } finally {
            // Clear the interrupt flag so it does not affect
            // the remaining JUnit tests.
            boolean interrupted = Thread.interrupted();
            assertTrue(interrupted);
        }
    }
}