
package com.withsky.PolyglotMesh.controller;

import com.withsky.PolyglotMesh.dto.ExecutionRequest;
import com.withsky.PolyglotMesh.dto.ExecutionResponse;
import com.withsky.PolyglotMesh.service.PolyglotService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@WebFluxTest(ExecutionController.class)
class ExecutionControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private PolyglotService polyglotService;

    @Test
    void health_ShouldReturnSuccess() {

        webTestClient.get()
                .uri("/api/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .isEqualTo("PolyglotMesh Backend Running");
    }

    @Test
    void executeCode_ShouldReturnSuccessResponse() throws Exception {

        ExecutionRequest request = new ExecutionRequest(
                "python",
                "print('Hello from Python!')"
        );

        ExecutionResponse response = new ExecutionResponse(
                true,
                "python",
                "Hello from Python!",
                null,
                120L,
                false
        );

        when(polyglotService.execute(any(ExecutionRequest.class)))
                .thenReturn(response);

        webTestClient.post()
                .uri("/api/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(true)
                .jsonPath("$.language").isEqualTo("python")
                .jsonPath("$.output").isEqualTo("Hello from Python!")
                .jsonPath("$.resourceExhausted").isEqualTo(false);
    }

    @Test
    void executeCode_ShouldReturnFailureResponse() throws Exception {

        ExecutionRequest request = new ExecutionRequest(
                "python",
                "print(undefined_variable)"
        );

        ExecutionResponse response = new ExecutionResponse(
                false,
                "python",
                null,
                "NameError: undefined_variable is not defined",
                100L,
                false
        );

        when(polyglotService.execute(any(ExecutionRequest.class)))
                .thenReturn(response);

        webTestClient.post()
                .uri("/api/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.success").isEqualTo(false)
                .jsonPath("$.language").isEqualTo("python")
                .jsonPath("$.error")
                .isEqualTo("NameError: undefined_variable is not defined");
    }

    @Test
    void executeCode_WithInvalidJson_ShouldReturnBadRequest() {

        webTestClient.post()
                .uri("/api/execute")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{ invalid json }")
                .exchange()
                .expectStatus().isBadRequest();
    }
}
