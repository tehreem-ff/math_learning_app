package com.mathapp.model;

import java.time.LocalDateTime;


public class Answer {

    private int           answerId;
    private int           sessionId;
    private int           questionId;
    private String        userAnswer;
    private boolean       correct;
    private int           timeTakenSec;     // seconds spent on this question
    private LocalDateTime answeredAt;


    public Answer() {}

    // when recording an answer during a live session
    public Answer(int     sessionId,
                  int     questionId,
                  String  userAnswer,
                  boolean correct,
                  int     timeTakenSec) {

        this.sessionId    = sessionId;
        this.questionId   = questionId;
        this.userAnswer   = userAnswer;
        this.correct      = correct;
        this.timeTakenSec = timeTakenSec;
        this.answeredAt   = LocalDateTime.now();
    }

    // when loading an answer back from the database
    public Answer(int           answerId,
                  int           sessionId,
                  int           questionId,
                  String        userAnswer,
                  boolean       correct,
                  int           timeTakenSec,
                  LocalDateTime answeredAt) {

        this.answerId     = answerId;
        this.sessionId    = sessionId;
        this.questionId   = questionId;
        this.userAnswer   = userAnswer;
        this.correct      = correct;
        this.timeTakenSec = timeTakenSec;
        this.answeredAt   = answeredAt;
    }

// getters, setters (classic java)

    public int           getAnswerId()     { return answerId;     }
    public void          setAnswerId(int v){ this.answerId = v;   }

    public int           getSessionId()    { return sessionId;    }
    public void          setSessionId(int v){ this.sessionId = v; }

    public int           getQuestionId()   { return questionId;   }
    public void          setQuestionId(int v){ this.questionId = v; }

    public String        getUserAnswer()   { return userAnswer;   }
    public void          setUserAnswer(String v){ this.userAnswer = v; }

    public boolean       isCorrect()       { return correct;      }
    public void          setCorrect(boolean v){ this.correct = v; }

    public int           getTimeTakenSec() { return timeTakenSec; }
    public void          setTimeTakenSec(int v){ this.timeTakenSec = v; }

    public LocalDateTime getAnsweredAt()   { return answeredAt;   }
    public void          setAnsweredAt(LocalDateTime v){ this.answeredAt = v; }

    // utility

    @Override
    public String toString() {
        return "Answer{" +
                "questionId=" + questionId   +
                ", correct="  + correct      +
                ", time="     + timeTakenSec + "s" +
                '}';
    }
}