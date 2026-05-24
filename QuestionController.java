package com.mathapp.controller;

import com.mathapp.model.Question;
import com.mathapp.model.SessionResult;
import com.mathapp.service.SessionOrchestrator;
import com.mathapp.service.SessionOrchestrator.AnswerOutcome;
import com.mathapp.util.LaTeXRenderer;
import com.mathapp.util.SceneManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;

public class QuestionController {

    @FXML private Label     lblTopicAndDifficulty;
    @FXML private Button    btnBack;
    @FXML private TextArea  taQuestion;
    @FXML private VBox      mathPane;

    // for the mcqs
    @FXML private VBox        mcqPanel;
    @FXML private ToggleGroup mcqToggleGroup;
    @FXML private RadioButton rbA;
    @FXML private RadioButton rbB;
    @FXML private RadioButton rbC;
    @FXML private RadioButton rbD;

    // input
    @FXML private VBox      inputPanel;
    @FXML private TextField tfAnswer;

    // submit and feedback
    @FXML private Button    btnSubmit;
    @FXML private Separator separatorFeedback;
    @FXML private VBox      feedbackPanel;
    @FXML private Label     lblResult;
    @FXML private TextArea  taExplanation;
    @FXML private Label     lblDifficultyChange;
    @FXML private Button    btnNextQuestion;
    @FXML private Button    btnFinishSession;
    @FXML private Button    btnChangeTopic;

    private SessionOrchestrator orchestrator;
    private Question            currentQuestion;

    //TopicController calls init
    //guess what init says?
    //init:
    public void init(SessionOrchestrator orchestrator, Question question) {
        this.orchestrator = orchestrator;
        renderQuestion(question);
    }



    private void renderQuestion(Question question) {
        if (question == null) {
            taQuestion.setText("Failed to load question. Please go back and try again.");
            btnSubmit.setDisable(true);
            return;
        }

        this.currentQuestion = question;

        // header
        lblTopicAndDifficulty.setText(
                orchestrator.getCurrentTopic().getName()
                        + "  |  Difficulty: "
                        + orchestrator.getCurrentDifficulty() + " / 5"
                        + "  |  Q" + (orchestrator.getTotalQuestions() + 1));

        //question body
        String text = question.getQuestionText();

        if (looksLikeLaTeX(text)) {
            setVisible(taQuestion, false);
            LaTeXRenderer.renderInto(mathPane, text, 26f);
            setVisible(mathPane, true);
        } else {
            mathPane.getChildren().clear();
            setVisible(mathPane, false);
            setVisible(taQuestion, true);
            taQuestion.setText(text);
        }

        // answer input
        if (question.isMCQ()) {
            populateMCQ(question);
        } else {
            showInputPanel();
        }

        hideFeedback();
        btnSubmit.setDisable(false);
    }

    //submit answer
    @FXML
    private void onSubmit() {
        String userAnswer = collectAnswer();

        if (userAnswer == null || userAnswer.isBlank()) {
            showAlert("No answer", "Please select or enter an answer.");
            return;
        }

        btnSubmit.setDisable(true);

        AnswerOutcome outcome = orchestrator.submitAnswer(userAnswer);
        showFeedback(outcome);
    }

    //next question, please
    @FXML
    private void onNextQuestion() {
        hideFeedback();
        btnNextQuestion.setDisable(true);
        taQuestion.setText("Loading…");
        mathPane.getChildren().clear();

        Thread worker = new Thread(() -> {
            Question next = orchestrator.loadNextQuestion();
            Platform.runLater(() -> {
                btnNextQuestion.setDisable(false);
                renderQuestion(next);
            });
        }, "next-question-thread");

        worker.setDaemon(true);
        worker.start();
    }

    // finish session
    // goes to the result screen

    @FXML
    private void onFinishSession() {
        if (orchestrator == null) {
            SceneManager.switchTo("topic");
            return;
        }

        double score = orchestrator.finish();

        SessionResult result = new SessionResult(
                orchestrator.getSessionId(),
                orchestrator.getCurrentTopic().getName(),
                orchestrator.getCorrectCount(),
                orchestrator.getTotalQuestions(),
                score,
                orchestrator.getCurrentDifficulty(),
                LocalDateTime.now()
        );

        SceneManager.switchTo("result",
                (ResultController ctrl) -> ctrl.init(result));
    }

    // back

    @FXML
    private void onBack() {
        if (orchestrator != null && orchestrator.getTotalQuestions() > 0) {
            double score = orchestrator.finish();
            showFinishAlert(score);
        }
        SceneManager.switchTo("topic");
    }

    // mcq and input panel helpers here:

    private void populateMCQ(Question q) {
        mcqToggleGroup.selectToggle(null);
        rbA.setText("A)  " + safe(q.getOptionA()));
        rbB.setText("B)  " + safe(q.getOptionB()));
        rbC.setText("C)  " + safe(q.getOptionC()));
        rbD.setText("D)  " + safe(q.getOptionD()));
        setVisible(mcqPanel,   true);
        setVisible(inputPanel, false);
    }

    private void showInputPanel() {
        tfAnswer.clear();
        setVisible(inputPanel, true);
        setVisible(mcqPanel,   false);
    }

    private String collectAnswer() {
        if (currentQuestion.isMCQ()) {
            RadioButton sel = (RadioButton) mcqToggleGroup.getSelectedToggle();
            if (sel == null) return null;
            return sel.getText().substring(0, 1);   // "A", "B", "C", "D"
        } else {
            return tfAnswer.getText().trim();
        }
    }

    // feedback display

    private void showFeedback(AnswerOutcome outcome) {
        if (outcome.isCorrect()) {
            lblResult.setText("✓  Correct!");
            lblResult.setStyle("-fx-font-size:16px; -fx-font-weight:bold;"
                    + "-fx-text-fill:green;");
        } else {
            lblResult.setText("✗  Incorrect.  Answer: "
                    + outcome.getCorrectAnswer());
            lblResult.setStyle("-fx-font-size:16px; -fx-font-weight:bold;"
                    + "-fx-text-fill:red;");
        }

        taExplanation.setText(safe(outcome.getExplanation()));

        String diffMsg = outcome.getDifficultyAdjustment().toUserMessage();
        lblDifficultyChange.setText(diffMsg);
        setVisible(lblDifficultyChange, !diffMsg.isBlank());

        lblTopicAndDifficulty.setText(
                orchestrator.getCurrentTopic().getName()
                        + "  |  Difficulty: "
                        + outcome.getNewDifficulty() + " / 5"
                        + "  |  Q" + orchestrator.getTotalQuestions());

        setVisible(separatorFeedback, true);
        setVisible(feedbackPanel,     true);
    }

    private void hideFeedback() {
        setVisible(separatorFeedback, false);
        setVisible(feedbackPanel,     false);
        lblResult.setText("");
        taExplanation.setText("");
        lblDifficultyChange.setText("");
    }

    // utilities

    private void setVisible(javafx.scene.Node node, boolean v) {
        node.setVisible(v);
        node.setManaged(v);
    }

    private boolean looksLikeLaTeX(String text) {
        if (text == null) return false;
        return text.contains("\\")
                || (text.contains("$") && text.indexOf("$") != text.lastIndexOf("$"));
    }

    private String safe(String s) { return s != null ? s : ""; }

    private void showAlert(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.WARNING);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }

    private void showFinishAlert(double score) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle("Session Complete");
        a.setHeaderText("Good work!");
        a.setContentText(
                "Score: " + orchestrator.getCorrectCount()
                        + " / " + orchestrator.getTotalQuestions()
                        + "  (" + String.format("%.1f", score) + "%)");
        a.showAndWait();
    }
}
