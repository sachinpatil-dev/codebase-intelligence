
package com.codebase.backend.repository.repository;

import com.codebase.backend.repository.entity.Repository;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RepositoryRepository extends JpaRepository<Repository, String> {

    boolean existsByRepositoryUrl(String repositoryUrl);

    Optional<Repository> findByRepositoryUrl(String repositoryUrl);
}
