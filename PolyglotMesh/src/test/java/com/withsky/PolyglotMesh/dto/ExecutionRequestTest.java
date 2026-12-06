package com.withsky.PolyglotMesh.dto;


import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.ConstraintViolation;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ExecutionRequestTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void shouldCreateValidExecutionRequest() {
        ExecutionRequest request =
                new ExecutionRequest("python", "print('Hello')");

        Set<ConstraintViolation<ExecutionRequest>> violations =
                validator.validate(request);

        assertTrue(violations.isEmpty());
    }

    @Test
    void shouldRejectNullLanguage() {
        ExecutionRequest request =
                new ExecutionRequest(null, "print('Hello')");

        Set<ConstraintViolation<ExecutionRequest>> violations =
                validator.validate(request);

        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("language")));
    }

    @Test
    void shouldRejectBlankLanguage() {
        ExecutionRequest request =
                new ExecutionRequest(" ", "print('Hello')");

        Set<ConstraintViolation<ExecutionRequest>> violations =
                validator.validate(request);

        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("language")));
    }

    @Test
    void shouldRejectUnsupportedLanguage() {
        ExecutionRequest request =
                new ExecutionRequest("ruby", "puts 'Hello'");

        Set<ConstraintViolation<ExecutionRequest>> violations =
                validator.validate(request);

        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("language")
                        && v.getMessage().contains("Supported languages")));
    }

    @Test
    void shouldAcceptAllSupportedLanguages() {
        String[] languages = {
                "python", "javascript", "js", "java", "c",
                "PYTHON", "JAVASCRIPT", "JAVA", "C"
        };

        for (String language : languages) {
            ExecutionRequest request =
                    new ExecutionRequest(language, "valid code");

            Set<ConstraintViolation<ExecutionRequest>> violations =
                    validator.validate(request);

            assertTrue(violations.isEmpty(),
                    () -> "Unexpected validation error for: " + language);
        }
    }

    @Test
    void shouldRejectNullCode() {
        ExecutionRequest request =
                new ExecutionRequest("java", null);

        Set<ConstraintViolation<ExecutionRequest>> violations =
                validator.validate(request);

        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("code")));
    }

    @Test
    void shouldRejectBlankCode() {
        ExecutionRequest request =
                new ExecutionRequest("java", " ");

        Set<ConstraintViolation<ExecutionRequest>> violations =
                validator.validate(request);

        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("code")));
    }

    @Test
    void shouldRejectCodeExceedingMaximumLength() {
        String longCode = "a".repeat(20001);

        ExecutionRequest request =
                new ExecutionRequest("python", longCode);

        Set<ConstraintViolation<ExecutionRequest>> violations =
                validator.validate(request);

        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("code")
                        && v.getMessage().contains("20000")));
    }

    @Test
    void shouldAcceptCodeAtMaximumLength() {
        String code = "a".repeat(20000);

        ExecutionRequest request =
                new ExecutionRequest("python", code);

        Set<ConstraintViolation<ExecutionRequest>> violations =
                validator.validate(request);

        assertTrue(violations.isEmpty());
    }
}
