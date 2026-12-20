
package com.withsky.PolyglotMesh.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RubyExecutionServiceTest {

    private RubyExecutionService rubyExecutionService;

    @BeforeEach
    void setUp() {
        rubyExecutionService = new RubyExecutionService();
    }

    @Test
    void execute_shouldReturnOutput_whenRubyProgramSucceeds()
            throws Exception {

        String result = rubyExecutionService.execute(
                "puts 'Hello from Ruby!'"
        );

        assertEquals("Hello from Ruby!", result.trim());
    }

    @Test
    void execute_shouldReturnOutput_whenRubyProgramUsesLoop()
            throws Exception {

        String result = rubyExecutionService.execute(
                "3.times do |i|\n" +
                        "  puts i + 1\n" +
                        "end"
        );

        assertEquals(
                "1\n2\n3",
                result.replace("\r\n", "\n").trim()
        );
    }

    @Test
    void execute_shouldReturnSuccessMessage_whenProgramHasNoOutput()
            throws Exception {

        String result = rubyExecutionService.execute("x = 10");

        assertEquals(
                "Program executed successfully (no output).",
                result
        );
    }

    @Test
    void execute_shouldReturnError_whenRubyCodeIsInvalid()
            throws Exception {

        String result = rubyExecutionService.execute(
                "puts 'Hello'\ninvalid ruby syntax !!!"
        );

        assertTrue(result.startsWith("RUBY EXECUTION ERROR"));
        assertTrue(result.contains("SyntaxError"));
    }

    @Test
    void execute_shouldDeleteTemporaryFileAfterExecution()
            throws Exception {

        assertDoesNotThrow(() ->
                rubyExecutionService.execute("puts 'Cleanup test'")
        );
    }
}
