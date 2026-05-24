package com.mathapp.util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;


public class SceneManager {

    private static final Logger LOGGER =
            Logger.getLogger(SceneManager.class.getName());

    private static Stage primaryStage;

    private static final Map<String, String> SCENES = new HashMap<>();

    static {
        SCENES.put("home",     "/com/mathapp/fxml/home.fxml");
        SCENES.put("topic",    "/com/mathapp/fxml/topic.fxml");
        SCENES.put("question", "/com/mathapp/fxml/question.fxml");
        SCENES.put("result",   "/com/mathapp/fxml/result.fxml");
        SCENES.put("history",  "/com/mathapp/fxml/history.fxml");
    }

    public static void init(Stage stage) {
        primaryStage = stage;
    }

    public static void switchTo(String name) {
        switchTo(name, null);
    }

    @SuppressWarnings("unchecked")
    public static <C> void switchTo(String name, ControllerCallback<C> callback) {
        String path = SCENES.get(name);
        if (path == null)
            throw new IllegalArgumentException("Unknown scene: '" + name + "'");

        try {
            FXMLLoader loader = new FXMLLoader(SceneManager.class.getResource(path));
            Parent root = loader.load();

            if (callback != null) {
                C controller = loader.getController();
                callback.accept(controller);
            }

            Scene scene;
            if (primaryStage.getScene() == null) {
                scene = new Scene(root);
                var cssUrl = SceneManager.class.getResource("/com/mathapp/css/style.css");
                if (cssUrl != null) scene.getStylesheets().add(cssUrl.toExternalForm());
                primaryStage.setScene(scene);
            } else {
                scene = primaryStage.getScene();
                scene.setRoot(root);
            }

        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to load scene: " + path, e);
            throw new RuntimeException("Scene load failed: " + path, e);
        }
    }

    @FunctionalInterface
    public interface ControllerCallback<C> {
        void accept(C controller);
    }
}
