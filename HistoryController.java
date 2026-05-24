package com.mathapp.controller;

import com.mathapp.db.DBService;
import com.mathapp.model.UserPerformance;
import com.mathapp.util.SceneManager;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
public class HistoryController {

    private static final int[] TOPIC_IDS   = {1, 2, 3, 4, 5};
    private static final String[] TOPIC_NAMES = {
            "Algebra", "Calculus", "Trigonometry", "Statistics", "Geometry"
    };
    private static final int CURRENT_USER_ID = 1;

    @FXML private Button btnBack;
    @FXML private TableView<PerformanceRow> tableHistory;
    @FXML private TableColumn<PerformanceRow, String>  colTopic;
    @FXML private TableColumn<PerformanceRow, String>  colDifficulty;
    @FXML private TableColumn<PerformanceRow, Integer> colSessions;
    @FXML private TableColumn<PerformanceRow, String>  colAccuracy;
    @FXML private TableColumn<PerformanceRow, Integer> colAnswered;
    @FXML private Label lblNoData;

    private final DBService dbService = new DBService();

    @FXML
    public void initialize() {
        setupColumns();
        loadData();
    }

    private void setupColumns() {
        colTopic.setCellValueFactory(new PropertyValueFactory<>("topicName"));
        colDifficulty.setCellValueFactory(new PropertyValueFactory<>("difficultyLabel"));
        colSessions.setCellValueFactory(new PropertyValueFactory<>("sessionsCompleted"));
        colAccuracy.setCellValueFactory(new PropertyValueFactory<>("accuracyDisplay"));
        colAnswered.setCellValueFactory(new PropertyValueFactory<>("totalAnswered"));

        tableHistory.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    //loads data from database :)
    private void loadData() {
        ObservableList<PerformanceRow> rows = FXCollections.observableArrayList();

        for (int i = 0; i < TOPIC_IDS.length; i++) {
            UserPerformance perf = dbService.getRecentPerformance(CURRENT_USER_ID, TOPIC_IDS[i]);
            if (perf != null) {
                rows.add(new PerformanceRow(TOPIC_NAMES[i], perf));
            }
        }

        if (rows.isEmpty()) {
            tableHistory.setVisible(false);
            lblNoData.setVisible(true);
        } else {
            tableHistory.setItems(rows);
            tableHistory.setVisible(true);
            lblNoData.setVisible(false);
        }
    }

    //without it you cant navigate:
    @FXML
    private void onBack() {
        SceneManager.switchTo("topic");
    }

    public static class PerformanceRow {
        private final String topicName;
        private final String difficultyLabel;
        private final int    sessionsCompleted;
        private final String accuracyDisplay;
        private final int    totalAnswered;

        public PerformanceRow(String topicName, UserPerformance perf) {
            this.topicName         = topicName;
            this.difficultyLabel   = perf.getDifficultyLabel() + " (" + perf.getCurrentDifficulty() + "/5)";
            this.sessionsCompleted = perf.getSessionsCompleted();
            this.accuracyDisplay   = String.format("%.1f%%", perf.computeAccuracy());
            this.totalAnswered     = perf.getTotalAnswered();
        }

        //getters cuz you MIGHT need them:
        public String getTopicName()        { return topicName;         }
        public String getDifficultyLabel()  { return difficultyLabel;   }
        public int    getSessionsCompleted(){ return sessionsCompleted;  }
        public String getAccuracyDisplay()  { return accuracyDisplay;   }
        public int    getTotalAnswered()    { return totalAnswered;      }
    }
}
