package com.mathapp.controller;

import com.mathapp.util.SceneManager;
import javafx.event.ActionEvent;

public class HomeController {

    public void goToTopics(ActionEvent event) {
        SceneManager.switchTo("topic");
    }
}