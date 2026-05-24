package com.mathapp.controller;

import com.mathapp.model.Topic;
import com.mathapp.service.SessionOrchestrator;
import com.mathapp.util.SceneManager;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

public class TopicController {


    @FXML private Button btnAlgebra;
    @FXML private Button btnCalculus;
    @FXML private Button btnTrigonometry;
    @FXML private Button btnStatistics;
    @FXML private Button btnGeometry;
    @FXML private Button btnHistory;
    @FXML private Label  lblStatus;

    // yes i know i dont have a login system yet :(
    // hence the hardcoded user id:
    private static final int CURRENT_USER_ID = 1;

    // topic registry
    private static final Topic[] TOPICS = {
            new Topic(1, "Algebra",       "Equations, inequalities, polynomials"),
            new Topic(2, "Calculus",      "Limits, derivatives, integrals"),
            new Topic(3, "Trigonometry",  "Angles, identities, wave functions"),
            new Topic(4, "Statistics",    "Probability, distributions, hypothesis testing"),
            new Topic(5, "Geometry",      "Shapes, proofs, coordinate geometry")
    };

    @FXML
    private void onTopicSelected(ActionEvent event) {
        Button clicked = (Button) event.getSource();
        Topic  topic   = resolveTopic(clicked);

        if (topic == null) {
            lblStatus.setText("Unknown topic.");
            return;
        }

        setButtonsDisabled(true);
        lblStatus.setText("Generating " + topic.getName() + " question…");

        Thread worker = new Thread(() -> {
            try {
                SessionOrchestrator orchestrator = new SessionOrchestrator();
                orchestrator.start(CURRENT_USER_ID, topic);

                // ai call
                var question = orchestrator.loadNextQuestion();

                // switch to question screen on the FX thread
                Platform.runLater(() -> {
                    setButtonsDisabled(false);
                    lblStatus.setText("");

                    if (question == null) {
                        lblStatus.setText("Could not generate question. Check your API key and try again.");
                        return;
                    }

                    SceneManager.switchTo("question",
                            (QuestionController ctrl) ->
                                    ctrl.init(orchestrator, question));
                });

            } catch (Exception e) {
                Platform.runLater(() -> {
                    setButtonsDisabled(false);
                    lblStatus.setText("Error: " + e.getMessage());
                });
            }
        }, "session-start-thread");

        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    private void onHistory() {
        SceneManager.switchTo("history");
    }

    // helpers

    private Topic resolveTopic(Button button) {
        String label = button.getText().trim();
        for (Topic t : TOPICS) {
            if (t.getName().equalsIgnoreCase(label)) return t;
        }
        return null;
    }

    private void setButtonsDisabled(boolean disabled) {
        btnAlgebra.setDisable(disabled);
        btnCalculus.setDisable(disabled);
        btnTrigonometry.setDisable(disabled);
        btnStatistics.setDisable(disabled);
        btnGeometry.setDisable(disabled);
        if (btnHistory != null) btnHistory.setDisable(disabled);
    }
}
