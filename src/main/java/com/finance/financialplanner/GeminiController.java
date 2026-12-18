
package com.finance.financialplanner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class GeminiController {

    private final ObjectMapper objectMapper;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    public GeminiController(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @PostMapping("/chat")
    public ResponseEntity<?> chat(
            @RequestBody Map<String, String> requestData) {

        try {
            String question = requestData.get("question");
            String financialSummary =
                    requestData.getOrDefault("financialSummary", "");

            if (question == null || question.isBlank()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message",
                                "Please enter a question."));
            }

            if (question.length() > 2000 ||
                    financialSummary.length() > 4000) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message",
                                "Your message is too long."));
            }

            String apiKey = System.getenv("GEMINI_API_KEY");

            if (apiKey == null || apiKey.isBlank()) {
                return ResponseEntity.status(
                        HttpStatus.SERVICE_UNAVAILABLE)
                        .body(Map.of("message",
                                "AI service is not configured."));
            }

            String prompt = """
                    You are the AI Financial Assistant inside
                    the Financial Planner application.

                    Give clear, friendly and practical financial
                    literacy guidance.

                    Explain budgeting, saving, expense management
                    and financial planning in simple language.

                    Do not claim to be a certified financial advisor.
                    Do not guarantee investment returns.
                    Do not ask for passwords, OTPs, PINs or bank details.

                    User's financial summary:
                    %s

                    User's question:
                    %s
                    """.formatted(financialSummary, question);

            Map<String, Object> body = Map.of(
                    "contents", List.of(
                            Map.of(
                                    "parts", List.of(
                                            Map.of("text", prompt)
                                    )
                            )
                    ),
                    "generationConfig", Map.of(
                            "temperature", 0.7,
                            "maxOutputTokens", 600
                    )
            );

            String jsonBody =
                    objectMapper.writeValueAsString(body);

            String endpoint =
                    "https://generativelanguage.googleapis.com/v1beta/models/"
                    + "gemini-3.5-flash-lite:generateContent";

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(45))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    httpRequest,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() != 200) {
                System.err.println(
                        "Gemini API returned status: "
                        + response.statusCode()
                );

                return ResponseEntity.status(
                        HttpStatus.BAD_GATEWAY)
                        .body(Map.of("message",
                                "AI could not answer right now. Please try again."));
            }

            JsonNode responseJson =
                    objectMapper.readTree(response.body());

            JsonNode answerNode = responseJson
                    .path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text");

            if (answerNode.isMissingNode() ||
                    answerNode.isNull()) {
                return ResponseEntity.status(
                        HttpStatus.BAD_GATEWAY)
                        .body(Map.of("message",
                                "No answer was received from AI."));
            }

            return ResponseEntity.ok(
                    Map.of("answer", answerNode.asText())
            );

        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();

            return ResponseEntity.status(
                    HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("message",
                            "AI request was interrupted."));

        } catch (Exception error) {
            error.printStackTrace();

            return ResponseEntity.status(
                    HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message",
                            "Something went wrong. Please try again."));
        }
    }
}
