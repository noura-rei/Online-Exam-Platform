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
    private static final String DEFAULT_GATEWAY_URL = "http://localhost:8080";

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();
    private final ObjectMapper mapper = new ObjectMapper();
    private final String examBase;
    private final String gradingBase;
    private final String questionBase;
    private volatile String authToken;
    private volatile Long userId;
    private volatile String userRole;
    private volatile String userName;

    public ExamApi() {
        this(
                System.getProperty("gateway.url", System.getProperty("exam.url", DEFAULT_GATEWAY_URL)),
                System.getProperty("gateway.url", System.getProperty("grading.url", DEFAULT_GATEWAY_URL)),
                System.getProperty("gateway.url", System.getProperty("question.url", DEFAULT_GATEWAY_URL))
        );
    }

    public ExamApi(String gatewayOrExamBase, String gradingBase) {
        this(gatewayOrExamBase, gradingBase, gatewayOrExamBase);
    }

    public ExamApi(String examBase, String gradingBase, String questionBase) {
        this.examBase = trimTrailingSlash(examBase);
        this.gradingBase = trimTrailingSlash(gradingBase);
        this.questionBase = trimTrailingSlash(questionBase);
    }

    public void setAuthToken(String token) {
        this.authToken = token == null ? null : token.trim();
    }

    public String getAuthToken() {
        return this.authToken;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUserRole() {
        return userRole;
    }
    public String getUserName() {
        return userName;
    }

    public void logout() {
        this.authToken = null;
        this.userId = null;
        this.userRole = null;
        this.userName = null;
    }



    public long createAndPublishExamWithSchedule(String title, int durationMinutes, List<Long> questionIds, java.time.Instant startTime, java.time.Instant endTime) {
        ObjectNode body = mapper.createObjectNode();
        body.put("title", (title == null || title.isBlank()) ? "Custom Examination" : title.trim());
        body.put("startTime", startTime.toString());
        body.put("endTime", endTime.toString());
        body.put("durationMinutes", durationMinutes);

        ArrayNode ids = body.putArray("questionIds");
        if (questionIds != null) {
            for (Long qId : questionIds) {
                if (qId != null && qId > 0) ids.add(qId);
            }
        }

        long id = readBody(sendChecked(post(examBase + "/api/exams", body))).get("id").asLong();
        sendChecked(post(examBase + "/api/exams/" + id + "/publish", null));
        return id;
    }

    public String login(String email, String password) {
        ObjectNode body = mapper.createObjectNode();
        body.put("email", email == null ? "" : email.trim());
        body.put("password", password);

        String loginUrl = examBase + "/api/users/auth/login";
        System.out.println("Logging in to: " + loginUrl);
        JsonNode node = readBody(sendChecked(post(loginUrl, body)));
        // Token: only set if the server actually returns one
        String token = node.path("token").asText(node.path("accessToken").asText(""));
        setAuthToken(token.isBlank() ? null : token);

        // User id: accept "userId" or "id" (UserResponse uses "id")
        JsonNode idNode = node.hasNonNull("userId") ? node.get("userId") : node.path("id");
        this.userId = (idNode.isMissingNode() || idNode.isNull()) ? null : idNode.asLong();

        // Role, e.g. "STUDENT" / "TEACHER"
        this.userRole = node.path("role").asText(null);
        this.userName = email == null ? "" : email.trim();

        return this.userRole;
    }
    /** Administrator only: creates a login for a student or a teacher. */
    public void createUser(String firstName, String lastName, String email, String password, String role) {
        ObjectNode body = mapper.createObjectNode();
        body.put("firstName", firstName);
        body.put("lastName", lastName);
        body.put("email", email);
        body.put("password", password);
        body.put("role", role);
        sendChecked(post(examBase + "/api/users/register", body));
    }

    /** Administrator only: creates an account from a single display name. */
    public void createUserAccount(String fullName, String login, String password, String role) {
        String name = fullName == null ? "" : fullName.trim();
        String firstName;
        String lastName;
        int space = name.indexOf(' ');
        if (space > 0) {
            firstName = name.substring(0, space).trim();
            lastName = name.substring(space + 1).trim();
        } else {
            firstName = name;
            lastName = "";
        }

        ObjectNode body = mapper.createObjectNode();
        body.put("firstName", firstName);
        body.put("lastName", lastName);
        body.put("email", login == null ? "" : login.trim());
        body.put("password", password);
        body.put("role", role == null ? "STUDENT" : role.trim().toUpperCase(java.util.Locale.ROOT));
        sendChecked(post(examBase + "/api/users/register", body));
    }

    public List<JsonNode> listExams() {
        HttpRequest request = addAuth(HttpRequest.newBuilder(URI.create(examBase + "/api/exams"))
                .timeout(Duration.ofSeconds(5))
                .GET())
                .build();
        JsonNode root = readBody(sendChecked(request));
        List<JsonNode> result = new ArrayList<>();
        if (root.isArray()) {
            for (JsonNode item : root) {
                result.add(item);
            }
        }
        System.out.println("=== CE QUE LE BACKEND ENVOIE ===");
        System.out.println(root.toPrettyString());
        System.out.println("================================");
        return result;
    }

    public void publishExam(long examId) {
        sendChecked(post(examBase + "/api/exams/" + examId + "/publish", null));
    }
    public JsonNode fetchExam(long examId) {
        HttpRequest request = addAuth(HttpRequest.newBuilder(URI.create(examBase + "/api/exams/" + examId))
                .timeout(Duration.ofSeconds(5))
                .GET())
                .build();
        return readBody(sendChecked(request));
    }

    public JsonNode fetchQuestions() {
        HttpRequest request = addAuth(HttpRequest.newBuilder(URI.create(questionBase + "/api/questions"))
                .timeout(Duration.ofSeconds(5))
                .GET())
                .build();
        return readBody(sendChecked(request));
    }

    public long createDemoExam(int durationMinutes) {
        return createAndPublishExam("Custom Examination", durationMinutes, null);
    }

    public long createQuestion(ObjectNode questionPayload) {
        JsonNode created = readBody(sendChecked(post(questionBase + "/api/questions", questionPayload)));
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
        body.put("title", (title == null || title.isBlank()) ? "Examination" : title.trim());
        body.put("startTime", startTime.toString());
        body.put("endTime", endTime.toString());
        body.put("durationMinutes", durationMinutes);

        List<JsonNode> sourcePool;
        if (candidates != null) {
            sourcePool = new ArrayList<>(candidates);
        } else {
            sourcePool = new ArrayList<>();
            JsonNode questions = fetchQuestions();
            if (questions.isArray()) {
                for (JsonNode q : questions) {
                    sourcePool.add(q);
                }
            }
        }

        String normalizedTag = tag == null ? "" : tag.trim().toLowerCase(java.util.Locale.ROOT);
        if (!normalizedTag.isEmpty() && !"general".equals(normalizedTag)) {
            List<JsonNode> tagFiltered = new ArrayList<>();
            for (JsonNode q : sourcePool) {
                String qTag = q.path("tag").asText("").trim().toLowerCase(java.util.Locale.ROOT);
                if (normalizedTag.equals(qTag)) {
                    tagFiltered.add(q);
                }
            }
            sourcePool = tagFiltered;
        }

        if (sourcePool.isEmpty()) {
            throw new IllegalArgumentException("No questions available matching the selected item type or topic tag.");
        }

        java.util.Random rng = new java.util.Random(seed);
        ArrayNode questionIds = body.putArray("questionIds");
        java.util.Set<Long> chosenIds = new java.util.LinkedHashSet<>();

        if (quotasByDifficulty != null && !quotasByDifficulty.isEmpty()) {
            for (Map.Entry<String, Integer> entry : quotasByDifficulty.entrySet()) {
                String diff = entry.getKey() == null ? "" : entry.getKey().trim().toUpperCase(java.util.Locale.ROOT);
                int quota = entry.getValue() == null ? 0 : Math.max(0, entry.getValue());
                if (quota == 0) {
                    continue;
                }
                List<Long> matchingDiffIds = new ArrayList<>();
                for (JsonNode q : sourcePool) {
                    if (q != null && q.hasNonNull("id")) {
                        long qId = q.get("id").asLong();
                        String qDiff = q.path("difficulty").asText("").trim().toUpperCase(java.util.Locale.ROOT);
                        if (!chosenIds.contains(qId) && (diff.isEmpty() || diff.equals(qDiff))) {
                            matchingDiffIds.add(qId);
                        }
                    }
                }
                java.util.Collections.shuffle(matchingDiffIds, rng);
                for (int i = 0; i < Math.min(quota, matchingDiffIds.size()); i++) {
                    chosenIds.add(matchingDiffIds.get(i));
                }
            }
        }

        // If quotas didn't pick anything (e.g., all 0), include available pool questions deterministically with seed
        if (chosenIds.isEmpty()) {
            List<Long> fallbackIds = new ArrayList<>();
            for (JsonNode q : sourcePool) {
                if (q != null && q.hasNonNull("id")) {
                    fallbackIds.add(q.get("id").asLong());
                }
            }
            java.util.Collections.shuffle(fallbackIds, rng);
            int count = Math.min(5, fallbackIds.size());
            for (int i = 0; i < count; i++) {
                chosenIds.add(fallbackIds.get(i));
            }
        }

        for (Long id : chosenIds) {
            questionIds.add(id);
        }

        long id = readBody(sendChecked(post(examBase + "/api/exams", body))).get("id").asLong();
        sendChecked(post(examBase + "/api/exams/" + id + "/publish", null));
        return id;
    }

    public SessionInfo startSession(long examId, long studentId) {
        ObjectNode body = mapper.createObjectNode();
        body.put("examId", examId);
        body.put("studentId", studentId);
        return toSession(readBody(sendChecked(post(examBase + "/api/exams/sessions", body))));
    }

    public void saveAnswer(long sessionId, long questionId, String value) {
        ObjectNode body = mapper.createObjectNode();
        body.put("value", value);
        HttpRequest request = addAuth(HttpRequest.newBuilder(URI.create(
                        examBase + "/api/exams/sessions/" + sessionId + "/answers/" + questionId))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(write(body))))
                .build();
        sendChecked(request);
    }

    public void submit(long sessionId) {
        sendChecked(post(examBase + "/api/exams/sessions/" + sessionId + "/submit", null));
    }

    public Optional<ResultInfo> fetchResult(long sessionId) {
        HttpRequest request = addAuth(HttpRequest.newBuilder(URI.create(gradingBase + "/api/results/" + sessionId))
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
        HttpRequest request = addAuth(HttpRequest.newBuilder(URI.create(gradingBase + "/api/results?examId=" + encoded))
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
        HttpRequest request = addAuth(HttpRequest.newBuilder(URI.create(gradingBase + "/api/results/exams/" + examId + "/export.csv"))
                .timeout(Duration.ofSeconds(10))
                .GET())
                .build();
        return sendChecked(request).body();
    }

    private static String trimTrailingSlash(String url) {
        return url != null && url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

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
            System.out.println("HTTP " + response.statusCode() + " from " + response.uri()
                    + " | Server: " + response.headers().firstValue("Server").orElse("<none>"));
            System.out.println("Body: " + response.body());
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
    public long createAndPublishExam(String title, int durationMinutes, List<Long> questionIds) {
        Instant now = Instant.now();
        ObjectNode body = mapper.createObjectNode();
        body.put("title", (title == null || title.isBlank()) ? "Custom Examination" : title.trim());
        body.put("startTime", now.minusSeconds(60).toString());
        body.put("endTime", now.plusSeconds(7 * 24 * 3600).toString());
        body.put("durationMinutes", durationMinutes);

        ArrayNode ids = body.putArray("questionIds");
        if (questionIds != null && !questionIds.isEmpty()) {
            for (Long qId : questionIds) {
                if (qId != null && qId > 0) {
                    ids.add(qId);
                }
            }
        } else {
            // Fallback: fetch existing questions instead of hardcoding [1, 2]
            JsonNode questions = fetchQuestions();
            if (questions.isArray()) {
                for (JsonNode q : questions) {
                    if (q.hasNonNull("id")) {
                        ids.add(q.get("id").asLong());
                    }
                }
            }
        }

        long id = readBody(sendChecked(post(examBase + "/api/exams", body))).get("id").asLong();
        sendChecked(post(examBase + "/api/exams/" + id + "/publish", null));
        return id;
    }
}