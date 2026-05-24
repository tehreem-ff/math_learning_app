package com.mathapp.controller;

import com.mathapp.model.SessionResult;
import com.mathapp.util.SceneManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;

// displays session summary when finished
public class ResultController {

    @FXML private Label       lblTopicName;
    @FXML private Label       lblScore;
    @FXML private Label       lblGrade;
    @FXML private ProgressBar pbScore;
    @FXML private Label       lblCorrect;
    @FXML private Label       lblDifficulty;
    @FXML private Label       lblMessage;
    @FXML private Button      btnPlayAgain;
    @FXML private Button      btnChooseTopic;
    @FXML private Button      btnHistory;

    //init: this time called by QuestionController after screen load

    public void init(SessionResult result) {
        if (result == null) {
            lblMessage.setText("No session data available.");
            return;
        }

        // header
        lblTopicName.setText("Topic: " + result.getTopicName());

        // score and progress bar
        double pct = result.getScorePercent();
        lblScore.setText(String.format("%.1f%%", pct));
        pbScore.setProgress(pct / 100.0);

        String pbStyle;
        if (pct >= 80) pbStyle = "-fx-accent: #22c55e;";
        else if (pct >= 60) pbStyle = "-fx-accent: #f59e0b;";
        else pbStyle = "-fx-accent: #ef4444;";
        pbScore.setStyle(pbStyle);

        // grade
        lblGrade.setText("Grade: " + result.getGrade());

        // correct or total
        lblCorrect.setText(result.getCorrectCount() + " / "
                + result.getTotalQuestions() + " correct");

        // difficulty reached
        lblDifficulty.setText("Final difficulty: "
                + result.getFinalDifficulty() + " / 5");

        // who doesnt need this every once in a while :)
        lblMessage.setText(result.getMotivationalMessage());
    }

    // navigation

    @FXML
    private void onPlayAgain() {
        // goes back to topic screen
        SceneManager.switchTo("topic");
    }

    @FXML
    private void onChooseTopic() {
        SceneManager.switchTo("topic");
    }

    @FXML
    private void onHistory() {
        SceneManager.switchTo("history");
    }
}
