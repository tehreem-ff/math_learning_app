package com.mathapp.model;

import java.time.LocalDateTime;


public class SessionResult {

    private int           sessionId;
    private String        topicName;
    private int           correctCount;
    private int           totalQuestions;
    private double        scorePercent;
    private int           finalDifficulty;
    private LocalDateTime completedAt;

    public SessionResult() {}

    public SessionResult(int           sessionId,
                         String        topicName,
                         int           correctCount,
                         int           totalQuestions,
                         double        scorePercent,
                         int           finalDifficulty,
                         LocalDateTime completedAt) {
        this.sessionId       = sessionId;
        this.topicName       = topicName;
        this.correctCount    = correctCount;
        this.totalQuestions  = totalQuestions;
        this.scorePercent    = scorePercent;
        this.finalDifficulty = finalDifficulty;
        this.completedAt     = completedAt;
    }

    public String getGrade() {
        if (scorePercent >= 90) return "A";
        if (scorePercent >= 80) return "B";
        if (scorePercent >= 70) return "C";
        if (scorePercent >= 60) return "D";
        return "F";
    }

    public String getMotivationalMessage() {
        if (scorePercent >= 90) return "COOOOOOOL! Seems like you've mastered this topic ;)";
        if (scorePercent >= 70) return "Working hard, I see. Keep it up!";
        if (scorePercent >= 50) return "Good effort but you gotta LOCK IN twin!!";
        return "Don't give up. Be like batman: 'I can do this all day'";
    }

    // getters n' setters
    public int           getSessionId()        { return sessionId;       }
    public void          setSessionId(int v)   { sessionId = v;          }
    public String        getTopicName()        { return topicName;       }
    public void          setTopicName(String v){ topicName = v;          }
    public int           getCorrectCount()     { return correctCount;    }
    public void          setCorrectCount(int v){ correctCount = v;       }
    public int           getTotalQuestions()   { return totalQuestions;  }
    public void          setTotalQuestions(int v){ totalQuestions = v;   }
    public double        getScorePercent()     { return scorePercent;    }
    public void          setScorePercent(double v){ scorePercent = v;    }
    public int           getFinalDifficulty()  { return finalDifficulty; }
    public void          setFinalDifficulty(int v){ finalDifficulty = v; }
    public LocalDateTime getCompletedAt()      { return completedAt;     }
    public void          setCompletedAt(LocalDateTime v){ completedAt = v; }
}
