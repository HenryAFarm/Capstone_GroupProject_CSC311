package org.example.capstone_groupproject_csc311;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.example.capstone_groupproject_csc311.backend.BackendApplication;
import org.example.capstone_groupproject_csc311.service.UIController;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.IOException;
import java.net.URL;

public class ImageDescriberFxApplication extends Application {
    private static final double WINDOW_WIDTH = 1100;
    private static final double WINDOW_HEIGHT = 800;
    private ConfigurableApplicationContext springContext;

    @Override
    public void start(Stage stage) throws IOException {
        springContext = SpringApplication.run(BackendApplication.class);

        FXMLLoader fxmlLoader = new FXMLLoader(
                ImageDescriberFxApplication.class.getResource("UI-view.fxml"));
        Scene mainScene = new Scene(fxmlLoader.load(), WINDOW_WIDTH, WINDOW_HEIGHT);
        UIController controller = fxmlLoader.getController();
        stage.setOnHidden(event -> controller.close());

        URL splashImageUrl = ImageDescriberFxApplication.class.getResource(
                "/images_/Designer.png");
        if (splashImageUrl == null) {
            throw new IOException("Splash screen image was not found in the images_ resources folder.");
        }

        ImageView splashImage = new ImageView(new Image(splashImageUrl.toExternalForm()));
        splashImage.setPreserveRatio(true);

        Label title = new Label("Image describer");
        title.setStyle("-fx-font-size: 32px; -fx-font-weight: bold; -fx-font-style: italic;");

        VBox splashContent = new VBox(12, splashImage, title);
        splashContent.setAlignment(javafx.geometry.Pos.CENTER);
        Scene splashScene = new Scene(splashContent, 800, 600);
        splashImage.fitWidthProperty().bind(splashScene.widthProperty().multiply(0.8));
        splashImage.fitHeightProperty().bind(splashScene.heightProperty().multiply(0.65));

        stage.setScene(splashScene);
        stage.setTitle("Image describer");
        stage.centerOnScreen();
        stage.show();

        PauseTransition splashDuration = new PauseTransition(Duration.seconds(2.5));
        splashDuration.setOnFinished(event -> {
            event.consume();
            stage.setScene(mainScene);
            stage.setMaximized(true);
        });
        splashDuration.play();
    }

    @Override
    public void stop() {
        if (springContext != null) {
            springContext.close();
        }
    }
}
