/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package thirdeye.v2;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import javafx.beans.binding.Bindings;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;

/**
 * FXML Controller class
 *
 * @author Akash Sahu
 */
public class Upload_sketchController implements Initializable {

    @FXML private ImageView preview;
    @FXML private ImageView matchedPreview;
    @FXML private TextField filePath;
    @FXML private Button btnSelect;
    @FXML private Button btnUpload;
    @FXML private Button btnBack;
    @FXML private ProgressBar progress;
    @FXML private Label status;
    @FXML private Label dropHint;
    @FXML private StackPane dropZone;

    private File selectedFile;
    private volatile SketchFaceMatcher matcher;
    private static final int MAX_HAMMING_DISTANCE = 12;

    /**
     * Initializes the controller class.
     */
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Hook up actions
        if (btnSelect != null) {
            btnSelect.setOnAction(e -> onSelectImage());
        }
        if (btnUpload != null) {
            btnUpload.setOnAction(e -> onUpload());
        }
        if (btnBack != null) {
            btnBack.setOnAction(e -> onBack());
        }

        // Drag & Drop setup
        if (dropZone != null) {
            dropZone.setOnDragOver(this::onDragOver);
            dropZone.setOnDragDropped(this::onDragDropped);
        }

        if (progress != null) {
            progress.setVisible(false);
            progress.setProgress(0);
        }
        if (status != null) {
            status.setText("");
        }

        // Hide placeholder hint when an image is loaded.
        if (dropHint != null && preview != null) {
            dropHint.visibleProperty().bind(Bindings.isNull(preview.imageProperty()));
        }

        startTrainingMatcher();
    }    

    private void startTrainingMatcher() {
        setStatus("Loading recognition model...");
        Task<SketchFaceMatcher> task = new Task<SketchFaceMatcher>() {
            @Override
            protected SketchFaceMatcher call() throws Exception {
                return SketchFaceMatcher.trainDefault();
            }
        };
        task.setOnSucceeded(e -> {
            matcher = task.getValue();
            setStatus("Model ready (" + (matcher != null ? matcher.getEntryCount() : 0) + " pairs).");
        });
        task.setOnFailed(e -> {
            matcher = null;
            Throwable ex = task.getException();
            setStatus("Model load failed" + (ex != null ? (": " + ex.getMessage()) : "."));
        });
        Thread t = new Thread(task, "matcher-train");
        t.setDaemon(true);
        t.start();
    }

    @FXML
    private void onBack() {
        // Navigate back to menu
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("menu.fxml"));
            javafx.scene.Parent root = loader.load();
            javafx.scene.Scene scene = UIUtils.createScaledScene(root, 1024, 600);
            javafx.stage.Stage stage = new javafx.stage.Stage();
            stage.setTitle("ThirdEye - Main Menu");
            stage.setScene(scene);
            stage.setResizable(true);
            stage.show();
            // close current window
            btnBack.getScene().getWindow().hide();
        } catch (Exception ex) {
            setStatus("Failed to navigate back.");
        }
    }

    private void onSelectImage() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Upload Sketch Image");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif"));
        File f = chooser.showOpenDialog(null);
        if (f != null) {
            setSelectedFile(f);
        }
    }

    private void onUpload() {
        if (selectedFile == null) {
            setStatus("Please upload an image first.");
            return;
        }
        if (matcher == null) {
            setStatus("Model is still loading. Please wait...");
            return;
        }

        // Run recognition with progress updates
        btnSelect.setDisable(true);
        btnUpload.setDisable(true);
        progress.setVisible(true);
        progress.setProgress(0);
        setStatus("Searching...");

        Task<Optional<SketchFaceMatcher.Match>> task = new Task<Optional<SketchFaceMatcher.Match>>() {
            @Override
            protected Optional<SketchFaceMatcher.Match> call() throws Exception {
                // Small progress animation while we do IO + matching
                updateProgress(1, 3);
                Optional<SketchFaceMatcher.Match> match = matcher.match(selectedFile, MAX_HAMMING_DISTANCE);
                updateProgress(3, 3);
                return match;
            }
        };
        progress.progressProperty().bind(task.progressProperty());
        task.setOnSucceeded(e -> {
            progress.progressProperty().unbind();
            progress.setVisible(false);
            Optional<SketchFaceMatcher.Match> match = task.getValue();
            if (match != null && match.isPresent()) {
                SketchFaceMatcher.Match m = match.get();
                if (matchedPreview != null) {
                    try {
                        matchedPreview.setImage(new Image(m.facePath.toUri().toString(), 360, 280, true, true));
                    } catch (Exception ex) {
                        matchedPreview.setImage(null);
                    }
                }
                setStatus("Match found: " + m.id + " (score=" + m.distance + ")");
            } else {
                if (matchedPreview != null) {
                    matchedPreview.setImage(null);
                }
                setStatus("No matches found.");
            }
            btnSelect.setDisable(false);
            btnUpload.setDisable(false);
        });
        task.setOnFailed(e -> {
            progress.progressProperty().unbind();
            progress.setVisible(false);
            Throwable ex = task.getException();
            setStatus("Search failed" + (ex != null ? (": " + ex.getMessage()) : "."));
            btnSelect.setDisable(false);
            btnUpload.setDisable(false);
        });
        new Thread(task, "search-sim").start();
    }

    private void onDragOver(DragEvent event) {
        Dragboard db = event.getDragboard();
        if (db.hasFiles()) {
            event.acceptTransferModes(TransferMode.COPY);
        }
        event.consume();
    }

    private void onDragDropped(DragEvent event) {
        Dragboard db = event.getDragboard();
        boolean success = false;
        if (db.hasFiles()) {
            List<File> files = db.getFiles();
            if (!files.isEmpty()) {
                setSelectedFile(files.get(0));
                success = true;
            }
        }
        event.setDropCompleted(success);
        event.consume();
    }

    private void setSelectedFile(File f) {
        this.selectedFile = f;
        if (filePath != null) filePath.setText(f.getAbsolutePath());
        if (preview != null) {
            try {
                Image img = new Image(f.toURI().toString(), 320, 240, true, true);
                preview.setImage(img);
            } catch (Exception ex) {
                setStatus("Cannot preview image.");
            }
        }
        if (matchedPreview != null) {
            matchedPreview.setImage(null);
        }
        setStatus("Ready to search.");
    }

    private void setStatus(String msg) {
        if (status != null) {
            status.setText(msg);
        }
    }
    
}
