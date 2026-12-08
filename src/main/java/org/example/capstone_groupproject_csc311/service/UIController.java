package org.example.capstone_groupproject_csc311.service;

import org.example.capstone_groupproject_csc311.service.florence.FlorenceImageDescriber;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.concurrent.Task;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.scene.web.WebView;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.prefs.Preferences;

public class UIController {
    private static final String ACCOUNT_PAGES_URL = "http://localhost:8080";
    private static final Preferences PREFERENCES = Preferences.userNodeForPackage(UIController.class);
    private static final double MAX_PREVIEW_WIDTH = 360.0;
    private static final double MAX_PREVIEW_HEIGHT = 220.0;
    private static final double DROP_AREA_PADDING = 28.0;

    @FXML
    private StackPane root;

    @FXML
    private BorderPane mainView;

    @FXML
    private VBox accountBrowser;

    @FXML
    private HBox signedOutBox;

    @FXML
    private HBox signedInBox;

    @FXML
    private ToggleGroup sizeGroup;

    @FXML
    private ToggleGroup themeGroup;

    @FXML
    private WebView accountWebView;

    @FXML
    private StackPane imageDropArea;

    @FXML
    private ImageView imagePreview;

    @FXML
    private Label placeholderLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private Label captionPreview;

    @FXML
    private Button speakButton;

    @FXML
    private Button saveDescriptionButton;

    @FXML
    private Label welcomeLabel;

    @FXML
    private Button detailsButton;

    @FXML
    private CheckBox autoReadCheck;

    @FXML
    private VBox detailsBox;

    @FXML
    private Label detailLabel;

    @FXML
    private Label saveHintLabel;

    @FXML
    private MenuItem saveMenuItem;

    @FXML
    private Button saveReportButton;

    private final ImageCaptioner imageCaptioner = new ImageCaptioner();
    private final TextToSpeechService textToSpeechService = new TextToSpeechService();
    private final LocalImageClassifier imageClassifier = new LocalImageClassifier();
    private final FlorenceImageDescriber florenceDescriber = new FlorenceImageDescriber();
    private final ExecutorService analysisExecutor = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "local-image-analysis");
        thread.setDaemon(true);
        return thread;
    });
    private final ExecutorService speechExecutor = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "description-text-to-speech");
        thread.setDaemon(true);
        return thread;
    });
    private Future<?> activeAnalysis;
    private long analysisRequestId;
    private boolean descriptionAvailable;
    private boolean historyPageRequested;
    private boolean savePending;
    private boolean savingDescription;
    private String selectedFileName;
    private String pendingFileName;
    private String pendingDescription;
    private int savePollAttempts;
    private int profileCheckAttempts;
    private long profileCheckId;
    private String currentUsername;
    private String summaryText = "";
    private String fullText = "";
    private boolean detailsShown;
    private boolean speaking;
    private volatile boolean stopRequested;
    private volatile Process speechProcess;
    private String displaySize = "1";
    private String displayTheme = "light";

    @FXML
    private void showLoginPage() {
        showAccountPage("/login");
    }

    @FXML
    private void showRegistrationPage() {
        showAccountPage("/register");
    }

    @FXML
    private void openProfileOrRegistration() {
        showAccountPage(currentUsername == null ? "/register" : "/profile");
    }

    @FXML
    private void showReport() {
        historyPageRequested = true;
        showAccountPage("/history/report");
    }

    /** Saves the report page now showing in the account browser as a standalone HTML file. */
    @FXML
    private void saveReportToFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save report");
        chooser.setInitialFileName("image-describer-report.html");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Web page (*.html)", "*.html"));
        File target = chooser.showSaveDialog(root.getScene().getWindow());
        if (target == null) {
            return;
        }
        try {
            Object html = accountWebView.getEngine()
                    .executeScript("'<!DOCTYPE html>' + document.documentElement.outerHTML");
            Files.writeString(target.toPath(), String.valueOf(html), StandardCharsets.UTF_8);
            Alert saved = new Alert(Alert.AlertType.INFORMATION, "Report saved to " + target.getName() + ".");
            saved.setHeaderText("Report saved");
            saved.show();
        } catch (IOException | RuntimeException exception) {
            showError("Could not save", "The report was not saved", exception.getMessage());
        }
    }

    @FXML
    private void menuTextSize(javafx.event.ActionEvent event) {
        selectByUserData(sizeGroup, String.valueOf(((MenuItem) event.getSource()).getUserData()));
    }

    @FXML
    private void menuColors(javafx.event.ActionEvent event) {
        selectByUserData(themeGroup, String.valueOf(((MenuItem) event.getSource()).getUserData()));
    }

    @FXML
    private void showAbout() {
        Alert about = new Alert(Alert.AlertType.INFORMATION,
                "Image Describer describes a picture in words, reads the description aloud, "
                        + "and keeps your saved descriptions in your account. CSC 311 capstone project.");
        about.setTitle("About");
        about.setHeaderText("Image Describer");
        about.show();
    }

    @FXML
    private void exitApp() {
        Platform.exit();
    }

    @FXML
    private void showHistoryPage() {
        historyPageRequested = true;
        showAccountPage("/history");
    }

    private void showAccountPage(String path) {
        accountWebView.getEngine().load(ACCOUNT_PAGES_URL + path);
        showAccountBrowser();
    }

    private void showAccountBrowser() {
        setShown(mainView, false);
        setShown(accountBrowser, true);
    }

    private static void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    @FXML
    private void saveDescription() {
        String description = captionPreview.getText().strip();
        if (savingDescription || !descriptionAvailable
                || description.isEmpty() || selectedFileName == null) {
            return;
        }

        pendingFileName = selectedFileName;
        pendingDescription = description;
        savingDescription = true;
        savePending = true;
        saveDescriptionButton.setDisable(true);
        statusLabel.setText("Saving description to your history...");
        if (accountWebView.getEngine().getLoadWorker().getState()
                == javafx.concurrent.Worker.State.SUCCEEDED) {
            startDescriptionSave();
        }
    }

    private void startDescriptionSave() {
        savePending = false;
        savePollAttempts = 0;
        String fileName = toJavaScriptString(pendingFileName);
        String description = toJavaScriptString(pendingDescription);
        String script = "window.__historySaveStatus = null;"
                + "window.__historySaveMessage = '';"
                + "window.__historySaveError = '';"
                + "(async function() {"
                + "try {"
                + "const csrfResponse = await fetch('/api/descriptions/csrf');"
                + "if (!csrfResponse.ok) { window.__historySaveStatus = csrfResponse.status; return; }"
                + "const csrf = await csrfResponse.json();"
                + "const response = await fetch('/api/descriptions', {"
                + "method: 'POST', credentials: 'same-origin',"
                + "headers: {'Content-Type': 'application/json', [csrf.headerName]: csrf.token},"
                + "body: JSON.stringify({fileName: " + fileName
                + ", description: " + description + "})"
                + "});"
                + "window.__historySaveMessage = await response.text();"
                + "window.__historySaveStatus = response.status;"
                + "} catch (error) {"
                + "window.__historySaveStatus = -1;"
                + "window.__historySaveError = String(error);"
                + "}"
                + "})();";
        try {
            accountWebView.getEngine().executeScript(script);
            pollDescriptionSave();
        } catch (RuntimeException exception) {
            finishDescriptionSave("Could not save the description: " + exception.getMessage(), true);
        }
    }

    private void pollDescriptionSave() {
        javafx.animation.PauseTransition poll =
                new javafx.animation.PauseTransition(Duration.millis(100));
        poll.setOnFinished(event -> {
            try {
                Object result = accountWebView.getEngine()
                        .executeScript("window.__historySaveStatus");
                if (result instanceof Number status) {
                    handleDescriptionSaveResult(status.intValue());
                    return;
                }
                if (++savePollAttempts >= 100) {
                    finishDescriptionSave("Saving the description timed out. Please try again.", true);
                    return;
                }
                pollDescriptionSave();
            } catch (RuntimeException exception) {
                finishDescriptionSave("Could not save the description: "
                        + exception.getMessage(), true);
            }
        });
        poll.play();
    }

    private void refreshSignedInProfile() {
        long checkId = ++profileCheckId;
        profileCheckAttempts = 0;
        try {
            accountWebView.getEngine().executeScript(
                    "window.__profileStatus = null;"
                            + "window.__profileName = '';"
                            + "(async function() {"
                            + "try {"
                            + "const response = await fetch('/api/account/me', "
                            + "{credentials: 'same-origin'});"
                            + "if (response.ok) {"
                            + "const account = await response.json();"
                            + "window.__profileName = account.username;"
                            + "}"
                            + "window.__profileStatus = response.status;"
                            + "} catch (error) { window.__profileStatus = -1; }"
                            + "})();");
            pollSignedInProfile(checkId);
        } catch (RuntimeException exception) {
            setSignedInProfile(null);
        }
    }

    private void pollSignedInProfile(long checkId) {
        javafx.animation.PauseTransition poll =
                new javafx.animation.PauseTransition(Duration.millis(100));
        poll.setOnFinished(event -> {
            if (checkId != profileCheckId) {
                return;
            }
            try {
                Object result = accountWebView.getEngine().executeScript("window.__profileStatus");
                if (result instanceof Number status) {
                    if (status.intValue() == 200) {
                        Object username = accountWebView.getEngine()
                                .executeScript("window.__profileName");
                        setSignedInProfile(username == null ? null : username.toString());
                    } else {
                        setSignedInProfile(null);
                    }
                    return;
                }
                if (++profileCheckAttempts >= 30) {
                    setSignedInProfile(null);
                    return;
                }
                pollSignedInProfile(checkId);
            } catch (RuntimeException exception) {
                setSignedInProfile(null);
            }
        });
        poll.play();
    }

    private void setSignedInProfile(String username) {
        currentUsername = username == null || username.isBlank() ? null : username;
        boolean signedIn = currentUsername != null;
        setShown(signedInBox, signedIn);
        setShown(signedOutBox, !signedIn);
        if (signedIn) {
            welcomeLabel.setText("Signed in as " + currentUsername);
        }
        saveHintLabel.setText(signedIn
                ? "Saved descriptions are kept in your history."
                : "You are not signed in. Sign in to save descriptions.");
    }

    private void handleDescriptionSaveResult(int status) {
        if (status == 201) {
            finishDescriptionSave("Description saved to your history.", false);
        } else if (status == 401) {
            finishDescriptionSave(
                    "Not signed in! Please sign in or create an account to save descriptions.", true);
            showAccountPage("/login");
        } else if (status == -1) {
            Object error = accountWebView.getEngine()
                    .executeScript("window.__historySaveError");
            finishDescriptionSave("Could not save the description: " + error, true);
        } else {
            Object message = accountWebView.getEngine()
                    .executeScript("window.__historySaveMessage");
            finishDescriptionSave("Could not save the description (HTTP " + status + "): "
                    + message, true);
        }
    }

    private void finishDescriptionSave(String message, boolean error) {
        savingDescription = false;
        saveDescriptionButton.setDisable(!descriptionAvailable);
        statusLabel.setText(message);
        if (error) {
            if (message.startsWith("Not signed in")) {
                showError(message);
            } else {
                showError("Could not save", "Description was not saved", message);
            }
        }
    }

    private void showError(String message) {
        showError("Sign in required", "Not signed in!", message);
    }

    private void showError(String title, String header, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.show();
    }

    private String toJavaScriptString(String value) {
        StringBuilder escaped = new StringBuilder("\"");
        for (char character : value.toCharArray()) {
            switch (character) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (character < 0x20 || character == '\u2028' || character == '\u2029') {
                        escaped.append(String.format(Locale.ROOT, "\\u%04x", (int) character));
                    } else {
                        escaped.append(character);
                    }
                }
            }
        }
        return escaped.append('"').toString();
    }

    @FXML
    private void returnToMainView() {
        setShown(accountBrowser, false);
        setShown(mainView, true);
    }

    @FXML
    private void initialize() {
        initializeDisplayOptions();
        installShortcuts();
        saveMenuItem.disableProperty().bind(saveDescriptionButton.disableProperty());
        accountWebView.getEngine().getLoadWorker().stateProperty().addListener(
                (observable, oldState, newState) -> {
                    if (newState == javafx.concurrent.Worker.State.SUCCEEDED) {
                        setShown(saveReportButton, accountWebView.getEngine().getLocation()
                                .endsWith("/history/report"));
                        applyWebDisplay();
                        refreshSignedInProfile();
                        if (historyPageRequested) {
                            historyPageRequested = false;
                            if (accountWebView.getEngine().getLocation()
                                    .startsWith(ACCOUNT_PAGES_URL + "/login")) {
                                showError("Please sign in or create an account to view your history.");
                            }
                        }
                        if (savePending) {
                            startDescriptionSave();
                        }
                    } else if (newState == javafx.concurrent.Worker.State.FAILED) {
                        if (historyPageRequested) {
                            historyPageRequested = false;
                            showError("Connection problem", "Account service unavailable",
                                    "Could not connect to the account service.");
                        }
                        if (savePending) {
                            savePending = false;
                            finishDescriptionSave("Could not connect to the account service.", true);
                        }
                    }
                });
        accountWebView.getEngine().load(ACCOUNT_PAGES_URL + "/login");

        imageDropArea.setOnDragOver(event -> {
            Dragboard dragboard = event.getDragboard();
            if (dragboard.hasFiles()) {
                event.acceptTransferModes(TransferMode.COPY);
            }
            event.consume();
        });

        imageDropArea.setOnDragDropped(event -> {
            Dragboard dragboard = event.getDragboard();
            List<File> files = dragboard.getFiles();
            boolean loaded = !files.isEmpty() && loadImage(files.getFirst());
            event.setDropCompleted(loaded);
            event.consume();
        });
    }

    private void initializeDisplayOptions() {
        selectByUserData(sizeGroup, PREFERENCES.get("size", "1"));
        selectByUserData(themeGroup, PREFERENCES.get("theme", "light"));
        for (ToggleGroup group : List.of(sizeGroup, themeGroup)) {
            group.selectedToggleProperty().addListener((observable, previous, current) -> {
                if (current == null && previous != null) {
                    group.selectToggle(previous);
                } else {
                    applyDisplayOptions();
                }
            });
        }
        applyDisplayOptions();
    }

    private void installShortcuts() {
        root.sceneProperty().addListener((observable, oldScene, scene) -> {
            if (scene == null) {
                return;
            }
            scene.getAccelerators().put(
                    new KeyCodeCombination(KeyCode.O, KeyCombination.CONTROL_DOWN),
                    () -> {
                        if (mainView.isVisible()) {
                            chooseImage();
                        }
                    });
            scene.getAccelerators().put(
                    new KeyCodeCombination(KeyCode.R, KeyCombination.CONTROL_DOWN),
                    () -> {
                        if (mainView.isVisible() && !speaking && !speakButton.isDisabled()) {
                            speakDescription();
                        }
                    });
            scene.getAccelerators().put(new KeyCodeCombination(KeyCode.ESCAPE), this::stopSpeaking);
        });
    }

    private void selectByUserData(ToggleGroup group, String value) {
        group.getToggles().stream()
                .filter(toggle -> value.equals(toggle.getUserData()))
                .findFirst()
                .ifPresent(group::selectToggle);
    }

    private void applyDisplayOptions() {
        String size = String.valueOf(sizeGroup.getSelectedToggle().getUserData());
        String theme = String.valueOf(themeGroup.getSelectedToggle().getUserData());
        root.getStyleClass().removeIf(name -> name.startsWith("size-") || name.startsWith("theme-"));
        root.getStyleClass().addAll("size-" + size, "theme-" + theme);
        PREFERENCES.put("size", size);
        PREFERENCES.put("theme", theme);
        displaySize = size;
        displayTheme = theme;
        applyWebDisplay();
    }

    /** Lets the account pages in the web view follow the same text size and colors as the app. */
    private void applyWebDisplay() {
        if (accountWebView.getEngine().getLoadWorker().getState() == javafx.concurrent.Worker.State.SUCCEEDED) {
            accountWebView.getEngine().executeScript("document.documentElement.dataset.size='" + displaySize
                    + "';document.documentElement.dataset.theme='" + displayTheme + "'");
        }
    }

    @FXML
    private void chooseImage() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Choose an image");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Image files", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"));

        Window window = imageDropArea.getScene().getWindow();
        File selectedFile = fileChooser.showOpenDialog(window);
        if (selectedFile != null) {
            loadImage(selectedFile);
        }
    }

    private boolean loadImage(File file) {
        Image image = new Image(file.toURI().toString());
        if (image.isError()) {
            statusLabel.setText("Could not load image: " + file.getName());
            return false;
        }

        imagePreview.setImage(image);
        imagePreview.setAccessibleText("Chosen photo: " + file.getName());
        double scale = Math.min(MAX_PREVIEW_WIDTH / image.getWidth(),
                MAX_PREVIEW_HEIGHT / image.getHeight());
        double previewWidth = image.getWidth() * scale;
        double previewHeight = image.getHeight() * scale;
        imagePreview.setFitWidth(previewWidth);
        imagePreview.setFitHeight(previewHeight);
        imageDropArea.setPrefWidth(previewWidth + DROP_AREA_PADDING);
        imageDropArea.setPrefHeight(previewHeight + DROP_AREA_PADDING);
        if (!imageDropArea.getStyleClass().contains("image-loaded")) {
            imageDropArea.getStyleClass().add("image-loaded");
        }
        placeholderLabel.setVisible(false);
        placeholderLabel.setManaged(false);
        captionPreview.setText("Analyzing image...");
        selectedFileName = file.getName();
        stopSpeaking();
        setDetailsShown(false);
        descriptionAvailable = false;
        speakButton.setDisable(true);
        saveDescriptionButton.setDisable(true);
        statusLabel.setText("Analyzing the image locally.");

        long requestId = ++analysisRequestId;
        if (activeAnalysis != null) {
            activeAnalysis.cancel(true);
        }

        Task<CaptionResult> task = new Task<>() {
            @Override
            protected CaptionResult call() {
                String colorCaption;
                try {
                    colorCaption = imageCaptioner.generateCaption(image);
                } catch (IllegalArgumentException exception) {
                    return new CaptionResult("", exception.getMessage(), BASIC_NOTE);
                }
                try {
                    FlorenceImageDescriber.Result found = florenceDescriber.describe(image, this::updateMessage);
                    return new CaptionResult(withText(found.text(), found.description()),
                            "Selected: " + file.getName() + " - described by the local Florence-2 model.", FLORENCE_NOTE);
                } catch (java.io.IOException | RuntimeException exception) {
                    updateMessage("Florence-2 is unavailable (" + exception.getMessage()
                            + "). Trying the smaller image model.");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    return new CaptionResult(colorCaption, "The image analysis was interrupted.", BASIC_NOTE);
                }
                updateMessage("Running local image recognition (first use may download a 3.7 MB model).");
                try {
                    List<String> likelySubjects = imageClassifier.classify(image);
                    return new CaptionResult(imageCaptioner.generateCaption(image, likelySubjects),
                            "Selected: " + file.getName() + " — analyzed locally.", BASIC_NOTE);
                } catch (java.io.IOException exception) {
                    return new CaptionResult(colorCaption,
                            "Local subject recognition unavailable; showing color description. "
                                    + exception.getMessage(), BASIC_NOTE);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    return new CaptionResult(colorCaption,
                            "Local subject recognition was interrupted; showing color description.", BASIC_NOTE);
                }
            }
        };
        task.messageProperty().addListener((observable, oldMessage, newMessage) -> {
            if (requestId == analysisRequestId && newMessage != null && !newMessage.isBlank()) {
                statusLabel.setText(newMessage);
            }
        });
        task.setOnSucceeded(event -> {
            if (requestId == analysisRequestId) {
                CaptionResult result = task.getValue();
                showDescription(result.caption(), result.note());
                descriptionAvailable = !result.caption().isBlank();
                speakButton.setDisable(!descriptionAvailable);
                saveDescriptionButton.setDisable(!descriptionAvailable || savingDescription);
                statusLabel.setText(result.status());
                if (descriptionAvailable && autoReadCheck.isSelected()) {
                    speakDescription();
                }
            }
        });
        task.setOnFailed(event -> {
            if (requestId == analysisRequestId) {
                Throwable failure = task.getException();
                captionPreview.setText("The image description could not be generated.");
                descriptionAvailable = false;
                speakButton.setDisable(true);
                statusLabel.setText("Local image recognition failed: "
                        + (failure == null ? "Unknown analysis error." : failure.getMessage()));
            }
        });
        activeAnalysis = analysisExecutor.submit(task);
        return true;
    }

    /** Puts the words found in the image first, so they appear in the short summary. */
    private static String withText(String foundText, String caption) {
        if (foundText == null || foundText.isBlank()) {
            return caption;
        }
        return "The image contains the text “" + foundText.strip() + "”. " + caption;
    }

    /** Shows a short summary first; the remaining sentences wait behind "Show more detail". */
    private void showDescription(String caption, String note) {
        List<String> summary = new ArrayList<>();
        List<String> extra = new ArrayList<>();
        for (String sentence : caption.strip().split("(?<=\\.)\\s+")) {
            (summary.isEmpty() || sentence.startsWith("The scene may include") ? summary : extra).add(sentence);
        }
        summaryText = String.join(" ", summary);
        fullText = caption.strip();
        captionPreview.setText(summaryText);
        detailLabel.setText(String.join("\n", extra)
                + "\n\n" + note);
    }

    @FXML
    private void toggleDetails() {
        setDetailsShown(!detailsShown);
    }

    private void setDetailsShown(boolean shown) {
        detailsShown = shown;
        setShown(detailsBox, shown);
        detailsButton.setText(shown ? "Hide detail" : "Show more detail");
    }

    @FXML
    private void speakDescription() {
        if (speaking) {
            stopSpeaking();
            return;
        }
        String description = (detailsShown ? fullText : summaryText).trim();
        if (description.isEmpty()) {
            return;
        }

        speaking = true;
        stopRequested = false;
        speakButton.setText("Stop reading");
        statusLabel.setText("Reading the description aloud...");

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
// Use the cross-platform text-to-speech service and track the process so reading can be stopped
                textToSpeechService.speak(description, process -> speechProcess = process);
                return null;
            }
        };
        task.setOnSucceeded(event -> finishSpeaking("Finished reading the description aloud."));
        task.setOnFailed(event -> {
            Throwable failure = task.getException();
            finishSpeaking("Text-to-speech failed: "
                    + (failure == null ? "Unknown speech error." : failure.getMessage()));
        });
        speechExecutor.submit(task);
    }

    private void stopSpeaking() {
        Process process = speechProcess;
        if (speaking && process != null) {
            stopRequested = true;
            process.destroy();
        }
    }

    private void finishSpeaking(String message) {
        speaking = false;
        speechProcess = null;
        speakButton.setText("Read aloud");
        speakButton.setDisable(!descriptionAvailable);
        if (descriptionAvailable) {
            statusLabel.setText(stopRequested ? "Stopped reading." : message);
        }
    }

    private void speakWithWindowsSpeech(String text) throws IOException, InterruptedException {
        String script = "$text = [System.IO.StreamReader]::new("
                + "[Console]::OpenStandardInput(), [System.Text.Encoding]::UTF8).ReadToEnd(); "
                + "Add-Type -AssemblyName System.Speech; "
                + "$synth = New-Object System.Speech.Synthesis.SpeechSynthesizer; "
                + "$synth.Speak($text); $synth.Dispose()";
        Process process = new ProcessBuilder(
                "powershell.exe", "-NoProfile", "-NonInteractive", "-Command", script)
                .redirectErrorStream(true)
                .start();
        speechProcess = process;

        try (OutputStreamWriter writer =
                     new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8)) {
            writer.write(text);
        }

        byte[] output;
        try (InputStream input = process.getInputStream();
             ByteArrayOutputStream capturedOutput = new ByteArrayOutputStream()) {
            input.transferTo(capturedOutput);
            output = capturedOutput.toByteArray();
        }

        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new IOException("Windows speech synthesis exited with code " + exitCode + ": "
                    + new String(output, StandardCharsets.UTF_8).trim());
        }
    }

    public void close() {
        analysisExecutor.shutdownNow();
        speechExecutor.shutdownNow();
        imageClassifier.close();
        florenceDescriber.close();
    }

    private static final String FLORENCE_NOTE =
            "Written by Florence-2, an AI model that runs on this computer. It can still be wrong.";
    private static final String BASIC_NOTE =
            "This is a guess from colors and a small recognition model. It can be wrong.";

    private record CaptionResult(String caption, String status, String note) {
    }

}
