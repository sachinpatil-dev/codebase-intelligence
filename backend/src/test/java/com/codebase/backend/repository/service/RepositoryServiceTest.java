
package com.codebase.backend.repository.service;

import com.codebase.backend.project.entity.Project;
import com.codebase.backend.project.repository.ProjectRepository;
import com.codebase.backend.repository.dto.RegisterRepositoryRequest;
import com.codebase.backend.repository.dto.RepositoryResponse;
import com.codebase.backend.repository.entity.Repository;
import com.codebase.backend.repository.entity.RepositoryStatus;
import com.codebase.backend.repository.repository.RepositoryRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RepositoryServiceTest {

    private RepositoryRepository repositoryRepository;
    private ProjectRepository projectRepository;
    private RepositoryCloningService repositoryCloningService;
    private PlatformTransactionManager transactionManager;
    private RepositoryService repositoryService;

    @BeforeEach
    void setUp() {
        repositoryRepository = mock(RepositoryRepository.class);
        projectRepository = mock(ProjectRepository.class);
        repositoryCloningService = mock(RepositoryCloningService.class);
        transactionManager = mock(PlatformTransactionManager.class);

        when(transactionManager.getTransaction(
                any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());

        repositoryService = new RepositoryService(
                repositoryRepository,
                projectRepository,
                repositoryCloningService,
                transactionManager
        );
    }

    @Test
    void shouldRegisterRepositorySuccessfully() throws Exception {
        Project project = createProject();

        RegisterRepositoryRequest request = createRequest();
        request.setDefaultBranch("develop");

        when(repositoryRepository.existsByRepositoryUrl(request.getRepositoryUrl()))
                .thenReturn(false);

        when(projectRepository.findById("project-1"))
                .thenReturn(Optional.of(project));

        when(repositoryRepository.save(any(Repository.class)))
                .thenAnswer(invocation -> {
                    Repository repository = invocation.getArgument(0);
                    setId(repository, "repo-1");
                    return repository;
                });

        RepositoryResponse response =
                repositoryService.registerRepository(request);

        assertEquals("repo-1", response.getId());
        assertEquals("project-1", response.getProjectId());
        assertEquals("Test Repository", response.getName());
        assertEquals("develop", response.getDefaultBranch());
        assertEquals("REGISTERED", response.getStatus());

        verify(repositoryRepository).save(any(Repository.class));
    }

    @Test
    void shouldUseMainAsDefaultBranchWhenBranchIsNull() throws Exception {
        Project project = createProject();

        RegisterRepositoryRequest request = createRequest();
        request.setDefaultBranch(null);

        when(repositoryRepository.existsByRepositoryUrl(request.getRepositoryUrl()))
                .thenReturn(false);

        when(projectRepository.findById("project-1"))
                .thenReturn(Optional.of(project));

        when(repositoryRepository.save(any(Repository.class)))
                .thenAnswer(invocation -> {
                    Repository repository = invocation.getArgument(0);
                    setId(repository, "repo-1");
                    return repository;
                });

        RepositoryResponse response =
                repositoryService.registerRepository(request);

        assertEquals("main", response.getDefaultBranch());
    }

    @Test
    void shouldUseMainAsDefaultBranchWhenBranchIsBlank() throws Exception {
        Project project = createProject();

        RegisterRepositoryRequest request = createRequest();
        request.setDefaultBranch("   ");

        when(repositoryRepository.existsByRepositoryUrl(request.getRepositoryUrl()))
                .thenReturn(false);

        when(projectRepository.findById("project-1"))
                .thenReturn(Optional.of(project));

        when(repositoryRepository.save(any(Repository.class)))
                .thenAnswer(invocation -> {
                    Repository repository = invocation.getArgument(0);
                    setId(repository, "repo-1");
                    return repository;
                });

        RepositoryResponse response =
                repositoryService.registerRepository(request);

        assertEquals("main", response.getDefaultBranch());
    }

    @Test
    void shouldRejectDuplicateRepositoryUrl() {
        RegisterRepositoryRequest request = createRequest();

        when(repositoryRepository.existsByRepositoryUrl(request.getRepositoryUrl()))
                .thenReturn(true);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> repositoryService.registerRepository(request)
        );

        assertEquals("Repository URL is already registered", exception.getMessage());

        verify(projectRepository, never()).findById(any());
        verify(repositoryRepository, never()).save(any(Repository.class));
    }

    @Test
    void shouldRejectRegistrationWhenProjectDoesNotExist() {
        RegisterRepositoryRequest request = createRequest();

        when(repositoryRepository.existsByRepositoryUrl(request.getRepositoryUrl()))
                .thenReturn(false);

        when(projectRepository.findById("project-1"))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> repositoryService.registerRepository(request)
        );

        assertEquals("Project not found", exception.getMessage());

        verify(repositoryRepository, never()).save(any(Repository.class));
    }

    @Test
    void shouldCloneRepositorySuccessfully() throws Exception {
        Repository repository = createRepository(RepositoryStatus.REGISTERED);
        Path clonedPath = Path.of("workspace", "repo-1");

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.of(repository));

        when(repositoryRepository.saveAndFlush(any(Repository.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(repositoryCloningService.cloneRepository(
                "repo-1",
                repository.getRepositoryUrl(),
                "main"
        )).thenReturn(clonedPath);

        when(repositoryRepository.save(any(Repository.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RepositoryResponse response =
                repositoryService.cloneRepository("repo-1");

        assertEquals("CLONED", response.getStatus());
        assertEquals(clonedPath.toString(), repository.getLocalPath());

        verify(repositoryCloningService).cloneRepository(
                "repo-1",
                repository.getRepositoryUrl(),
                "main"
        );

        verify(repositoryRepository).saveAndFlush(repository);
        verify(repositoryRepository).save(repository);
    }

    @Test
    void shouldRejectCloningWhenRepositoryDoesNotExist() throws Exception {
        when(repositoryRepository.findById("missing"))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> repositoryService.cloneRepository("missing")
        );

        assertEquals("Repository not found", exception.getMessage());

        verify(repositoryCloningService, never())
                .cloneRepository(any(), any(), any());
    }

    @Test
    void shouldRejectCloningWhenRepositoryIsAlreadyCloning() throws Exception {
        Repository repository = createRepository(RepositoryStatus.CLONING);

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.of(repository));

        assertThrows(
                IllegalStateException.class,
                () -> repositoryService.cloneRepository("repo-1")
        );

        verify(repositoryCloningService, never())
                .cloneRepository(any(), any(), any());
    }

    @Test
    void shouldRejectCloningWhenRepositoryIsAnalyzing() throws Exception {
        Repository repository = createRepository(RepositoryStatus.ANALYZING);

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.of(repository));

        assertThrows(
                IllegalStateException.class,
                () -> repositoryService.cloneRepository("repo-1")
        );

        verify(repositoryCloningService, never())
                .cloneRepository(any(), any(), any());
    }

    @Test
    void shouldRejectCloningWhenRepositoryIsAlreadyCloned() throws Exception {
        Repository repository = createRepository(RepositoryStatus.CLONED);

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.of(repository));

        assertThrows(
                IllegalStateException.class,
                () -> repositoryService.cloneRepository("repo-1")
        );

        verify(repositoryCloningService, never())
                .cloneRepository(any(), any(), any());
    }

    @Test
    void shouldRejectCloningWhenRepositoryIsAlreadyAnalyzed() throws Exception {
        Repository repository = createRepository(RepositoryStatus.ANALYZED);

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.of(repository));

        assertThrows(
                IllegalStateException.class,
                () -> repositoryService.cloneRepository("repo-1")
        );

        verify(repositoryCloningService, never())
                .cloneRepository(any(), any(), any());
    }

    @Test
    void shouldMarkRepositoryAsFailedWhenCloningFails() throws Exception {
        Repository repository = createRepository(RepositoryStatus.REGISTERED);

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.of(repository));

        when(repositoryRepository.saveAndFlush(any(Repository.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(repositoryCloningService.cloneRepository(
                any(), any(), any()
        )).thenThrow(new RuntimeException("Git clone failed"));

        when(repositoryRepository.save(any(Repository.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> repositoryService.cloneRepository("repo-1")
        );

        assertTrue(exception.getMessage().contains("Repository cloning failed"));
        assertEquals(RepositoryStatus.FAILED, repository.getStatus());

        verify(repositoryRepository, times(1))
                .save(any(Repository.class));
    }

    @Test
    void shouldGetAllRepositoriesWithAscendingSort() {
        Repository first = createRepository(RepositoryStatus.CLONED);
        first.setName("Repository A");

        Repository second = createRepository(RepositoryStatus.REGISTERED);
        second.setName("Repository B");

        Page<Repository> repositoryPage = new PageImpl<>(
                List.of(first, second),
                PageRequest.of(0, 10),
                2
        );

        when(repositoryRepository.findAll(any(Pageable.class)))
                .thenReturn(repositoryPage);

        Page<RepositoryResponse> response =
                repositoryService.getAllRepositories(0, 10, "name", "asc");

        assertEquals(2, response.getTotalElements());
        assertEquals("Repository A", response.getContent().get(0).getName());

        verify(repositoryRepository).findAll(
                PageRequest.of(0, 10, Sort.by("name").ascending())
        );
    }

    @Test
    void shouldGetAllRepositoriesWithDescendingSort() {
        Page<Repository> repositoryPage = new PageImpl<>(
                List.of(createRepository(RepositoryStatus.CLONED))
        );

        when(repositoryRepository.findAll(any(Pageable.class)))
                .thenReturn(repositoryPage);

        repositoryService.getAllRepositories(1, 5, "createdAt", "desc");

        verify(repositoryRepository).findAll(
                PageRequest.of(1, 5, Sort.by("createdAt").descending())
        );
    }

    @Test
    void shouldRejectNegativePageNumber() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repositoryService.getAllRepositories(-1, 10, "name", "asc")
        );

        verify(repositoryRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    void shouldRejectInvalidPageSize() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repositoryService.getAllRepositories(0, 0, "name", "asc")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> repositoryService.getAllRepositories(0, 101, "name", "asc")
        );

        verify(repositoryRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    void shouldRejectInvalidSortingField() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repositoryService.getAllRepositories(0, 10, "repositoryUrl", "asc")
        );

        verify(repositoryRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    void shouldRejectInvalidSortingDirection() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repositoryService.getAllRepositories(0, 10, "name", "random")
        );

        verify(repositoryRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    void shouldGetRepositoryByIdSuccessfully() {
        Repository repository = createRepository(RepositoryStatus.CLONED);

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.of(repository));

        RepositoryResponse response =
                repositoryService.getRepositoryById("repo-1");

        assertEquals("repo-1", response.getId());
        assertEquals("Test Repository", response.getName());
        assertEquals("CLONED", response.getStatus());
    }

    @Test
    void shouldThrowExceptionWhenRepositoryDoesNotExistDuringGet() {
        when(repositoryRepository.findById("missing"))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> repositoryService.getRepositoryById("missing")
        );

        assertEquals("Repository not found", exception.getMessage());
    }

    @Test
    void shouldDeleteRepositorySuccessfully() {
        Repository repository = createRepository(RepositoryStatus.CLONED);

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.of(repository));

        assertDoesNotThrow(
                () -> repositoryService.deleteRepository("repo-1")
        );

        verify(repositoryRepository).delete(repository);
    }

    @Test
    void shouldThrowExceptionWhenRepositoryDoesNotExistDuringDelete() {
        when(repositoryRepository.findById("missing"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> repositoryService.deleteRepository("missing")
        );

        verify(repositoryRepository, never()).delete(any(Repository.class));
    }

    private Project createProject() throws Exception {
        Project project = new Project();
        setId(project, "project-1");
        project.setName("Test Project");
        return project;
    }

    private Repository createRepository(RepositoryStatus status) {
        Repository repository = new Repository();

        Project project = new Project();
        setId(project, "project-1");
        project.setName("Test Project");

        repository.setProject(project);
        repository.setName("Test Repository");
        repository.setRepositoryUrl(
                "https://github.com/example/test-repository"
        );
        repository.setDefaultBranch("main");
        repository.setStatus(status);

        setId(repository, "repo-1");

        return repository;
    }

    private RegisterRepositoryRequest createRequest() {
        RegisterRepositoryRequest request = new RegisterRepositoryRequest();
        request.setName("Test Repository");
        request.setRepositoryUrl(
                "https://github.com/example/test-repository"
        );
        request.setProjectId("project-1");
        return request;
    }

    private void setId(Object object, String id) {
        try {
            Field field = object.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(object, id);
        } catch (ReflectiveOperationException exception) {
            throw new RuntimeException(exception);
        }
    }
}
