package com.codebase.backend.repository.controller;

import com.codebase.backend.config.SecurityConfig;
import com.codebase.backend.project.entity.Project;
import com.codebase.backend.repository.dto.RegisterRepositoryRequest;
import com.codebase.backend.repository.dto.RepositoryResponse;
import com.codebase.backend.repository.dto.SourceFileContentResponse;
import com.codebase.backend.repository.entity.Repository;
import com.codebase.backend.repository.entity.RepositoryStatus;
import com.codebase.backend.repository.service.RepositoryService;
import com.codebase.backend.repository.service.SourceFileContentService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Import(SecurityConfig.class)
@WebMvcTest(
    value = RepositoryController.class,
    properties = {
        "spring.security.user.name=test-user",
        "spring.security.user.password=test-password"
    }
)
class RepositoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RepositoryService repositoryService;

    @MockitoBean
    private SourceFileContentService sourceFileContentService;

    private RepositoryResponse createResponse(
            String id, String name, RepositoryStatus status) {

        Project project = new Project();
        project.setName("Test Project");

        Repository repository = new Repository();
        repository.setProject(project);
        repository.setName(name);
        repository.setRepositoryUrl("https://github.com/example/repository");
        repository.setDefaultBranch("main");
        repository.setStatus(status);

        return new RepositoryResponse(repository) {
            @Override
            public String getId() {
                return id;
            }
        };
    }

    @Test
    @WithMockUser
    void shouldRegisterRepositorySuccessfully() throws Exception {
        when(repositoryService.registerRepository(any(RegisterRepositoryRequest.class)))
            .thenReturn(createResponse("repo-123", "Test Repository", RepositoryStatus.REGISTERED));

        mockMvc.perform(post("/api/v1/repositories")
                .contentType("application/json")
                .content("""
                    {
                        "name": "Test Repository",
                        "repositoryUrl": "https://github.com/example/repository",
                        "defaultBranch": "main",
                        "projectId": "project-123"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Test Repository"))
            .andExpect(jsonPath("$.status").value("REGISTERED"));

        verify(repositoryService).registerRepository(any(RegisterRepositoryRequest.class));
    }

    @Test
    @WithMockUser
    void shouldRejectRegistrationWithInvalidRepositoryUrl() throws Exception {
        mockMvc.perform(post("/api/v1/repositories")
                .contentType("application/json")
                .content("""
                    {
                        "name": "Test Repository",
                        "repositoryUrl": "http://example.com/repository",
                        "projectId": "project-123"
                    }
                    """))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(repositoryService);
    }

    @Test
    @WithMockUser
    void shouldRejectRegistrationWithoutRequiredFields() throws Exception {
        mockMvc.perform(post("/api/v1/repositories")
                .contentType("application/json")
                .content("""
                    {
                        "name": "",
                        "repositoryUrl": "",
                        "projectId": ""
                    }
                    """))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(repositoryService);
    }

    @Test
    @WithMockUser
    void shouldGetAllRepositoriesSuccessfully() throws Exception {
        Page<RepositoryResponse> page = new PageImpl<>(
            List.of(
                createResponse("repo-1", "Repository A", RepositoryStatus.REGISTERED),
                createResponse("repo-2", "Repository B", RepositoryStatus.CLONED)
            ),
            PageRequest.of(0, 10),
            2
        );

        when(repositoryService.getAllRepositories(0, 10, "createdAt", "desc"))
            .thenReturn(page);

        mockMvc.perform(get("/api/v1/repositories"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(2))
            .andExpect(jsonPath("$.content[0].name").value("Repository A"))
            .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    @WithMockUser
    void shouldGetRepositoryByIdSuccessfully() throws Exception {
        when(repositoryService.getRepositoryById("repo-123"))
            .thenReturn(createResponse("repo-123", "Test Repository", RepositoryStatus.CLONED));

        mockMvc.perform(get("/api/v1/repositories/repo-123"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("repo-123"))
            .andExpect(jsonPath("$.name").value("Test Repository"))
            .andExpect(jsonPath("$.status").value("CLONED"));

        verify(repositoryService).getRepositoryById("repo-123");
    }

    @Test
    @WithMockUser
    void shouldCloneRepositorySuccessfully() throws Exception {
        when(repositoryService.cloneRepository("repo-123"))
            .thenReturn(createResponse("repo-123", "Test Repository", RepositoryStatus.CLONED));

        mockMvc.perform(post("/api/v1/repositories/repo-123/clone"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CLONED"));

        verify(repositoryService).cloneRepository("repo-123");
    }

    @Test
    @WithMockUser
    void shouldGetSourceFileContentSuccessfully() throws Exception {
        when(sourceFileContentService.getFileContent("repo-123", "src/Main.java"))
            .thenReturn(new SourceFileContentResponse(
                "repo-123",
                "src/Main.java",
                "Main.java",
                ".java",
                25,
                "public class Main {}"
            ));

        mockMvc.perform(get("/api/v1/repositories/repo-123/files")
                .param("path", "src/Main.java"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.repositoryId").value("repo-123"))
            .andExpect(jsonPath("$.filePath").value("src/Main.java"))
            .andExpect(jsonPath("$.fileName").value("Main.java"))
            .andExpect(jsonPath("$.content").value("public class Main {}"));

        verify(sourceFileContentService)
            .getFileContent("repo-123", "src/Main.java");
    }

    @Test
    @WithMockUser
    void shouldRejectFileContentRequestWithoutPath() throws Exception {
        mockMvc.perform(get("/api/v1/repositories/repo-123/files"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(sourceFileContentService);
    }

    @Test
    @WithMockUser
    void shouldDeleteRepositorySuccessfully() throws Exception {
        doNothing().when(repositoryService).deleteRepository("repo-123");

        mockMvc.perform(delete("/api/v1/repositories/repo-123"))
            .andExpect(status().isNoContent());

        verify(repositoryService).deleteRepository("repo-123");
    }

    @Test
    void shouldRejectUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/repositories"))
            .andExpect(status().isUnauthorized());

        verifyNoInteractions(repositoryService);
    }
}