
package com.withsky.PolyglotMesh.service;

import com.withsky.PolyglotMesh.config.SandboxConfig;
import com.withsky.PolyglotMesh.dto.ExecutionRequest;
import com.withsky.PolyglotMesh.dto.ExecutionResponse;

import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.PolyglotException;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
public class PolyglotService {

    private static final long EXECUTION_TIMEOUT_SECONDS = 10;

    private final SandboxConfig sandboxConfig;
    private final JavaExecutionService javaExecutionService;
    private final CExecutionService cExecutionService;
    private final RubyExecutionService rubyExecutionService;

    public PolyglotService(
            SandboxConfig sandboxConfig,
            JavaExecutionService javaExecutionService,
            CExecutionService cExecutionService,
            RubyExecutionService rubyExecutionService) {

        this.sandboxConfig = sandboxConfig;
        this.javaExecutionService = javaExecutionService;
        this.cExecutionService = cExecutionService;
        this.rubyExecutionService = rubyExecutionService;
    }

    public ExecutionResponse execute(ExecutionRequest request) throws IOException, InterruptedException {

        String language = request.language();
        String code = request.code();

        // Java execution through Docker
        if ("java".equalsIgnoreCase(language)) {
            return javaExecutionService.execute(code);
        }

        // C execution through Docker
        if ("c".equalsIgnoreCase(language)) {
            return cExecutionService.execute(code);
        }

        // Ruby execution through Docker
        if ("ruby".equalsIgnoreCase(language)) {

            long startTime = System.nanoTime();

            try {
                String output = rubyExecutionService.execute(code);

                boolean timedOut = output != null
                        && output.contains("Execution timed out");

                boolean success = !timedOut;

                return new ExecutionResponse(
                        success,
                        language,
                        success ? output : "",
                        success ? "" : output,
                        (System.nanoTime() - startTime) / 1_000_000,
                        false
                );

            } catch (Exception ex) {

                return new ExecutionResponse(
                        false,
                        language,
                        "",
                        ex.getMessage() != null
                                ? ex.getMessage()
                                : "Ruby execution failed",
                        (System.nanoTime() - startTime) / 1_000_000,
                        false
                );
            }
        }

        // Python and JavaScript execution through GraalVM
        return executeWithGraalVM(language, code);
    }

    private ExecutionResponse executeWithGraalVM(
            String language,
            String code) {

        long startTime = System.nanoTime();

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ByteArrayOutputStream error = new ByteArrayOutputStream();

        ExecutorService executor =
                Executors.newSingleThreadExecutor();

        Context context = null;
        Future<?> future = null;

        try {

            context = sandboxConfig.createBuilder(
                    language,
                    output,
                    error
            ).build();

            String guestLanguage =
                    "javascript".equalsIgnoreCase(language)
                            || "js".equalsIgnoreCase(language)
                            ? "js"
                            : "python";

            Context executionContext = context;

            future = executor.submit(() ->
                    executionContext.eval(guestLanguage, code)
            );

            future.get(
                    EXECUTION_TIMEOUT_SECONDS,
                    TimeUnit.SECONDS
            );

            return new ExecutionResponse(
                    true,
                    language,
                    output.toString(StandardCharsets.UTF_8),
                    error.toString(StandardCharsets.UTF_8),
                    executionTime(startTime),
                    false
            );

        } catch (TimeoutException ex) {

            if (context != null) {
                try {
                    context.close(true);
                } catch (Exception ignored) {
                    // Context may already be closed.
                }
            }

            if (future != null) {
                future.cancel(true);
            }

            return new ExecutionResponse(
                    false,
                    language,
                    output.toString(StandardCharsets.UTF_8),
                    "Execution timed out after "
                            + EXECUTION_TIMEOUT_SECONDS + " seconds",
                    executionTime(startTime),
                    true
            );

        } catch (ExecutionException ex) {

            Throwable cause = ex.getCause();

            if (cause instanceof PolyglotException polyglotException) {

                boolean resourceExhausted =
                        polyglotException.isResourceExhausted();

                String message = resourceExhausted
                        ? "Sandbox resource limit exceeded: "
                        + polyglotException.getMessage()
                        : polyglotException.getMessage();

                return new ExecutionResponse(
                        false,
                        language,
                        output.toString(StandardCharsets.UTF_8),
                        message,
                        executionTime(startTime),
                        resourceExhausted
                );
            }

            return new ExecutionResponse(
                    false,
                    language,
                    output.toString(StandardCharsets.UTF_8),
                    cause != null && cause.getMessage() != null
                            ? cause.getMessage()
                            : "Code execution failed",
                    executionTime(startTime),
                    false
            );

        } catch (PolyglotException ex) {

            boolean resourceExhausted = ex.isResourceExhausted();

            String message = resourceExhausted
                    ? "Sandbox resource limit exceeded: "
                    + ex.getMessage()
                    : ex.getMessage();

            return new ExecutionResponse(
                    false,
                    language,
                    output.toString(StandardCharsets.UTF_8),
                    message,
                    executionTime(startTime),
                    resourceExhausted
            );

        } catch (Exception ex) {

            return new ExecutionResponse(
                    false,
                    language,
                    output.toString(StandardCharsets.UTF_8),
                    ex.getMessage() != null
                            ? ex.getMessage()
                            : "Code execution failed",
                    executionTime(startTime),
                    false
            );

        } finally {

            if (context != null) {
                try {
                    context.close(true);
                } catch (Exception ignored) {
                    // Ignore if context was already force-closed.
                }
            }

            executor.shutdownNow();
        }
    }

    private long executionTime(long startTime) {
        return (System.nanoTime() - startTime) / 1_000_000;
    }
}
