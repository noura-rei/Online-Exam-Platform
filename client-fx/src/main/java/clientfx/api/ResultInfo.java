package clientfx.api;

import java.util.List;

public record ResultInfo(long sessionId, double totalScore, double maxScore, List<QuestionScore> questions) {}