package com.codebase.backend.project.controller;

import com.codebase.backend.config.SecurityConfig;
import com.codebase.backend.project.dto.CreateProjectRequest;
import com.codebase.backend.project.dto.ProjectResponse;
import com.codebase.backend.project.dto.UpdateProjectRequest;
import com.codebase.backend.project.entity.Project;
import com.codebase.backend.project.service.ProjectService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Import(SecurityConfig.class)
@WebMvcTest(
    value = ProjectController.class,
    properties = {
        "spring.security.user.name=test-user",
        "spring.security.user.password=test-password"
    }
)
class ProjectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    private ProjectResponse createResponse(String name) {
        Project project = new Project();
        project.setName(name);
        project.setDescription("Test project");
        project.setRepositoryUrl("https://github.com/example/project");
        project.setPrimaryLanguage("Java");
        return new ProjectResponse(project);
    }

    @Test
    @WithMockUser
    void shouldCreateProjectSuccessfully() throws Exception {
        when(projectService.createProject(any(CreateProjectRequest.class)))
            .thenReturn(createResponse("Codebase Intelligence"));

        mockMvc.perform(post("/api/v1/projects")
                .contentType("application/json")
                .content("""
                    {
                        "name": "Codebase Intelligence",
                        "description": "Test project",
                        "repositoryUrl": "https://github.com/example/project",
                        "primaryLanguage": "Java"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Codebase Intelligence"))
            .andExpect(jsonPath("$.primaryLanguage").value("Java"));

        verify(projectService).createProject(any(CreateProjectRequest.class));
    }

    @Test
    @WithMockUser
    void shouldRejectProjectCreationWithoutName() throws Exception {
        mockMvc.perform(post("/api/v1/projects")
                .contentType("application/json")
                .content("""
                    {
                        "description": "Missing project name"
                    }
                    """))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(projectService);
    }

    @Test
    @WithMockUser
    void shouldGetAllProjectsSuccessfully() throws Exception {
        Page<ProjectResponse> page = new PageImpl<>(
            List.of(createResponse("Project A"), createResponse("Project B")),
            PageRequest.of(0, 10),
            2
        );

        when(projectService.getAllProjects(0, 10, "createdAt", "desc"))
            .thenReturn(page);

        mockMvc.perform(get("/api/v1/projects"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(2))
            .andExpect(jsonPath("$.content[0].name").value("Project A"))
            .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    @WithMockUser
    void shouldRejectNegativePageNumber() throws Exception {
        mockMvc.perform(get("/api/v1/projects").param("page", "-1"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(projectService);
    }

    @Test
    @WithMockUser
    void shouldRejectInvalidPageSize() throws Exception {
        mockMvc.perform(get("/api/v1/projects").param("size", "101"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(projectService);
    }

    @Test
    @WithMockUser
    void shouldRejectInvalidSortField() throws Exception {
        mockMvc.perform(get("/api/v1/projects").param("sortBy", "password"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(projectService);
    }

    @Test
    @WithMockUser
    void shouldRejectInvalidSortDirection() throws Exception {
        mockMvc.perform(get("/api/v1/projects").param("direction", "random"))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(projectService);
    }

    @Test
    @WithMockUser
    void shouldGetProjectByIdSuccessfully() throws Exception {
        when(projectService.getProjectById("project-123"))
            .thenReturn(createResponse("Codebase Intelligence"));

        mockMvc.perform(get("/api/v1/projects/project-123"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Codebase Intelligence"));

        verify(projectService).getProjectById("project-123");
    }

    @Test
    @WithMockUser
    void shouldUpdateProjectSuccessfully() throws Exception {
        when(projectService.updateProject(
                eq("project-123"),
                any(UpdateProjectRequest.class)))
            .thenReturn(createResponse("Updated Project"));

        mockMvc.perform(put("/api/v1/projects/project-123")
                .contentType("application/json")
                .content("""
                    {
                        "name": "Updated Project",
                        "description": "Updated description",
                        "primaryLanguage": "Java"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Updated Project"));

        verify(projectService).updateProject(
            eq("project-123"),
            any(UpdateProjectRequest.class)
        );
    }

    @Test
    @WithMockUser
    void shouldRejectUpdateWithoutProjectName() throws Exception {
        mockMvc.perform(put("/api/v1/projects/project-123")
                .contentType("application/json")
                .content("""
                    {
                        "description": "Missing name"
                    }
                    """))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(projectService);
    }

    @Test
    @WithMockUser
    void shouldDeleteProjectSuccessfully() throws Exception {
        doNothing().when(projectService).deleteProject("project-123");

        mockMvc.perform(delete("/api/v1/projects/project-123"))
            .andExpect(status().isOk());

        verify(projectService).deleteProject("project-123");
    }

    @Test
    void shouldRejectUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/projects"))
            .andExpect(status().isUnauthorized());

        verifyNoInteractions(projectService);
    }
}