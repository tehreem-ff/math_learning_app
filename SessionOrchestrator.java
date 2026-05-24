package com.mathapp.service;

import com.mathapp.db.DBService;
import com.mathapp.model.Answer;
import com.mathapp.model.Question;
import com.mathapp.model.Topic;
import com.mathapp.model.UserPerformance;
import com.mathapp.service.DifficultyManager.AdjustmentResult;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Logger;

public class SessionOrchestrator {

    private static final Logger LOGGER =
            Logger.getLogger(SessionOrchestrator.class.getName());

    // dependencies (delete this, NOOO I AM KIDDING)
    private final DBService         dbService         = new DBService();
    private final AIService         aiService         = new AIService();
    private final DifficultyManager difficultyManager = new DifficultyManager();

    // session state
    private int             userId;
    private Topic           currentTopic;
    private int             sessionId        = -1;
    private int             currentDifficulty;
    private Question        currentQuestion;
    private UserPerformance performance;

    private final List<Answer> answerHistory = new ArrayList<>();

    // session summary counters
    private int totalQuestions = 0;
    private int correctCount   = 0;


    public void start(int userId, Topic topic) {
        this.userId       = userId;
        this.currentTopic = topic;


        performance = dbService.getRecentPerformance(userId, topic.getTopicId());

        if (performance == null) {

            performance       = new UserPerformance(userId, topic.getTopicId());
            currentDifficulty = 1;
            LOGGER.info("No prior performance found — starting at difficulty 1.");
        } else {
            currentDifficulty = performance.getCurrentDifficulty();
            LOGGER.info("Loaded difficulty " + currentDifficulty
                    + " for user=" + userId
                    + " topic=" + topic.getName());
        }


        sessionId = dbService.createSession(
                userId,
                topic.getTopicId(),
                currentDifficulty);

        if (sessionId == -1) {
            throw new IllegalStateException(
                    "Failed to create DB session for user=" + userId
                            + " topic=" + topic.getName());
        }

        LOGGER.info("Session started → session_id=" + sessionId
                + "  difficulty=" + currentDifficulty);
    }

    public Question loadNextQuestion() {
        assertStarted();

        LOGGER.info("Requesting question from AI — topic=" + currentTopic.getName()
                + "  difficulty=" + currentDifficulty);


        Question question = aiService.generateQuestion(currentTopic, currentDifficulty);

        if (question == null) {
            LOGGER.warning("AIService returned null — question generation failed.");
            return null;
        }


        int questionId = dbService.cacheQuestion(question);
        if (questionId > 0) {
            question.setQuestionId(questionId);
        } else {
            LOGGER.warning("Question caching failed — proceeding without DB id.");
        }

        this.currentQuestion = question;
        LOGGER.info("Question ready → question_id=" + question.getQuestionId()
                + "  type=" + question.getQuestionType());

        return question;
    }




    public AnswerOutcome submitAnswer(String userAnswer) {
        assertStarted();

        if (currentQuestion == null) {
            throw new IllegalStateException(
                    "submitAnswer() called before loadNextQuestion().");
        }


        boolean correct = currentQuestion.isCorrect(userAnswer);


        Answer answer = new Answer(
                sessionId,
                currentQuestion.getQuestionId(),
                userAnswer,
                correct,
                0   // timeTakenSec — timer not yet wired :(
        );
        answerHistory.add(answer);

        boolean saved = dbService.saveQuestionAttempt(sessionId, answer);
        if (!saved) {
            LOGGER.warning("Failed to persist answer for question_id="
                    + currentQuestion.getQuestionId());
        }

        totalQuestions++;
        if (correct) correctCount++;


        AdjustmentResult adjustment =
                difficultyManager.adjustWithReason(answerHistory, currentDifficulty);

        int previousDifficulty = currentDifficulty;
        currentDifficulty      = adjustment.getNewDifficulty();


        dbService.updateDifficultyLevel(
                userId,
                currentTopic.getTopicId(),
                currentDifficulty);

        LOGGER.info("Answer submitted — correct=" + correct
                + "  difficulty: " + previousDifficulty
                + " → " + currentDifficulty);

        return new AnswerOutcome(
                correct,
                currentQuestion.getCorrectAnswer(),
                currentQuestion.getExplanation(),
                adjustment,
                currentDifficulty
        );
    }


    public double finish() {
        assertStarted();

        double scorePercent = totalQuestions == 0
                ? 0.0
                : (correctCount * 100.0) / totalQuestions;


        dbService.finalizeSession(sessionId, totalQuestions, correctCount);


        performance.applySession(
                correctCount,
                totalQuestions,
                scorePercent,
                LocalDateTime.now());

        dbService.savePerformance(performance);

        LOGGER.info("Session finished → session_id=" + sessionId
                + "  score=" + String.format("%.1f", scorePercent) + "%"
                + "  newDifficulty=" + performance.getCurrentDifficulty());

        return scorePercent;
    }



    public int             getCurrentDifficulty() { return currentDifficulty; }
    public int             getSessionId()         { return sessionId;         }
    public Topic           getCurrentTopic()      { return currentTopic;      }
    public int             getTotalQuestions()    { return totalQuestions;    }
    public int             getCorrectCount()      { return correctCount;      }
    public List<Answer>    getAnswerHistory()     {
        return Collections.unmodifiableList(answerHistory);
    }
    public UserPerformance getPerformance()       { return performance;       }



    private void assertStarted() {
        if (sessionId == -1) {
            throw new IllegalStateException(
                    "SessionOrchestrator.start() must be called first.");
        }
    }


    public static final class AnswerOutcome {

        private final boolean          correct;
        private final String           correctAnswer;
        private final String           explanation;
        private final AdjustmentResult difficultyAdjustment;
        private final int              newDifficulty;

        public AnswerOutcome(boolean          correct,
                             String           correctAnswer,
                             String           explanation,
                             AdjustmentResult difficultyAdjustment,
                             int              newDifficulty) {
            this.correct              = correct;
            this.correctAnswer        = correctAnswer;
            this.explanation          = explanation;
            this.difficultyAdjustment = difficultyAdjustment;
            this.newDifficulty        = newDifficulty;
        }

        public boolean          isCorrect()             { return correct;              }
        public String           getCorrectAnswer()      { return correctAnswer;        }
        public String           getExplanation()        { return explanation;          }
        public AdjustmentResult getDifficultyAdjustment(){ return difficultyAdjustment;}
        public int              getNewDifficulty()      { return newDifficulty;        }
    }
}