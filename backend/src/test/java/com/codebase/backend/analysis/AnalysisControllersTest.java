package com.codebase.backend.analysis;

import com.codebase.backend.analysis.controller.ChangeImpactController;
import com.codebase.backend.analysis.controller.DependencyGraphController;
import com.codebase.backend.analysis.dto.graph.DependencyGraphResponse;
import com.codebase.backend.analysis.dto.impact.ChangeImpactResponse;
import com.codebase.backend.analysis.service.ChangeImpactService;
import com.codebase.backend.analysis.service.DependencyGraphService;
import com.codebase.backend.config.SecurityConfig;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
    value = {
        ChangeImpactController.class,
        DependencyGraphController.class
    },
    properties = {
        "spring.security.user.name=test-user",
        "spring.security.user.password=test-password"
    }
)
@Import(SecurityConfig.class)
class AnalysisControllersTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChangeImpactService changeImpactService;

    @MockitoBean
    private DependencyGraphService dependencyGraphService;

    @Test
    @WithMockUser
    void shouldReturnChangeImpact() throws Exception {

        ChangeImpactResponse response = new ChangeImpactResponse(
            "repo-123",
            "Test Repository",
            "src/A.java",
            "A.java",
            2,
            1,
            1,
            2,
            Collections.emptyList()
        );

        when(changeImpactService.analyzeChange("repo-123", "src/A.java"))
            .thenReturn(response);

        mockMvc.perform(
                get("/api/v1/repositories/repo-123/changes/impact")
                    .param("filePath", "src/A.java")
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.repositoryId").value("repo-123"))
            .andExpect(jsonPath("$.repositoryName").value("Test Repository"))
            .andExpect(jsonPath("$.changedFilePath").value("src/A.java"))
            .andExpect(jsonPath("$.totalAffectedFiles").value(2))
            .andExpect(jsonPath("$.maximumImpactDepth").value(2));

        verify(changeImpactService).analyzeChange("repo-123", "src/A.java");
    }

    @Test
    @WithMockUser
    void shouldRejectChangeImpactRequestWithoutFilePath() throws Exception {

        mockMvc.perform(
                get("/api/v1/repositories/repo-123/changes/impact")
            )
            .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    void shouldReturnDependencyGraph() throws Exception {

        DependencyGraphResponse response = new DependencyGraphResponse(
            "repo-123",
            "Test Repository",
            5,
            3,
            4,
            2,
            1,
            1,
            Collections.emptyList(),
            Collections.emptyList()
        );

        when(dependencyGraphService.getDependencyGraph("repo-123"))
            .thenReturn(response);

        mockMvc.perform(
                get("/api/v1/repositories/repo-123/dependencies/graph")
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.repositoryId").value("repo-123"))
            .andExpect(jsonPath("$.repositoryName").value("Test Repository"))
            .andExpect(jsonPath("$.totalNodes").value(5))
            .andExpect(jsonPath("$.totalEdges").value(3))
            .andExpect(jsonPath("$.totalImports").value(4))
            .andExpect(jsonPath("$.totalUnresolvedDependencies").value(1));

        verify(dependencyGraphService).getDependencyGraph("repo-123");
    }

    @Test
    void shouldRejectUnauthenticatedDependencyGraphRequest() throws Exception {

        mockMvc.perform(
                get("/api/v1/repositories/repo-123/dependencies/graph")
            )
            .andExpect(status().isUnauthorized());
    }
}