
package com.codebase.backend.project.service;
import com.codebase.backend.project.dto.UpdateProjectRequest;
import com.codebase.backend.project.dto.CreateProjectRequest;
import com.codebase.backend.project.dto.ProjectResponse;
import com.codebase.backend.project.entity.Project;
import com.codebase.backend.project.exception.ProjectNotFoundException;
import com.codebase.backend.project.repository.ProjectRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;

    public ProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    public ProjectResponse createProject(CreateProjectRequest request) {

        Project project = new Project();

        project.setName(request.getName());
        project.setDescription(request.getDescription());
        project.setRepositoryUrl(request.getRepositoryUrl());
        project.setPrimaryLanguage(request.getPrimaryLanguage());

        Project savedProject = projectRepository.save(project);

        return new ProjectResponse(savedProject);
    }

   public Page<ProjectResponse> getAllProjects(
        int page, int size, String sortBy, String direction) {

    Sort sort = direction.equalsIgnoreCase("desc")
            ? Sort.by(sortBy).descending()
            : Sort.by(sortBy).ascending();

    Pageable pageable = PageRequest.of(page, size, sort);

    return projectRepository.findAll(pageable)
            .map(ProjectResponse::new);
}
    public ProjectResponse getProjectById(String id) {

        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ProjectNotFoundException("Project not found"));

        return new ProjectResponse(project);
    }
    public ProjectResponse updateProject(String id, UpdateProjectRequest request) {

    Project project = projectRepository.findById(id)
            .orElseThrow(() -> new ProjectNotFoundException("Project not found"));

    project.setName(request.getName());
    project.setDescription(request.getDescription());
    project.setRepositoryUrl(request.getRepositoryUrl());
    project.setPrimaryLanguage(request.getPrimaryLanguage());

    Project updatedProject = projectRepository.save(project);

    return new ProjectResponse(updatedProject);
}

    public void deleteProject(String id) {

        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ProjectNotFoundException("Project not found"));

        projectRepository.delete(project);
    }
}
