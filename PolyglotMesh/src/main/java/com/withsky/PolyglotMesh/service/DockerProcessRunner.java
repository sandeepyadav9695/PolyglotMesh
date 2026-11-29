package com.withsky.PolyglotMesh.service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

public interface DockerProcessRunner {

    Process start(List<String> command, Path outputFile) throws IOException;

    void killContainer(String containerName) throws IOException, InterruptedException;
}