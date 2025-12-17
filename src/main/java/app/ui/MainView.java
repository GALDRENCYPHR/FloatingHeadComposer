package app.ui;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Objects;

import app.util.PathUtil;
import app.video.ExportJob;
import app.video.FfmpegRunner;
import app.video.JobQueue;
import app.video.OverlaySettings;
import app.video.PresetManager;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Slider;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;

public class MainView extends BorderPane {
    private final TextField screenField = new TextField();
    private final TextField headField = new TextField();
    private final TextField outputField = new TextField();
    private final ComboBox<OverlaySettings.Position> positionBox = new ComboBox<>();
    private final Slider scaleSlider = new Slider(10, 60, 25);
    private final Slider marginSlider = new Slider(0, 80, 24);
    private final ComboBox<OverlaySettings.AudioMode> audioModeBox = new ComboBox<>();
    private final Slider screenVolumeSlider = new Slider(0, 200, 100);
    private final Slider headVolumeSlider = new Slider(0, 200, 100);
    private final CheckBox circleMaskCheckBox = new CheckBox("Circle mask head");
    private final Slider maskFeatherSlider = new Slider(0, 20, 4);
    private final ComboBox<OverlaySettings.Preset> presetBox = new ComboBox<>();
    private final Button applyPresetButton = new Button("Apply Preset");
    private final Button exportButton = new Button("Export");
    private final Button openFolderButton = new Button("Open Output Folder");
    private final Button addToQueueButton = new Button("Add to Queue");
    private final Button startQueueButton = new Button("Start Queue");
    private final Button cancelJobButton = new Button("Cancel Selected");
    private final Button clearJobsButton = new Button("Clear Done");
    private final Label statusLabel = new Label("Idle");
    
    private final Button previewButton = new Button("Generate Preview");
    private final ImageView previewImageView = new ImageView();
    private final Label previewStatusLabel = new Label("No preview");
    private final StackPane previewPane = new StackPane();
    private final TableView<ExportJob> queueTable = new TableView<>();
    private final JobQueue jobQueue = new JobQueue();

    private volatile boolean exportRunning = false;
    private volatile Path lastOutputFile;
    private volatile Path lastPreviewFile;
    private volatile boolean previewGenerating = false;
    private volatile boolean suppressPresetChange = false;

    public MainView() {
        setPadding(new Insets(16));
        
        VBox leftPanel = new VBox(12);
        leftPanel.getChildren().addAll(buildForm(), buildFooter());
        leftPanel.setMaxWidth(450);
        
        VBox rightPanel = buildPreviewPanel();
        HBox.setHgrow(rightPanel, Priority.ALWAYS);
        
        HBox mainLayout = new HBox(16, leftPanel, rightPanel);
        VBox rootContent = new VBox(16, mainLayout, buildQueuePanel());
        setCenter(rootContent);
        
        configureControls();
        wireEvents();
        checkFfmpegAvailability();
    }

    private VBox buildForm() {
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(12);

        int row = 0;
        addFileRow(grid, row++, "Screen video", screenField, this::chooseScreenFile);
        addFileRow(grid, row++, "Head video", headField, this::chooseHeadFile);
        addDirectoryRow(grid, row++, "Output folder", outputField, this::chooseOutputDir);

        Label positionLabel = new Label("Head position");
        positionBox.getItems().setAll(OverlaySettings.Position.values());
        positionBox.setValue(OverlaySettings.Position.BOTTOM_RIGHT);
        grid.addRow(row++, positionLabel, positionBox);

        Label scaleLabel = new Label("Head scale (%)");
        scaleSlider.setShowTickLabels(true);
        scaleSlider.setShowTickMarks(true);
        scaleSlider.setMajorTickUnit(10);
        grid.addRow(row++, scaleLabel, scaleSlider);

        Label marginLabel = new Label("Margin (px)");
        marginSlider.setShowTickLabels(true);
        marginSlider.setShowTickMarks(true);
        marginSlider.setMajorTickUnit(20);
        grid.addRow(row++, marginLabel, marginSlider);

        Label audioModeLabel = new Label("Audio mode");
        audioModeBox.getItems().setAll(OverlaySettings.AudioMode.values());
        audioModeBox.setValue(OverlaySettings.AudioMode.SCREEN_ONLY);
        grid.addRow(row++, audioModeLabel, audioModeBox);

        Label screenVolLabel = new Label("Screen volume (%)");
        screenVolumeSlider.setShowTickLabels(true);
        screenVolumeSlider.setShowTickMarks(true);
        screenVolumeSlider.setMajorTickUnit(50);
        grid.addRow(row++, screenVolLabel, screenVolumeSlider);

        Label headVolLabel = new Label("Head volume (%)");
        headVolumeSlider.setShowTickLabels(true);
        headVolumeSlider.setShowTickMarks(true);
        headVolumeSlider.setMajorTickUnit(50);
        grid.addRow(row++, headVolLabel, headVolumeSlider);

        grid.add(new Separator(), 0, row++, 2, 1);

        grid.addRow(row++, new Label(""), circleMaskCheckBox);

        Label featherLabel = new Label("Mask feather (px)");
        maskFeatherSlider.setShowTickLabels(true);
        maskFeatherSlider.setShowTickMarks(true);
        maskFeatherSlider.setMajorTickUnit(5);
        grid.addRow(row++, featherLabel, maskFeatherSlider);

        grid.add(new Separator(), 0, row++, 2, 1);

        Label presetLabel = new Label("Preset");
        presetBox.getItems().setAll(OverlaySettings.Preset.values());
        presetBox.setValue(OverlaySettings.Preset.CUSTOM);
        HBox presetRow = new HBox(8, presetBox, applyPresetButton);
        HBox.setHgrow(presetBox, Priority.ALWAYS);
        grid.addRow(row++, presetLabel, presetRow);

        VBox box = new VBox(12, grid, new Separator());
        box.setPadding(new Insets(0, 0, 12, 0));
        return box;
    }

    private VBox buildPreviewPanel() {
        Rectangle placeholder = new Rectangle(640, 360);
        placeholder.setFill(Color.rgb(27, 31, 42));
        placeholder.setStroke(Color.rgb(47, 53, 69));
        placeholder.setStrokeWidth(2);
        
        previewImageView.setPreserveRatio(true);
        previewImageView.setFitWidth(640);
        previewImageView.setFitHeight(360);
        
        previewPane.getChildren().addAll(placeholder, previewImageView);
        previewPane.setMaxSize(640, 360);
        previewPane.setAlignment(Pos.CENTER);
        
        previewStatusLabel.getStyleClass().add("preview-status");
        
        HBox previewControls = new HBox(8, previewButton, previewStatusLabel);
        previewControls.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(previewStatusLabel, Priority.ALWAYS);
        
        VBox panel = new VBox(12, new Label("Preview"), previewPane, previewControls);
        panel.setAlignment(Pos.TOP_CENTER);
        return panel;
    }

    private VBox buildQueuePanel() {
        TableColumn<ExportJob, String> idCol = new TableColumn<>("Job ID");
        idCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getId()));

        TableColumn<ExportJob, String> outCol = new TableColumn<>("Output");
        outCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getOutputName()));

        TableColumn<ExportJob, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getStatus().name()));

        TableColumn<ExportJob, String> progressCol = new TableColumn<>("Progress");
        progressCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(String.format("%.0f%%", data.getValue().getProgress() * 100)));

        TableColumn<ExportJob, String> createdCol = new TableColumn<>("Created");
        createdCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getCreatedAt().toString()));

        queueTable.getColumns().setAll(Arrays.asList(idCol, outCol, statusCol, progressCol, createdCol));
        queueTable.setItems(jobQueue.getAllJobs());
        queueTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        queueTable.setPrefHeight(180);

        HBox controls = new HBox(8, addToQueueButton, startQueueButton, cancelJobButton, clearJobsButton);
        controls.setAlignment(Pos.CENTER_LEFT);

        VBox panel = new VBox(8, new Label("Queue"), queueTable, controls);
        panel.setPadding(new Insets(8, 0, 0, 0));
        return panel;
    }

    private HBox buildFooter() {
        HBox actions = new HBox(8, exportButton, openFolderButton);
        actions.setAlignment(Pos.CENTER_LEFT);

        statusLabel.getStyleClass().add("status-label");
        HBox footer = new HBox(12, actions, statusLabel);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.setPadding(new Insets(12, 0, 0, 0));
        return footer;
    }

    private void configureControls() {
        screenField.setPromptText("Select screen recording (mp4)");
        headField.setPromptText("Select head video (mp4)");
        outputField.setPromptText("Select output folder");

        screenField.setEditable(false);
        headField.setEditable(false);
        outputField.setEditable(false);

        exportButton.setDisable(true);
        openFolderButton.setDisable(true);
        previewButton.setDisable(true);

        // Initially disable volume sliders, enable only when MIX is selected
        updateVolumeSliderStates();
        
        // Initially disable feather slider, enable only when circle mask is checked
        maskFeatherSlider.setDisable(true);
    }

    private void wireEvents() {
        screenField.textProperty().addListener((obs, oldV, newV) -> {
            updateExportState();
            updatePreviewState();
        });
        headField.textProperty().addListener((obs, oldV, newV) -> {
            updateExportState();
            updatePreviewState();
        });
        outputField.textProperty().addListener((obs, oldV, newV) -> updateExportState());

        audioModeBox.valueProperty().addListener((obs, oldV, newV) -> updateVolumeSliderStates());
        circleMaskCheckBox.selectedProperty().addListener((obs, oldV, newV) -> {
            maskFeatherSlider.setDisable(!newV);
            invalidatePreview();
        });
        maskFeatherSlider.valueProperty().addListener((obs, oldV, newV) -> invalidatePreview());

        positionBox.valueProperty().addListener((obs, oldV, newV) -> {
            invalidatePreview();
            switchToCustomIfNotSuppressed();
        });
        scaleSlider.valueProperty().addListener((obs, oldV, newV) -> {
            invalidatePreview();
            switchToCustomIfNotSuppressed();
        });
        marginSlider.valueProperty().addListener((obs, oldV, newV) -> {
            invalidatePreview();
            switchToCustomIfNotSuppressed();
        });

        exportButton.setOnAction(e -> startExport());
        openFolderButton.setOnAction(e -> openOutputFolder());
        previewButton.setOnAction(e -> generatePreview());
        applyPresetButton.setOnAction(e -> applyPreset());
        addToQueueButton.setOnAction(e -> addJobToQueue());
        startQueueButton.setOnAction(e -> jobQueue.start());
        cancelJobButton.setOnAction(e -> jobQueue.cancelActive());
        clearJobsButton.setOnAction(e -> jobQueue.clearCompleted());
    }

    private void checkFfmpegAvailability() {
        try {
            PathUtil.resolveFfmpegExecutable();
        } catch (IllegalStateException ex) {
            statusLabel.setText("FFmpeg missing: " + ex.getMessage());
            Alert alert = new Alert(AlertType.ERROR);
            alert.setTitle("FFmpeg required");
            alert.setHeaderText("FFmpeg is missing");
            alert.setContentText("Place ffmpeg.exe in assets/ffmpeg or add it to PATH, then restart the app.");
            alert.showAndWait();
        }
    }

    private void addFileRow(GridPane grid, int row, String label, TextField field, Runnable chooser) {
        Button pick = new Button("Browse...");
        pick.setOnAction(e -> chooser.run());
        HBox box = new HBox(8, field, pick);
        HBox.setHgrow(field, Priority.ALWAYS);
        grid.addRow(row, new Label(label), box);
    }

    private void addDirectoryRow(GridPane grid, int row, String label, TextField field, Runnable chooser) {
        Button pick = new Button("Browse...");
        pick.setOnAction(e -> chooser.run());
        HBox box = new HBox(8, field, pick);
        HBox.setHgrow(field, Priority.ALWAYS);
        grid.addRow(row, new Label(label), box);
    }

    private void chooseScreenFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select screen recording");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Video", "*.mp4", "*.mov", "*.mkv"));
        File file = chooser.showOpenDialog(getScene().getWindow());
        if (file != null) {
            screenField.setText(file.getAbsolutePath());
        }
    }

    private void chooseHeadFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select head video");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Video", "*.mp4", "*.mov", "*.mkv"));
        File file = chooser.showOpenDialog(getScene().getWindow());
        if (file != null) {
            headField.setText(file.getAbsolutePath());
        }
    }

    private void chooseOutputDir() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Select output folder");
        File dir = chooser.showDialog(getScene().getWindow());
        if (dir != null) {
            outputField.setText(dir.getAbsolutePath());
        }
    }

    private void updateExportState() {
        boolean ready = !exportRunning
                && !screenField.getText().isBlank()
                && !headField.getText().isBlank()
                && !outputField.getText().isBlank();
        exportButton.setDisable(!ready);
        addToQueueButton.setDisable(!ready);
    }

    private void startExport() {
        if (exportRunning) {
            return;
        }
        exportRunning = true;
        exportButton.setDisable(true);
        openFolderButton.setDisable(true);
        statusLabel.setText("Running FFmpeg...");

        OverlaySettings settings;
        try {
            settings = buildSettings();
        } catch (IllegalArgumentException ex) {
            statusLabel.setText(ex.getMessage());
            exportRunning = false;
            updateExportState();
            return;
        }

        FfmpegRunner runner = new FfmpegRunner();
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                runner.run(settings, this::updateMessage);
                return null;
            }
        };

        task.messageProperty().addListener((obs, oldV, newV) -> {
            if (newV != null && !newV.isBlank()) {
                statusLabel.setText(newV);
            }
        });

        task.setOnSucceeded(e -> {
            exportRunning = false;
            lastOutputFile = settings.getOutputPath();
            statusLabel.setText("Done: " + settings.getOutputPath().getFileName());
            openFolderButton.setDisable(false);
            updateExportState();
        });

        task.setOnFailed(e -> {
            exportRunning = false;
            Throwable cause = task.getException();
            String message = cause != null ? cause.getMessage() : "Export failed";
            statusLabel.setText("Error: " + message);
            updateExportState();
        });

        Thread thread = new Thread(task, "ffmpeg-export");
        thread.setDaemon(true);
        thread.start();
    }

    private OverlaySettings buildSettings() {
        Path screen = Path.of(screenField.getText().trim());
        Path head = Path.of(headField.getText().trim());
        Path outputDir = Path.of(outputField.getText().trim());
        String fileName = "FloatingHead-" + timestamp() + ".mp4";
        Path outputPath = outputDir.resolve(fileName);

        return new OverlaySettings(
                screen,
                head,
                outputDir,
                outputPath,
                Objects.requireNonNull(positionBox.getValue()),
                (int) Math.round(scaleSlider.getValue()),
                (int) Math.round(marginSlider.getValue()),
                Objects.requireNonNull(audioModeBox.getValue()),
                (int) Math.round(screenVolumeSlider.getValue()),
                (int) Math.round(headVolumeSlider.getValue()),
                circleMaskCheckBox.isSelected(),
                (int) Math.round(maskFeatherSlider.getValue())
        );
    }

    private String timestamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
    }

    private void openOutputFolder() {
        if (lastOutputFile == null) {
            return;
        }
        try {
            Desktop.getDesktop().open(lastOutputFile.getParent().toFile());
        } catch (IOException ex) {
            statusLabel.setText("Unable to open folder: " + ex.getMessage());
        }
    }

    private void addJobToQueue() {
        try {
            OverlaySettings settings = buildSettings();
            ExportJob job = new ExportJob(settings);
            jobQueue.enqueue(job);
            statusLabel.setText("Queued: " + settings.getOutputPath().getFileName());
        } catch (IllegalArgumentException ex) {
            statusLabel.setText(ex.getMessage());
        }
    }

    private void updatePreviewState() {
        boolean ready = !previewGenerating
                && !screenField.getText().isBlank()
                && !headField.getText().isBlank();
        previewButton.setDisable(!ready);
    }

    private void invalidatePreview() {
        if (lastPreviewFile != null) {
            previewStatusLabel.setText("Settings changed - regenerate preview");
            lastPreviewFile = null;
        }
    }

    private void generatePreview() {
        if (previewGenerating || screenField.getText().isBlank() || headField.getText().isBlank()) {
            return;
        }
        
        previewGenerating = true;
        previewButton.setDisable(true);
        previewStatusLabel.setText("Generating preview...");

        OverlaySettings settings;
        try {
            Path tempDir = Path.of(System.getProperty("java.io.tmpdir"));
            Path previewPath = tempDir.resolve("FloatingHead-preview-" + timestamp() + ".png");
            
            settings = new OverlaySettings(
                    Path.of(screenField.getText().trim()),
                    Path.of(headField.getText().trim()),
                    tempDir,
                    previewPath,
                    Objects.requireNonNull(positionBox.getValue()),
                    (int) Math.round(scaleSlider.getValue()),
                    (int) Math.round(marginSlider.getValue()),
                    Objects.requireNonNull(audioModeBox.getValue()),
                    (int) Math.round(screenVolumeSlider.getValue()),
                    (int) Math.round(headVolumeSlider.getValue()),
                    circleMaskCheckBox.isSelected(),
                    (int) Math.round(maskFeatherSlider.getValue())
            );
        } catch (IllegalArgumentException ex) {
            previewStatusLabel.setText("Error: " + ex.getMessage());
            previewGenerating = false;
            updatePreviewState();
            return;
        }

        FfmpegRunner runner = new FfmpegRunner();
        OverlaySettings finalSettings = settings;
        
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                runner.generatePreviewPng(finalSettings, 1.0);
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            previewGenerating = false;
            lastPreviewFile = finalSettings.getOutputPath();
            try {
                Image image = new Image(lastPreviewFile.toUri().toString());
                previewImageView.setImage(image);
                previewStatusLabel.setText("Preview ready");
            } catch (Exception ex) {
                previewStatusLabel.setText("Error loading preview: " + ex.getMessage());
            }
            updatePreviewState();
        });

        task.setOnFailed(e -> {
            previewGenerating = false;
            Throwable cause = task.getException();
            String message = cause != null ? cause.getMessage() : "Preview failed";
            previewStatusLabel.setText("Error: " + message);
            updatePreviewState();
        });

        Thread thread = new Thread(task, "preview-generation");
        thread.setDaemon(true);
        thread.start();
    }

    private void switchToCustomIfNotSuppressed() {
        if (!suppressPresetChange && presetBox.getValue() != OverlaySettings.Preset.CUSTOM) {
            presetBox.setValue(OverlaySettings.Preset.CUSTOM);
        }
    }

    private void applyPreset() {
        OverlaySettings.Preset preset = presetBox.getValue();
        if (preset == null || preset == OverlaySettings.Preset.CUSTOM) {
            return;
        }

        PresetManager.PresetConfig config = PresetManager.getPresetConfig(preset);
        if (config != null) {
            suppressPresetChange = true;
            try {
                positionBox.setValue(config.position);
                scaleSlider.setValue(config.scalePercent);
                marginSlider.setValue(config.marginPx);
                invalidatePreview();
            } finally {
                suppressPresetChange = false;
            }
        }
    }

    private void updateVolumeSliderStates() {
        boolean isMixMode = audioModeBox.getValue() == OverlaySettings.AudioMode.MIX;
        screenVolumeSlider.setDisable(!isMixMode);
        headVolumeSlider.setDisable(!isMixMode);
    }
}
