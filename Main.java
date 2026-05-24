package com.mathapp;

import com.mathapp.db.DBConnection;
import com.mathapp.util.SceneManager;
import javafx.application.Application;
import javafx.stage.Stage;

// entry point, yay
public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        SceneManager.init(primaryStage);
        SceneManager.switchTo("home");
        primaryStage.setTitle("Math Learning App");
        primaryStage.setWidth(700);
        primaryStage.setHeight(620);
        primaryStage.show();
    }

    @Override
    public void stop() {
        try {
            DBConnection.getInstance().shutdown();
        } catch (Exception e) {
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
