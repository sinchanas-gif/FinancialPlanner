
package com.finance.financialplanner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/ai")
public class GeminiController {

    // Initialize Jackson directly
    private final ObjectMapper objectMapper = new ObjectMapper();

    // HTTP client
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    // AI usage limit
    private static final int MAX_REQUESTS = 20;
    private static final long ONE_HOUR = 3600;

    private static class Usage {
        Instant start = Instant.now();
        int count = 0;
    }

    private final ConcurrentHashMap<String, Usage> usageMap =
            new ConcurrentHashMap<>();

    @PostMapping("/chat")
    public ResponseEntity<?> chat(
            @RequestBody Map<String, String> requestData,
            HttpSession session) {

        // 1. Check login session
        String email = (String) session.getAttribute(
                "authenticatedEmail");

        if (email == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message",
                            "Please log in to use the AI Assistant."));
        }

        // 2. Validate user input
        String question = requestData.get("question");

        String financialSummary =
                requestData.get("financialSummary");

        if (financialSummary == null) {
            financialSummary = "";
        }

        if (question == null || question.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Please enter a question."));
        }

        question = question.trim();

        if (question.length() > 2000 ||
                financialSummary.length() > 4000) {

            return ResponseEntity.badRequest()
                    .body(Map.of("message",
                            "Your message is too long."));
        }

        // 3. Limit AI requests to 20 per session per hour
        Usage usage = usageMap.computeIfAbsent(
                session.getId(), key -> new Usage());

        synchronized (usage) {

            if (Duration.between(
                    usage.start, Instant.now()).getSeconds()
                    >= ONE_HOUR) {

                usage.start = Instant.now();
                usage.count = 0;
            }

            if (usage.count >= MAX_REQUESTS) {
                return ResponseEntity.status(
                        HttpStatus.TOO_MANY_REQUESTS)
                        .body(Map.of("message",
                                "You have reached your AI usage limit. Try again later."));
            }

            usage.count++;
        }

        // 4. Read API key from Render environment variable
        String apiKey = System.getenv("GEMINI_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            return ResponseEntity.status(
                    HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("message",
                            "AI service is not configured."));
        }

        try {

            // 5. Prepare AI prompt
            String prompt = """
                    You are the AI Financial Assistant
                    inside the Financial Planner application.

                    Give friendly, simple and practical financial
                    literacy guidance.

                    Help with:
                    - Budget planning
                    - Saving money
                    - Expense management
                    - Financial goals
                    - Financial literacy

                    Do not claim to be a certified financial advisor.
                    Do not guarantee investment returns.
                    Do not request passwords, OTPs, PINs or bank details.

                    Financial summary supplied by the user:
                    %s

                    User question:
                    %s
                    """.formatted(financialSummary, question);

            // 6. Prepare Gemini request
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

            // 7. Send request to Gemini
            HttpResponse<String> response = httpClient.send(
                    httpRequest,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() != 200) {

                System.err.println(
                        "Gemini API error status: "
                        + response.statusCode()
                );

                return ResponseEntity.status(
                        HttpStatus.BAD_GATEWAY)
                        .body(Map.of("message",
                                "AI could not answer right now. Please try again."));
            }

            // 8. Read Gemini answer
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
