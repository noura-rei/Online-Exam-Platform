package exam_service.domain;

import java.time.Instant;
import java.util.List;

public class Exam {
    private Long id;
    private final String title;
    private final Instant startTime;
    private final Instant endTime;
    private final int durationMinutes;
    private final List<Long> questionIds;
    private ExamStatus status = ExamStatus.DRAFT;
    public Exam(Builder b){
        this.title = b.title;
        this.startTime = b.startTime;
        this.endTime = b.endTime;
        this.durationMinutes = b.durationMinutes;
        this.questionIds = b.questionIds;
    }
    public static Builder builder(){
        return new Builder();
    }
    public void publish(){
        if(questionIds.isEmpty()){
            throw new IllegalStateException("Cannot publish an exam without questions");
        }
        status = ExamStatus.PUBLISHED;
    }
    public boolean isOpenAt(Instant now){
        return status==ExamStatus.PUBLISHED && !now.isBefore(startTime) && !now.isAfter(endTime);
    }
    public void assignId(Long id){
        if(this.id!=null) throw new IllegalStateException("Id already assigned");
        this.id = id ;
    }
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public Instant getStartTime() { return startTime; }
    public Instant getEndTime() { return endTime; }
    public int getDurationMinutes() { return durationMinutes; }
    public List<Long> getQuestionIds() { return questionIds; }
    public ExamStatus getStatus() { return status; }

    public static class Builder{
        private String title;
        private Instant startTime;
        private Instant endTime;
        private int durationMinutes;
        private List<Long> questionIds = List.of();

        public Builder title(String title){this.title = title;return this;}
        public Builder startTime(Instant startTime) { this.startTime = startTime; return this; }
        public Builder endTime(Instant endTime) { this.endTime = endTime; return this; }
        public Builder durationMinutes(int minutes) { this.durationMinutes = minutes; return this; }
        public Builder questionIds(List<Long> ids) {
            this.questionIds = ids == null ? List.of() : List.copyOf(ids);
            return this;
        }
        public Exam build(){
            if(title==null || title.isBlank())throw new IllegalArgumentException("Title is required");
            if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
                throw new IllegalArgumentException("endTime must be after startTime");
            }
            if(durationMinutes<=0)  throw new IllegalArgumentException("duration must be positive");
            return new Exam(this);
        }
    }
    public static Exam rehydrate(Long id, String title, Instant startTime, Instant endTime,
                                 int durationMinutes, List<Long> questionIds, ExamStatus status) {
        Exam exam = builder()
                .title(title)
                .startTime(startTime)
                .endTime(endTime)
                .durationMinutes(durationMinutes)
                .questionIds(questionIds)
                .build();
        if (id != null) {
            exam.assignId(id);
        }
        exam.status = status;
        return exam;
    }
}
