package com.codebase.backend.parser;

import com.codebase.backend.parser.dto.RepositoryParseResponse;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ParserWorkerClientTest {

    private static final String BASE_URL = "http://parser-worker";

    @Test
    void parseRepositoryShouldSendRequestAndDeserializeResponse() {

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        ParserWorkerClient client =
                new ParserWorkerClient(
                        builder.baseUrl(BASE_URL).build());

        String repositoryPath = "C:/workspace/test-repository";

        String responseJson = """
                {
                    "repository_path": "C:/workspace/test-repository",
                    "total_files_discovered": 10,
                    "total_files_parsed": 8,
                    "total_syntax_errors": 1,
                    "total_files_skipped": 2,
                    "language_statistics": {
                        "java": {
                            "files": 5,
                            "syntax_errors": 1
                        }
                    },
                    "dependency_analysis": {
                        "total_imports": 4,
                        "internal_dependencies": 2,
                        "external_dependencies": 1,
                        "unresolved_dependencies": 1,
                        "imports": []
                    },
                    "files": []
                }
                """;

        server.expect(requestTo(
                        BASE_URL + "/api/v1/parse/repository"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {
                            "repository_path": "C:/workspace/test-repository"
                        }
                        """))
                .andRespond(withSuccess(
                        responseJson,
                        MediaType.APPLICATION_JSON));

        RepositoryParseResponse response =
                client.parseRepository(repositoryPath);

        assertNotNull(response);
        assertEquals(repositoryPath, response.getRepositoryPath());
        assertEquals(10, response.getTotalFilesDiscovered());
        assertEquals(8, response.getTotalFilesParsed());
        assertEquals(1, response.getTotalSyntaxErrors());
        assertEquals(2, response.getTotalFilesSkipped());

        assertNotNull(response.getLanguageStatistics());
        assertEquals(
                5,
                response.getLanguageStatistics()
                        .get("java").getFiles());

        assertNotNull(response.getDependencyAnalysis());
        assertEquals(
                4,
                response.getDependencyAnalysis().getTotalImports());

        server.verify();
    }

    @Test
    void parseRepositoryShouldThrowWhenResponseBodyIsEmpty() {

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        ParserWorkerClient client =
                new ParserWorkerClient(
                        builder.baseUrl(BASE_URL).build());

        server.expect(requestTo(
                        BASE_URL + "/api/v1/parse/repository"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        "",
                        MediaType.APPLICATION_JSON));

        assertThrows(
                IllegalStateException.class,
                () -> client.parseRepository("C:/workspace/empty"));

        server.verify();
    }

    @Test
    void parseRepositoryShouldPropagateServerError() {

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server =
                MockRestServiceServer.bindTo(builder).build();

        ParserWorkerClient client =
                new ParserWorkerClient(
                        builder.baseUrl(BASE_URL).build());

        server.expect(requestTo(
                        BASE_URL + "/api/v1/parse/repository"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServerError());

        assertThrows(
                HttpServerErrorException.class,
                () -> client.parseRepository("C:/workspace/error"));

        server.verify();
    }
}