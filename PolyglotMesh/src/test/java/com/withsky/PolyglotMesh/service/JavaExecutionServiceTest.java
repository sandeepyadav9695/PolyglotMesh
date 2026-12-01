
package com.withsky.PolyglotMesh.service;

import com.withsky.PolyglotMesh.dto.ExecutionResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class JavaExecutionServiceTest {

    private static final String DOCKER_IMAGE = "eclipse-temurin:21-jdk";

    private JavaExecutionService service;

    @BeforeEach
    void setUp() {
        service = new JavaExecutionService(DOCKER_IMAGE, 10);
    }

    @Test
    void execute_NullCode_ShouldReturnFailure() {

        ExecutionResponse response = service.execute(null);

        assertFalse(response.success());
        assertEquals("java", response.language());
        assertEquals("Java source code cannot be empty", response.error());
        assertFalse(response.resourceExhausted());
    }

    @Test
    void execute_EmptyCode_ShouldReturnFailure() {

        ExecutionResponse response = service.execute("   ");

        assertFalse(response.success());
        assertEquals("Java source code cannot be empty", response.error());
        assertFalse(response.resourceExhausted());
    }

    @Test
    void execute_ValidJavaCode_ShouldReturnSuccess() {

        assumeDockerReady();

        String code = """
                public class Main {
                    public static void main(String[] args) {
                        System.out.println("Hello from PolyglotMesh");
                    }
                }
                """;

        ExecutionResponse response = service.execute(code);

        assertTrue(response.success(), response.error());
        assertTrue(response.output().contains("Hello from PolyglotMesh"));
        assertFalse(response.resourceExhausted());
        assertTrue(response.success(), response.error());
        assertTrue(response.output().contains("Hello from PolyglotMesh"));
        assertFalse(response.resourceExhausted());
    }

    @Test
    void execute_InvalidJavaCode_ShouldReturnCompilationError() {

        assumeDockerReady();

        String code = """
                public class Main {
                    public static void main(String[] args) {
                        System.out.println("Hello"
                    }
                }
                """;

        ExecutionResponse response = service.execute(code);

        assertFalse(response.success());
        assertFalse(response.error().isBlank());
        assertFalse(response.resourceExhausted());
    }

    @Test
    void execute_RuntimeException_ShouldReturnFailure() {

        assumeDockerReady();

        String code = """
                public class Main {
                    public static void main(String[] args) {
                        throw new RuntimeException("Test runtime exception");
                    }
                }
                """;

        ExecutionResponse response = service.execute(code);

        assertFalse(response.success());
        assertTrue(response.error().contains("Test runtime exception"));
        assertFalse(response.resourceExhausted());
    }

    @Test
    void execute_InfiniteLoop_ShouldTimeout() {

        assumeDockerReady();

        JavaExecutionService timeoutService =
                new JavaExecutionService(DOCKER_IMAGE, 5);

        String code = """
                public class Main {
                    public static void main(String[] args) {
                        while (true) {
                            // Infinite loop
                        }
                    }
                }
                """;

        ExecutionResponse response = timeoutService.execute(code);

        assertFalse(response.success());
        assertTrue(response.resourceExhausted());
        assertTrue(response.error().contains("timed out"));
    }

    @Test
    void execute_LargeOutput_ShouldLimitOutputTo64KB() {

        assumeDockerReady();

        String code = """
                public class Main {
                    public static void main(String[] args) {
                        System.out.print("A".repeat(100000));
                    }
                }
                """;

        ExecutionResponse response = service.execute(code);

        assertTrue(response.success(), response.error());
        assertEquals(64 * 1024, response.output().length());
    }

    @Test
    void execute_SeparateExecutions_ShouldNotShareState() {

        assumeDockerReady();

        String firstCode = """
                public class Main {
                    public static void main(String[] args) {
                        System.setProperty("polyglot.test", "first");
                        System.out.println("First execution");
                    }
                }
                """;

        String secondCode = """
                public class Main {
                    public static void main(String[] args) {
                        System.out.println(
                            System.getProperty("polyglot.test", "isolated")
                        );
                    }
                }
                """;

        ExecutionResponse firstResponse = service.execute(firstCode);
        ExecutionResponse secondResponse = service.execute(secondCode);

        assertTrue(firstResponse.success(), firstResponse.error());
        assertTrue(secondResponse.success(), secondResponse.error());
        assertTrue(secondResponse.output().contains("isolated"));
    }

    private void assumeDockerReady() {

        Assumptions.assumeTrue(
                commandSuccessful("docker", "info"),
                "Docker Desktop is not running"
        );

        Assumptions.assumeTrue(
                commandSuccessful("docker", "image", "inspect", DOCKER_IMAGE),
                "Docker image is not available: " + DOCKER_IMAGE
        );
    }

    private boolean commandSuccessful(String... command) {

        Process process = null;

        try {
            process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .start();

            return process.waitFor(5, TimeUnit.SECONDS)
                    && process.exitValue() == 0;

        } catch (IOException ex) {
            return false;

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return false;

        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }
}