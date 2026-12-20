
package com.codebase.backend.parser;
import com.codebase.backend.parser.ParserWorkerClient;
import com.codebase.backend.repository.entity.Repository;
import com.codebase.backend.repository.entity.RepositoryStatus;

import com.codebase.backend.parser.dto.RepositoryParseRequest;
import com.codebase.backend.parser.dto.RepositoryParseResponse;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ParserWorkerClient {

    private final RestClient restClient;

    public ParserWorkerClient(RestClient parserWorkerRestClient) {
        this.restClient = parserWorkerRestClient;
    }

    public RepositoryParseResponse parseRepository(String repositoryPath) {

        RepositoryParseRequest request =
                new RepositoryParseRequest(repositoryPath);

        RepositoryParseResponse response = restClient.post()
                .uri("/api/v1/parse/repository")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(RepositoryParseResponse.class);

        if (response == null) {
            throw new IllegalStateException(
                    "Parser worker returned an empty response");
        }

        return response;
    }
}
