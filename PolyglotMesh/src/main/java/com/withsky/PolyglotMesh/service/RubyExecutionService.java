package com.withsky.PolyglotMesh.service;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

@Service
public class RubyExecutionService {

    private static final String DOCKER_IMAGE = "ruby:3.3";
    private static final long TIMEOUT_SECONDS = 10;

    public String execute(String code) throws IOException, InterruptedException {

        Path tempFile = Files.createTempFile("polyglot-", ".rb");

        try {
            Files.writeString(tempFile, code, StandardCharsets.UTF_8);

            ProcessBuilder builder = new ProcessBuilder(
                    "docker", "run",
                    "--rm",
                    "--network", "none",
                    "--memory", "128m",
                    "--cpus", "0.5",
                    "--pids-limit", "64",
                    "-v", tempFile.toAbsolutePath() + ":/app/main.rb:ro",
                    "-w", "/app",
                    DOCKER_IMAGE,
                    "ruby", "/app/main.rb"
            );

            builder.redirectErrorStream(true);

            Process process = builder.start();

            boolean completed = process.waitFor(
                    TIMEOUT_SECONDS, TimeUnit.SECONDS
            );

            if (!completed) {
                process.destroyForcibly();
                return "Execution timed out after 10 seconds.";
            }

            return new String(
                    process.getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8
            );

        } finally {
            Files.deleteIfExists(tempFile);
        }
    }
}