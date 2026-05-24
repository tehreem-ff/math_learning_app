package com.mathapp.service;

import com.mathapp.db.DBService;
import com.mathapp.model.Question;
import com.mathapp.model.Topic;

import java.util.logging.Logger;


public class QuestionService {

    private static final Logger LOGGER =
            Logger.getLogger(QuestionService.class.getName());

    private final AIService  aiService  = new AIService();
    private final DBService  dbService  = new DBService();

    public Question fetchQuestion(Topic topic, int difficulty) {
        if (topic == null) throw new IllegalArgumentException("Topic must not be null.");

        LOGGER.info("Fetching question: topic=" + topic.getName()
                + "  difficulty=" + difficulty);

        // call AI
        Question question = aiService.generateQuestion(topic, difficulty);
        if (question == null) {
            LOGGER.warning("AI returned null for topic=" + topic.getName());
            return null;
        }

        // cache in DB so answers can reference question_id
        int questionId = dbService.cacheQuestion(question);
        if (questionId > 0) {
            question.setQuestionId(questionId);
            LOGGER.info("Question cached with id=" + questionId);
        } else {
            LOGGER.warning("Failed to cache question — answers may not persist.");
        }

        return question;
    }
}
