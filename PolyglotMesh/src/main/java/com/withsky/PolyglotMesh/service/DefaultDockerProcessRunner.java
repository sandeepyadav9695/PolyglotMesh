package com.withsky.PolyglotMesh.service;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class DefaultDockerProcessRunner implements DockerProcessRunner {

    @Override
    public Process start(List<String> command, Path outputFile) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.redirectErrorStream(true);
        builder.redirectOutput(outputFile.toFile());
        return builder.start();
    }

    @Override
    public void killContainer(String containerName)
            throws IOException, InterruptedException {

        Process killProcess = new ProcessBuilder(
                "docker", "kill", containerName
        ).start();

        killProcess.waitFor(3, TimeUnit.SECONDS);
    }
}