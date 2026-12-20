
package com.codebase.backend.project.service;

import com.codebase.backend.project.dto.CreateProjectRequest;
import com.codebase.backend.project.dto.ProjectResponse;
import com.codebase.backend.project.dto.UpdateProjectRequest;
import com.codebase.backend.project.entity.Project;
import com.codebase.backend.project.exception.ProjectNotFoundException;
import com.codebase.backend.project.repository.ProjectRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProjectServiceTest {

    private ProjectRepository projectRepository;
    private ProjectService projectService;

    @BeforeEach
    void setUp() {
        projectRepository = mock(ProjectRepository.class);
        projectService = new ProjectService(projectRepository);
    }

    @Test
    void shouldCreateProjectSuccessfully() {
        CreateProjectRequest request = new CreateProjectRequest();
        request.setName("Codebase Intelligence");
        request.setDescription("Code analysis platform");
        request.setRepositoryUrl("https://github.com/example/project");
        request.setPrimaryLanguage("Java");

        when(projectRepository.save(any(Project.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProjectResponse response = projectService.createProject(request);

        assertEquals("Codebase Intelligence", response.getName());
        assertEquals("Code analysis platform", response.getDescription());
        assertEquals("https://github.com/example/project", response.getRepositoryUrl());
        assertEquals("Java", response.getPrimaryLanguage());

        verify(projectRepository).save(any(Project.class));
    }

    @Test
    void shouldGetAllProjectsWithAscendingSort() {
        Project first = createProject("Project A");
        Project second = createProject("Project B");

        Page<Project> projectPage = new PageImpl<>(
                List.of(first, second),
                PageRequest.of(0, 10),
                2
        );

        when(projectRepository.findAll(any(Pageable.class)))
                .thenReturn(projectPage);

        Page<ProjectResponse> response =
                projectService.getAllProjects(0, 10, "name", "asc");

        assertEquals(2, response.getTotalElements());
        assertEquals("Project A", response.getContent().get(0).getName());
        assertEquals("Project B", response.getContent().get(1).getName());

        verify(projectRepository).findAll(
                PageRequest.of(0, 10, Sort.by("name").ascending())
        );
    }

    @Test
    void shouldGetAllProjectsWithDescendingSort() {
        Page<Project> projectPage = new PageImpl<>(
                List.of(createProject("Project B"), createProject("Project A"))
        );

        when(projectRepository.findAll(any(Pageable.class)))
                .thenReturn(projectPage);

        Page<ProjectResponse> response =
                projectService.getAllProjects(1, 5, "name", "desc");

        assertEquals(2, response.getTotalElements());

        verify(projectRepository).findAll(
                PageRequest.of(1, 5, Sort.by("name").descending())
        );
    }

    @Test
    void shouldGetProjectByIdSuccessfully() {
        Project project = createProject("Codebase Intelligence");

        when(projectRepository.findById("project-1"))
                .thenReturn(Optional.of(project));

        ProjectResponse response =
                projectService.getProjectById("project-1");

        assertEquals("Codebase Intelligence", response.getName());

        verify(projectRepository).findById("project-1");
    }

    @Test
    void shouldThrowExceptionWhenProjectDoesNotExistDuringGet() {
        when(projectRepository.findById("missing"))
                .thenReturn(Optional.empty());

        assertThrows(
                ProjectNotFoundException.class,
                () -> projectService.getProjectById("missing")
        );

        verify(projectRepository).findById("missing");
    }

    @Test
    void shouldUpdateProjectSuccessfully() {
        Project project = createProject("Old Name");

        UpdateProjectRequest request = new UpdateProjectRequest();
        request.setName("Updated Project");
        request.setDescription("Updated description");
        request.setRepositoryUrl("https://github.com/example/updated");
        request.setPrimaryLanguage("Java");

        when(projectRepository.findById("project-1"))
                .thenReturn(Optional.of(project));

        when(projectRepository.save(any(Project.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProjectResponse response =
                projectService.updateProject("project-1", request);

        assertEquals("Updated Project", response.getName());
        assertEquals("Updated description", response.getDescription());
        assertEquals("https://github.com/example/updated", response.getRepositoryUrl());
        assertEquals("Java", response.getPrimaryLanguage());

        verify(projectRepository).findById("project-1");
        verify(projectRepository).save(project);
    }

    @Test
    void shouldThrowExceptionWhenProjectDoesNotExistDuringUpdate() {
        UpdateProjectRequest request = new UpdateProjectRequest();
        request.setName("Updated Project");

        when(projectRepository.findById("missing"))
                .thenReturn(Optional.empty());

        assertThrows(
                ProjectNotFoundException.class,
                () -> projectService.updateProject("missing", request)
        );

        verify(projectRepository, never()).save(any(Project.class));
    }

    @Test
    void shouldDeleteProjectSuccessfully() {
        Project project = createProject("Project to delete");

        when(projectRepository.findById("project-1"))
                .thenReturn(Optional.of(project));

        assertDoesNotThrow(
                () -> projectService.deleteProject("project-1")
        );

        verify(projectRepository).delete(project);
    }

    @Test
    void shouldThrowExceptionWhenProjectDoesNotExistDuringDelete() {
        when(projectRepository.findById("missing"))
                .thenReturn(Optional.empty());

        assertThrows(
                ProjectNotFoundException.class,
                () -> projectService.deleteProject("missing")
        );

        verify(projectRepository, never()).delete(any(Project.class));
    }

    private Project createProject(String name) {
        Project project = new Project();
        project.setName(name);
        project.setDescription("Test description");
        project.setRepositoryUrl("https://github.com/example/project");
        project.setPrimaryLanguage("Java");
        return project;
    }
}
