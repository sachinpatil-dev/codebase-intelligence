
package com.codebase.backend.repository.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class RepositoryWorkspaceConfig {

    @Value("${app.repository.workspace-path}")
    private String workspacePath;

    @Bean
    public Path repositoryWorkspace() throws Exception {

        Path path = Paths.get(workspacePath)
                .toAbsolutePath()
                .normalize();

        Files.createDirectories(path);

        return path;
    }
}
