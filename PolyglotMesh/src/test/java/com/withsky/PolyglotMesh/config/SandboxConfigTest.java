package com.withsky.PolyglotMesh.config;

import org.graalvm.polyglot.Context;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class SandboxConfigTest {

    private SandboxConfig sandboxConfig;

    private ByteArrayOutputStream output;
    private ByteArrayOutputStream error;

    @BeforeEach
    void setUp() {
        sandboxConfig = new SandboxConfig();
        output = new ByteArrayOutputStream();
        error = new ByteArrayOutputStream();
    }

    @Test
    void shouldThrowExceptionWhenLanguageIsNull() {
        assertThrows(
                IllegalArgumentException.class,
                () -> sandboxConfig.createBuilder(null, output, error)
        );
    }

    @Test
    void shouldThrowExceptionWhenOutputIsNull() {
        assertThrows(
                IllegalArgumentException.class,
                () -> sandboxConfig.createBuilder("python", null, error)
        );
    }

    @Test
    void shouldThrowExceptionWhenErrorIsNull() {
        assertThrows(
                IllegalArgumentException.class,
                () -> sandboxConfig.createBuilder("python", output, null)
        );
    }

    @Test
    void shouldRejectUnsupportedLanguage() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> sandboxConfig.createBuilder("ruby", output, error)
        );

        assertTrue(exception.getMessage()
                .contains("Unsupported GraalVM language"));
    }

    @Test
    void shouldCreatePythonContextAndCaptureOutput() {
        try (Context context = sandboxConfig
                .createBuilder("python", output, error)
                .build()) {

            context.eval("python", "print('Hello from Python')");

            assertTrue(output.toString().contains("Hello from Python"));
        }
    }

    @Test
    void shouldCreateJavaScriptContextAndCaptureOutput() {
        try (Context context = sandboxConfig
                .createBuilder("javascript", output, error)
                .build()) {

            context.eval("js", "console.log('Hello from JavaScript')");

            assertTrue(output.toString()
                    .contains("Hello from JavaScript"));
        }
    }

    @Test
    void shouldSupportJavaScriptAlias() {
        try (Context context = sandboxConfig
                .createBuilder("js", output, error)
                .build()) {

            context.eval("js", "console.log('JavaScript alias works')");

            assertTrue(output.toString()
                    .contains("JavaScript alias works"));
        }
    }

    @Test
    void shouldSupportUppercasePythonLanguage() {
        try (Context context = sandboxConfig
                .createBuilder("PYTHON", output, error)
                .build()) {

            context.eval("python", "print('Uppercase Python works')");

            assertTrue(output.toString()
                    .contains("Uppercase Python works"));
        }
    }

    @Test
    void shouldBlockJavaHostClassAccess() {
        try (Context context = sandboxConfig
                .createBuilder("js", output, error)
                .build()) {

            assertThrows(
                    Exception.class,
                    () -> context.eval(
                            "js",
                            "Java.type('java.lang.System')"
                    )
            );
        }
    }
}
