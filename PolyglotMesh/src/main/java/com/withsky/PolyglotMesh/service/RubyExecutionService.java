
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

    public String execute(String code)
            throws IOException, InterruptedException {

        Path tempFile = Files.createTempFile("polyglot-", ".rb");

        try {
            Files.writeString(
                    tempFile,
                    code,
                    StandardCharsets.UTF_8
            );

            String mountedPath = tempFile.toAbsolutePath()
                    .toString()
                    .replace("\\", "/");

            ProcessBuilder builder = new ProcessBuilder(
                    "docker", "run",
                    "--rm",
                    "--network", "none",
                    "--memory", "128m",
                    "--cpus", "0.5",
                    "--pids-limit", "64",
                    "--read-only",
                    "--tmpfs", "/tmp:rw,noexec,nosuid,size=16m",
                    "--user", "1000:1000",
                    "-v", mountedPath + ":/app/main.rb:ro",
                    "-w", "/app",
                    DOCKER_IMAGE,
                    "ruby", "/app/main.rb"
            );

            builder.redirectErrorStream(true);

            Process process = builder.start();

            boolean completed = process.waitFor(
                    TIMEOUT_SECONDS,
                    TimeUnit.SECONDS
            );

            if (!completed) {
                process.destroyForcibly();
                process.waitFor();

                return "Execution timed out after "
                        + TIMEOUT_SECONDS + " seconds.";
            }

            String output = new String(
                    process.getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            if (process.exitValue() != 0) {
                return "RUBY EXECUTION ERROR\n" + output;
            }

            return output.isBlank()
                    ? "Program executed successfully (no output)."
                    : output;

        } finally {
            Files.deleteIfExists(tempFile);
        }
    }
}
