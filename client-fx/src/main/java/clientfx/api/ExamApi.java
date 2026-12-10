package clientfx.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ExamApi {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final ObjectMapper mapper = new ObjectMapper();
    private final String examBase;
    private final String gradingBase;
    private final String questionBase;
    private volatile String authToken;

    public ExamApi() {
        this(
                System.getProperty("exam.url", "http://localhost:8082"),
                System.getProperty("grading.url", "http://localhost:8084"),
                System.getProperty("question.url", "http://localhost:8081")
        );
    }

    public ExamApi(String examBase, String gradingBase) {
        this(examBase, gradingBase, System.getProperty("question.url", "http://localhost:8081"));
    }

    public ExamApi(String examBase, String gradingBase, String questionBase) {
        this.examBase = examBase;
        this.gradingBase = gradingBase;
        this.questionBase = questionBase;
    }

    public void setAuthToken(String token) {
        this.authToken = token;
    }

    public long createDemoExam(int durationMinutes) {
        Instant now = Instant.now();
        ObjectNode body = mapper.createObjectNode();
        body.put("title", "Demo exam");
        body.put("startTime", now.minusSeconds(3600).toString());
        body.put("endTime", now.plusSeconds(24 * 3600).toString());
        body.put("durationMinutes", durationMinutes);
        ArrayNode ids = body.putArray("questionIds");
        ids.add(1L);
        ids.add(2L);

        long id = readBody(sendChecked(post(examBase + "/exams", body))).get("id").asLong();
        sendChecked(post(examBase + "/exams/" + id + "/publish", null));
        return id;
    }

    public long createQuestion(ObjectNode questionPayload) {
        JsonNode created = readBody(sendChecked(post(questionBase + "/questions", questionPayload)));
        return created.path("id").asLong();
    }

    public long createRandomExam(
            String title,
            Instant startTime,
            Instant endTime,
            int durationMinutes,
            String tag,
            Map<String, Integer> quotasByDifficulty,
            long seed,
            List<JsonNode> candidates
    ) {
        ObjectNode body = mapper.createObjectNode();
        body.put("title", title);
        body.put("startTime", startTime.toString());
        body.put("endTime", endTime.toString());
        body.put("durationMinutes", durationMinutes);
        if (tag != null && !tag.isBlank()) {
            body.put("tag", tag.trim());
        }
        body.put("seed", seed);

        ObjectNode quotas = body.putObject("quotasByDifficulty");
        if (quotasByDifficulty != null) {
            quotasByDifficulty.forEach(quotas::put);
        }

        ArrayNode candArray = body.putArray("candidates");
        if (candidates != null) {
            candidates.forEach(candArray::add);
        }

        long id = readBody(sendChecked(post(examBase + "/exams/random", body))).get("id").asLong();
        sendChecked(post(examBase + "/exams/" + id + "/publish", null));
        return id;
    }

    public SessionInfo startSession(long examId, long studentId) {
        ObjectNode body = mapper.createObjectNode();
        body.put("examId", examId);
        body.put("studentId", studentId);
        return toSession(readBody(sendChecked(post(examBase + "/sessions", body))));
    }

    public void saveAnswer(long sessionId, long questionId, String value) {
        ObjectNode body = mapper.createObjectNode();
        body.put("value", value);
        HttpRequest request = addAuth(HttpRequest.newBuilder(URI.create(
                        examBase + "/sessions/" + sessionId + "/answers/" + questionId))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(write(body))))
                .build();
        sendChecked(request);
    }

    public void submit(long sessionId) {
        sendChecked(post(examBase + "/sessions/" + sessionId + "/submit", null));
    }

    public Optional<ResultInfo> fetchResult(long sessionId) {
        HttpRequest request = addAuth(HttpRequest.newBuilder(URI.create(gradingBase + "/results/" + sessionId))
                .timeout(Duration.ofSeconds(5))
                .GET())
                .build();
        HttpResponse<String> response = send(request);
        if (response.statusCode() == 404) {
            return Optional.empty();
        }
        if (response.statusCode() >= 400) {
            throw new ApiException(response.statusCode(), errorMessage(response.body()));
        }
        JsonNode n = readBody(response);
        List<QuestionScore> scores = new ArrayList<>();
        for (JsonNode q : n.path("questions")) {
            scores.add(new QuestionScore(q.get("questionId").asLong(),
                    q.get("earnedPoints").asDouble(), q.get("maxPoints").asDouble()));
        }
        return Optional.of(new ResultInfo(n.get("sessionId").asLong(),
                n.get("totalScore").asDouble(), n.get("maxScore").asDouble(), scores));
    }

    public List<ResultInfo> fetchExamResults(long examId) {
        String encoded = URLEncoder.encode(String.valueOf(examId), StandardCharsets.UTF_8);
        HttpRequest request = addAuth(HttpRequest.newBuilder(URI.create(gradingBase + "/results?examId=" + encoded))
                .timeout(Duration.ofSeconds(5))
                .GET())
                .build();
        JsonNode root = readBody(sendChecked(request));
        List<ResultInfo> results = new ArrayList<>();
        JsonNode list = root.isArray() ? root : root.path("results");
        for (JsonNode n : list) {
            List<QuestionScore> scores = new ArrayList<>();
            for (JsonNode q : n.path("questions")) {
                scores.add(new QuestionScore(q.get("questionId").asLong(),
                        q.get("earnedPoints").asDouble(), q.get("maxPoints").asDouble()));
            }
            results.add(new ResultInfo(n.get("sessionId").asLong(),
                    n.get("totalScore").asDouble(), n.get("maxScore").asDouble(), scores));
        }
        return results;
    }

    public String downloadExamResultsCsv(long examId) {
        HttpRequest request = addAuth(HttpRequest.newBuilder(URI.create(gradingBase + "/results/exams/" + examId + "/export.csv"))
                .timeout(Duration.ofSeconds(10))
                .GET())
                .build();
        return sendChecked(request).body();
    }

    // ---------- helpers ----------

    private HttpRequest.Builder addAuth(HttpRequest.Builder builder) {
        String token = this.authToken;
        if (token != null && !token.isBlank()) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }

    private HttpRequest post(String url, JsonNode body) {
        HttpRequest.BodyPublisher publisher = body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(write(body));
        return addAuth(HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(publisher))
                .build();
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted", e);
        }
    }

    private HttpResponse<String> sendChecked(HttpRequest request) {
        HttpResponse<String> response = send(request);
        if (response.statusCode() >= 400) {
            throw new ApiException(response.statusCode(), errorMessage(response.body()));
        }
        return response;
    }

    private String errorMessage(String body) {
        try {
            JsonNode n = mapper.readTree(body);
            if (n.hasNonNull("error")) return n.get("error").asText();
            if (n.hasNonNull("message")) return n.get("message").asText();
        } catch (IOException ignored) {
        }
        return body == null ? "" : body;
    }

    private String write(JsonNode node) {
        try {
            return mapper.writeValueAsString(node);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private JsonNode readBody(HttpResponse<String> response) {
        try {
            return mapper.readTree(response.body());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private SessionInfo toSession(JsonNode n) {
        Map<Long, String> answers = new LinkedHashMap<>();
        JsonNode a = n.path("answers");
        for (Iterator<String> it = a.fieldNames(); it.hasNext(); ) {
            String key = it.next();
            answers.put(Long.parseLong(key), a.get(key).asText());
        }
        return new SessionInfo(n.get("sessionId").asLong(), n.get("examId").asLong(),
                n.get("studentId").asLong(), parseInstant(n.get("deadline")),
                n.get("status").asText(), answers);
    }

    private static Instant parseInstant(JsonNode n) {
        if (n.isNumber()) {
            double s = n.asDouble();
            long seconds = (long) Math.floor(s);
            return Instant.ofEpochSecond(seconds, (long) ((s - seconds) * 1_000_000_000L));
        }
        return Instant.parse(n.asText());
    }
}
