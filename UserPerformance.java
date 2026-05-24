package com.mathapp.model;

import java.time.LocalDateTime;

public class UserPerformance {

    private int           perfId;
    private int           userId;
    private int           topicId;
    private int           currentDifficulty;   // 1–5, drives next session
    private int           sessionsCompleted;
    private int           totalAnswered;
    private int           totalCorrect;
    private double        avgScorePercent;      // 0.00–100.00
    private LocalDateTime lastSessionAt;


    public UserPerformance() {}

    // full constructor: use when loading from DB

    public UserPerformance(int           perfId,
                           int           userId,
                           int           topicId,
                           int           currentDifficulty,
                           int           sessionsCompleted,
                           int           totalAnswered,
                           int           totalCorrect,
                           double        avgScorePercent,
                           LocalDateTime lastSessionAt) {

        this.perfId            = perfId;
        this.userId            = userId;
        this.topicId           = topicId;
        this.currentDifficulty = currentDifficulty;
        this.sessionsCompleted = sessionsCompleted;
        this.totalAnswered     = totalAnswered;
        this.totalCorrect      = totalCorrect;
        this.avgScorePercent   = avgScorePercent;
        this.lastSessionAt     = lastSessionAt;
    }

    public UserPerformance(int userId, int topicId) {
        this.userId            = userId;
        this.topicId           = topicId;
        this.currentDifficulty = 1;
        this.sessionsCompleted = 0;
        this.totalAnswered     = 0;
        this.totalCorrect      = 0;
        this.avgScorePercent   = 0.0;
    }



    public double computeAccuracy() {
        if (totalAnswered == 0) return 0.0;
        return (totalCorrect * 100.0) / totalAnswered;
    }


    public void applySession(int           sessionCorrect,
                             int           sessionTotal,
                             double        sessionScore,
                             LocalDateTime completedAt) {

        sessionsCompleted++;
        totalAnswered  += sessionTotal;
        totalCorrect   += sessionCorrect;
        lastSessionAt   = completedAt;

        // recalculate rolling average score across all sessions
        avgScorePercent = (totalAnswered == 0)
                ? 0.0
                : (totalCorrect * 100.0) / totalAnswered;

        // adaptive difficulty adjustment
        if (sessionScore >= 80.0) {
            currentDifficulty = Math.min(currentDifficulty + 1, 5);
        } else if (sessionScore <= 40.0) {
            currentDifficulty = Math.max(currentDifficulty - 1, 1);
        }
        // 41–79 % → difficulty unchanged
    }


    public String getDifficultyLabel() {
        return switch (currentDifficulty) {
            case 1  -> "Beginner";
            case 2  -> "Easy";
            case 3  -> "Intermediate";
            case 4  -> "Hard";
            case 5  -> "Expert";
            default -> "Unknown";
        };
    }

    // g and s

    public int getPerfId() {
        return perfId;
    }

    public void setPerfId(int perfId) {
        this.perfId = perfId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getTopicId() {
        return topicId;
    }

    public void setTopicId(int topicId) {
        this.topicId = topicId;
    }

    public int getCurrentDifficulty() {
        return currentDifficulty;
    }

    public void setCurrentDifficulty(int currentDifficulty) {
        if (currentDifficulty < 1 || currentDifficulty > 5) {
            throw new IllegalArgumentException("Difficulty must be between 1 and 5.");
        }
        this.currentDifficulty = currentDifficulty;
    }

    public int getSessionsCompleted() {
        return sessionsCompleted;
    }

    public void setSessionsCompleted(int sessionsCompleted) {
        this.sessionsCompleted = sessionsCompleted;
    }

    public int getTotalAnswered() {
        return totalAnswered;
    }

    public void setTotalAnswered(int totalAnswered) {
        this.totalAnswered = totalAnswered;
    }

    public int getTotalCorrect() {
        return totalCorrect;
    }

    public void setTotalCorrect(int totalCorrect) {
        this.totalCorrect = totalCorrect;
    }

    public double getAvgScorePercent() {
        return avgScorePercent;
    }

    public void setAvgScorePercent(double avgScorePercent) {
        this.avgScorePercent = avgScorePercent;
    }

    public LocalDateTime getLastSessionAt() {
        return lastSessionAt;
    }

    public void setLastSessionAt(LocalDateTime lastSessionAt) {
        this.lastSessionAt = lastSessionAt;
    }


    //uUtilities

    @Override
    public String toString() {
        return "UserPerformance{" +
                "userId="             + userId             +
                ", topicId="          + topicId            +
                ", difficulty="       + currentDifficulty  +
                " (" + getDifficultyLabel() + ")"          +
                ", sessions="         + sessionsCompleted  +
                ", accuracy="         + String.format("%.1f", computeAccuracy()) + "%" +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UserPerformance)) return false;
        UserPerformance other = (UserPerformance) o;
        return userId == other.userId && topicId == other.topicId;
    }

    @Override
    public int hashCode() {
        return 31 * Integer.hashCode(userId) + Integer.hashCode(topicId);
    }
}