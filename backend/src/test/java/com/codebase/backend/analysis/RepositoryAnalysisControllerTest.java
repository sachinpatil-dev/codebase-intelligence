package com.codebase.backend.analysis;

import com.codebase.backend.analysis.controller.RepositoryAnalysisController;
import com.codebase.backend.analysis.dto.RepositoryAnalysisResponse;
import com.codebase.backend.analysis.service.RepositoryAnalysisService;
import com.codebase.backend.config.SecurityConfig;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(value = RepositoryAnalysisController.class, properties = {"spring.security.user.name=test-user", "spring.security.user.password=test-password"})
@Import(SecurityConfig.class)
class RepositoryAnalysisControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RepositoryAnalysisService repositoryAnalysisService;

    @Test
    @WithMockUser
    void analyzeRepositoryShouldReturnAnalysisResponse() throws Exception {

        String repositoryId = "test-repository-id";

        RepositoryAnalysisResponse response =
                new RepositoryAnalysisResponse();

        response.setRepositoryId(repositoryId);
        response.setRepositoryName("Test Repository");
        response.setTotalSourceFiles(5);
        response.setTotalLines(100);
        response.setTotalCodeLines(70);
        response.setTotalCommentLines(20);
        response.setTotalBlankLines(10);

        when(repositoryAnalysisService.analyzeRepository(repositoryId))
                .thenReturn(response);

        mockMvc.perform(post(
                        "/api/v1/repositories/{id}/analyze",
                        repositoryId)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.repositoryId")
                        .value(repositoryId))
                .andExpect(jsonPath("$.repositoryName")
                        .value("Test Repository"))
                .andExpect(jsonPath("$.totalSourceFiles")
                        .value(5))
                .andExpect(jsonPath("$.totalLines")
                        .value(100))
                .andExpect(jsonPath("$.totalCodeLines")
                        .value(70))
                .andExpect(jsonPath("$.totalCommentLines")
                        .value(20))
                .andExpect(jsonPath("$.totalBlankLines")
                        .value(10));

        verify(repositoryAnalysisService)
                .analyzeRepository(repositoryId);
    }

    @Test
    void analyzeRepositoryShouldRejectUnauthenticatedRequest()
            throws Exception {

        mockMvc.perform(post(
                        "/api/v1/repositories/{id}/analyze",
                        "test-repository-id")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }
}