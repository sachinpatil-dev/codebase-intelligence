
package com.codebase.backend.repository.service;

import com.codebase.backend.repository.dto.RegisterRepositoryRequest;
import com.codebase.backend.repository.dto.RepositoryResponse;
import com.codebase.backend.repository.entity.Repository;
import com.codebase.backend.repository.entity.RepositoryStatus;
import com.codebase.backend.repository.repository.RepositoryRepository;
import com.codebase.backend.project.entity.Project;
import com.codebase.backend.project.repository.ProjectRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.PlatformTransactionManager;

import java.nio.file.Path;
import java.util.List;

@Service
public class RepositoryService {

    private final RepositoryRepository repositoryRepository;
    private final ProjectRepository projectRepository;
    private final RepositoryCloningService repositoryCloningService;
    private final TransactionTemplate transactionTemplate;

    public RepositoryService(
            RepositoryRepository repositoryRepository,
            ProjectRepository projectRepository,
            RepositoryCloningService repositoryCloningService,
            PlatformTransactionManager transactionManager) {

        this.repositoryRepository = repositoryRepository;
        this.projectRepository = projectRepository;
        this.repositoryCloningService = repositoryCloningService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Transactional
    public RepositoryResponse registerRepository(RegisterRepositoryRequest request) {

        if (repositoryRepository.existsByRepositoryUrl(request.getRepositoryUrl())) {
            throw new IllegalArgumentException("Repository URL is already registered");
        }

        Project project = projectRepository.findById(request.getProjectId())
                .orElseThrow(() -> new IllegalArgumentException("Project not found"));

        Repository repository = new Repository();

        repository.setProject(project);
        repository.setName(request.getName());
        repository.setRepositoryUrl(request.getRepositoryUrl());

        repository.setDefaultBranch(
                request.getDefaultBranch() == null || request.getDefaultBranch().isBlank()
                        ? "main"
                        : request.getDefaultBranch()
        );

        repository.setStatus(RepositoryStatus.REGISTERED);

        Repository savedRepository = repositoryRepository.save(repository);

        return new RepositoryResponse(savedRepository);
    }

    public RepositoryResponse cloneRepository(String id) {

        Repository repository = transactionTemplate.execute(status -> {

            Repository existing = repositoryRepository.findById(id)
                    .orElseThrow(() ->
                            new IllegalArgumentException("Repository not found"));

            if (existing.getStatus() == RepositoryStatus.CLONING
                    || existing.getStatus() == RepositoryStatus.ANALYZING) {
                throw new IllegalStateException(
                        "Repository is already being processed");
            }

            if (existing.getStatus() == RepositoryStatus.CLONED
                    || existing.getStatus() == RepositoryStatus.ANALYZED) {
                throw new IllegalStateException(
                        "Repository has already been cloned");
            }

            existing.setStatus(RepositoryStatus.CLONING);

            return repositoryRepository.saveAndFlush(existing);
        });

        try {

            Path clonedPath = repositoryCloningService.cloneRepository(
                    repository.getId(),
                    repository.getRepositoryUrl(),
                    repository.getDefaultBranch()
            );

            return transactionTemplate.execute(status -> {

                Repository current = repositoryRepository.findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException("Repository not found"));

                current.setLocalPath(clonedPath.toString());
                current.setStatus(RepositoryStatus.CLONED);

                Repository saved = repositoryRepository.save(current);

                return new RepositoryResponse(saved);
            });

        } catch (Exception exception) {

            transactionTemplate.executeWithoutResult(status -> {

                Repository current = repositoryRepository.findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException("Repository not found"));

                current.setStatus(RepositoryStatus.FAILED);

                repositoryRepository.save(current);
            });

            throw new IllegalStateException(
                    "Repository cloning failed: " + exception.getMessage(),
                    exception
            );
        }
    }

    @Transactional(readOnly = true)
    public Page<RepositoryResponse> getAllRepositories(
            int page, int size, String sortBy, String direction) {

        if (page < 0) {
            throw new IllegalArgumentException("Page number cannot be negative");
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("Page size must be between 1 and 100");
        }

        if (!List.of("name", "createdAt", "updatedAt", "primaryLanguage", "status")
                .contains(sortBy)) {
            throw new IllegalArgumentException("Invalid sorting field");
        }

        if (!direction.equalsIgnoreCase("asc") &&
                !direction.equalsIgnoreCase("desc")) {
            throw new IllegalArgumentException("Invalid sorting direction");
        }

        Sort sort = direction.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        return repositoryRepository.findAll(pageable)
                .map(RepositoryResponse::new);
    }

    @Transactional(readOnly = true)
    public RepositoryResponse getRepositoryById(String id) {

        Repository repository = repositoryRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Repository not found"));

        return new RepositoryResponse(repository);
    }

    @Transactional
    public void deleteRepository(String id) {

        Repository repository = repositoryRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Repository not found"));

        repositoryRepository.delete(repository);
    }
}
