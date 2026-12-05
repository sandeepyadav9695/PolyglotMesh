package com.withsky.PolyglotMesh.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class DefaultDockerProcessRunnerTest {

    private DefaultDockerProcessRunner runner;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        runner = new DefaultDockerProcessRunner();
    }

    // POSITIVE TEST CASES

    @Test
    void start_ValidCommand_Positive() throws Exception {

        Path outputFile = tempDir.resolve("output.txt");

        String javaExecutable = Path.of(
                System.getProperty("java.home"),
                "bin",
                isWindows() ? "java.exe" : "java"
        ).toString();

        Process process = runner.start(
                List.of(javaExecutable, "-version"),
                outputFile
        );

        assertNotNull(process);

        assertTrue(
                process.waitFor(10, TimeUnit.SECONDS),
                "Java process should finish within 10 seconds"
        );

        assertEquals(0, process.exitValue());

        String output = Files.readString(outputFile);

        assertFalse(output.isBlank());
        assertTrue(
                output.toLowerCase().contains("version"),
                "Output should contain Java version information"
        );
    }

    @Test
    void killContainer_DockerAvailable_Positive() throws Exception {

        assumeTrue(
                isDockerAvailable(),
                "Docker CLI and daemon are required for this integration test"
        );

        String containerName = "nonexistent-test-" + UUID.randomUUID();

        assertDoesNotThrow(
                () -> runner.killContainer(containerName)
        );
    }

    // NEGATIVE TEST CASES

    @Test
    void start_InvalidCommand_Negative() {

        Path outputFile = tempDir.resolve("invalid-output.txt");

        assertThrows(
                IOException.class,
                () -> runner.start(
                        List.of("invalid-command-that-does-not-exist"),
                        outputFile
                )
        );
    }

    @Test
    void start_InvalidOutputPath_Negative() {

        Path invalidOutput = tempDir
                .resolve("missing-directory")
                .resolve("output.txt");

        String javaExecutable = Path.of(
                System.getProperty("java.home"),
                "bin",
                isWindows() ? "java.exe" : "java"
        ).toString();

        assertThrows(
                IOException.class,
                () -> runner.start(
                        List.of(javaExecutable, "-version"),
                        invalidOutput
                )
        );
    }

    private boolean isDockerAvailable() {
        try {
            Process process = new ProcessBuilder(
                    "docker", "info"
            ).redirectErrorStream(true).start();

            return process.waitFor(5, TimeUnit.SECONDS)
                    && process.exitValue() == 0;

        } catch (IOException ex) {
            return false;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private boolean isWindows() {
        return System.getProperty("os.name")
                .toLowerCase()
                .contains("win");
    }
}
