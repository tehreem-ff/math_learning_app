package com.mathapp.db;

import com.mathapp.model.Answer;
import com.mathapp.model.Question;
import com.mathapp.model.UserPerformance;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;


public class DBService {

    private static final Logger LOGGER =
            Logger.getLogger(DBService.class.getName());

    private final DBConnection db = DBConnection.getInstance();

    public boolean saveQuestionAttempt(int sessionId, Answer answer) {

        int questionId = answer.getQuestionId();
        if (questionId == 0) {
            LOGGER.warning("saveQuestionAttempt: answer has no questionId. Skipping.");
            return false;
        }

        String sql = """
                INSERT INTO session_answers
                    (session_id, question_id, user_answer,
                     is_correct, time_taken_sec, answered_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        Connection conn = null;
        try {
            conn = db.getConnection();

            try (PreparedStatement ps = conn.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS)) {

                ps.setInt    (1, sessionId);
                ps.setInt    (2, questionId);
                ps.setString (3, answer.getUserAnswer());
                ps.setBoolean(4, answer.isCorrect());
                ps.setInt    (5, answer.getTimeTakenSec());
                ps.setTimestamp(6, toTimestamp(answer.getAnsweredAt()));

                int rows = ps.executeUpdate();

                if (rows > 0) {

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            answer.setAnswerId(keys.getInt(1));
                        }
                    }
                    LOGGER.info("Saved attempt → answer_id=" + answer.getAnswerId()
                            + "  correct=" + answer.isCorrect());
                    return true;
                }

            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "saveQuestionAttempt failed", e);
        } finally {
            db.releaseConnection(conn);
        }

        return false;
    }

    public int cacheQuestion(Question question) {
        String sql = """
                INSERT INTO questions
                    (topic_id, difficulty, question_type, question_text,
                     option_a, option_b, option_c, option_d,
                     correct_answer, explanation, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        Connection conn = null;
        try {
            conn = db.getConnection();

            try (PreparedStatement ps = conn.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS)) {

                ps.setInt   (1,  question.getTopicId());
                ps.setInt   (2,  question.getDifficulty());
                ps.setString(3,  question.getQuestionType().name().toLowerCase());
                ps.setString(4,  question.getQuestionText());
                ps.setString(5,  question.getOptionA());
                ps.setString(6,  question.getOptionB());
                ps.setString(7,  question.getOptionC());
                ps.setString(8,  question.getOptionD());
                ps.setString(9,  question.getCorrectAnswer());
                ps.setString(10, question.getExplanation());
                ps.setTimestamp(11, toTimestamp(
                        question.getCreatedAt() != null
                                ? question.getCreatedAt()
                                : LocalDateTime.now()));

                int rows = ps.executeUpdate();
                if (rows > 0) {
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            int id = keys.getInt(1);
                            question.setQuestionId(id);
                            LOGGER.info("Cached question → question_id=" + id);
                            return id;
                        }
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "cacheQuestion failed", e);
        } finally {
            db.releaseConnection(conn);
        }

        return 0;
    }


    public UserPerformance getRecentPerformance(int userId, int topicId) {
        String sql = """
                SELECT perf_id, user_id, topic_id,
                       current_difficulty, sessions_completed,
                       total_answered, total_correct,
                       avg_score_percent, last_session_at
                FROM   user_topic_performance
                WHERE  user_id  = ?
                  AND  topic_id = ?
                LIMIT  1
                """;

        Connection conn = null;
        try {
            conn = db.getConnection();

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.setInt(2, topicId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return mapPerformance(rs);
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE,
                    "getRecentPerformance failed (userId=" + userId
                            + ", topicId=" + topicId + ")", e);
        } finally {
            db.releaseConnection(conn);
        }

        return null;   // caller must handle first-time case
    }

    public List<Double> getRecentSessionScores(int userId,
                                               int topicId,
                                               int limit) {
        String sql = """
                SELECT score_percent
                FROM   sessions
                WHERE  user_id   = ?
                  AND  topic_id  = ?
                  AND  completed_at IS NOT NULL
                ORDER  BY completed_at DESC
                LIMIT  ?
                """;

        List<Double> scores = new ArrayList<>();
        Connection conn = null;

        try {
            conn = db.getConnection();

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.setInt(2, topicId);
                ps.setInt(3, limit);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        scores.add(rs.getDouble("score_percent"));
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "getRecentSessionScores failed", e);
        } finally {
            db.releaseConnection(conn);
        }

        LOGGER.info("Fetched " + scores.size() + " recent scores for "
                + "user=" + userId + " topic=" + topicId);
        return scores;
    }


    public boolean updateDifficultyLevel(int userId,
                                         int topicId,
                                         int newDifficulty) {
        if (newDifficulty < 1 || newDifficulty > 5) {
            throw new IllegalArgumentException(
                    "Difficulty must be 1–5, got: " + newDifficulty);
        }

        String sql = """
                UPDATE user_topic_performance
                SET    current_difficulty = ?
                WHERE  user_id  = ?
                  AND  topic_id = ?
                """;

        Connection conn = null;
        try {
            conn = db.getConnection();

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, newDifficulty);
                ps.setInt(2, userId);
                ps.setInt(3, topicId);

                int rows = ps.executeUpdate();

                if (rows > 0) {
                    LOGGER.info("Difficulty updated → userId=" + userId
                            + " topicId=" + topicId
                            + " newDifficulty=" + newDifficulty);
                    return true;
                } else {
                    LOGGER.warning("updateDifficultyLevel: no row matched "
                            + "userId=" + userId + " topicId=" + topicId
                            + " — inserting default record first.");
                    return insertDefaultPerformance(userId, topicId, newDifficulty);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "updateDifficultyLevel failed", e);
        } finally {
            db.releaseConnection(conn);
        }

        return false;
    }

    public boolean savePerformance(UserPerformance perf) {
        String sql = """
                INSERT INTO user_topic_performance
                    (user_id, topic_id, current_difficulty,
                     sessions_completed, total_answered, total_correct,
                     avg_score_percent, last_session_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    current_difficulty  = VALUES(current_difficulty),
                    sessions_completed  = VALUES(sessions_completed),
                    total_answered      = VALUES(total_answered),
                    total_correct       = VALUES(total_correct),
                    avg_score_percent   = VALUES(avg_score_percent),
                    last_session_at     = VALUES(last_session_at)
                """;

        Connection conn = null;
        try {
            conn = db.getConnection();

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt   (1, perf.getUserId());
                ps.setInt   (2, perf.getTopicId());
                ps.setInt   (3, perf.getCurrentDifficulty());
                ps.setInt   (4, perf.getSessionsCompleted());
                ps.setInt   (5, perf.getTotalAnswered());
                ps.setInt   (6, perf.getTotalCorrect());
                ps.setDouble(7, perf.getAvgScorePercent());
                ps.setTimestamp(8, toTimestamp(perf.getLastSessionAt()));

                int rows = ps.executeUpdate();
                LOGGER.info("savePerformance: " + rows + " row(s) affected "
                        + "for userId=" + perf.getUserId());
                return rows > 0;
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "savePerformance failed", e);
        } finally {
            db.releaseConnection(conn);
        }

        return false;
    }


   // session helpers
    public int createSession(int userId, int topicId, int difficulty) {
        String sql = """
                INSERT INTO sessions
                    (user_id, topic_id, difficulty, started_at)
                VALUES (?, ?, ?, ?)
                """;

        Connection conn = null;
        try {
            conn = db.getConnection();

            try (PreparedStatement ps = conn.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS)) {

                ps.setInt      (1, userId);
                ps.setInt      (2, topicId);
                ps.setInt      (3, difficulty);
                ps.setTimestamp(4, toTimestamp(LocalDateTime.now()));

                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        int sessionId = keys.getInt(1);
                        LOGGER.info("Session created → session_id=" + sessionId);
                        return sessionId;
                    }
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "createSession failed", e);
        } finally {
            db.releaseConnection(conn);
        }

        return -1;
    }


    public boolean finalizeSession(int    sessionId,
                                   int    totalQuestions,
                                   int    correctCount) {

        double scorePercent = totalQuestions == 0
                ? 0.0
                : (correctCount * 100.0) / totalQuestions;

        String sql = """
                UPDATE sessions
                SET    total_questions = ?,
                       correct_count   = ?,
                       score_percent   = ?,
                       completed_at    = ?
                WHERE  session_id = ?
                """;

        Connection conn = null;
        try {
            conn = db.getConnection();

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt      (1, totalQuestions);
                ps.setInt      (2, correctCount);
                ps.setDouble   (3, scorePercent);
                ps.setTimestamp(4, toTimestamp(LocalDateTime.now()));
                ps.setInt      (5, sessionId);

                int rows = ps.executeUpdate();
                LOGGER.info("Session finalized → session_id=" + sessionId
                        + "  score=" + String.format("%.1f", scorePercent) + "%");
                return rows > 0;
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "finalizeSession failed", e);
        } finally {
            db.releaseConnection(conn);
        }

        return false;
    }

    private UserPerformance mapPerformance(ResultSet rs) throws SQLException {
        Timestamp lastSessionTs = rs.getTimestamp("last_session_at");

        return new UserPerformance(
                rs.getInt   ("perf_id"),
                rs.getInt   ("user_id"),
                rs.getInt   ("topic_id"),
                rs.getInt   ("current_difficulty"),
                rs.getInt   ("sessions_completed"),
                rs.getInt   ("total_answered"),
                rs.getInt   ("total_correct"),
                rs.getDouble("avg_score_percent"),
                lastSessionTs != null
                        ? lastSessionTs.toLocalDateTime()
                        : null
        );
    }

    private boolean insertDefaultPerformance(int userId,
                                             int topicId,
                                             int difficulty) {
        String sql = """
                INSERT IGNORE INTO user_topic_performance
                    (user_id, topic_id, current_difficulty)
                VALUES (?, ?, ?)
                """;

        Connection conn = null;
        try {
            conn = db.getConnection();

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.setInt(2, topicId);
                ps.setInt(3, difficulty);

                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "insertDefaultPerformance failed", e);
        } finally {
            db.releaseConnection(conn);
        }

        return false;
    }

    private Timestamp toTimestamp(LocalDateTime ldt) {
        return ldt != null ? Timestamp.valueOf(ldt) : null;
    }
}