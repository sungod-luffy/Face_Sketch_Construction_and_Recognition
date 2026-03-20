/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package thirdeye.v2;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import java.util.logging.Logger;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.Parent;
import javafx.scene.input.MouseEvent;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;

/**
 * FXML Controller class
 *
 * @author Akash Sahu
 */
public class MenuController implements Initializable {

    @FXML
    private Rectangle sketch;
    @FXML
    private Rectangle upload;

    /**
     * Initializes the controller class.
     */
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // TODO
    }    

    @FXML //Open the sketch dashboard   
    private void sketch(MouseEvent event) {
            try {
                FXMLLoader fxmlLoader = new FXMLLoader();
                fxmlLoader.setLocation(getClass().getResource("dashboard.fxml"));
                Parent root = fxmlLoader.load();
                // Dashboard base size ~1350x700 from FXML
                Scene scene = UIUtils.createScaledScene(root, 1350, 700);
                Stage stage = new Stage();
                stage.setTitle("ThirdEye - Sketch Designer");
                stage.setScene(scene);
                // Resizable, not maximized by default
                stage.setResizable(true);
                stage.show();
                ((Node)(event.getSource())).getScene().getWindow().hide();
                
            } catch (IOException e) {
                Logger.getLogger(getClass().getName()).severe("Failed to open dashboard: " + e.getMessage());
            }
    }

    @FXML //Open upload sketch window
    private void upload(MouseEvent event) {
         try {
                FXMLLoader fxmlLoader = new FXMLLoader();
                fxmlLoader.setLocation(getClass().getResource("upload_sketch.fxml"));
                Parent root = fxmlLoader.load();
                // Recognition base size (larger previews)
                Scene scene = UIUtils.createScaledScene(root, 1200, 720);
                Stage stage = new Stage();
                stage.setTitle("ThirdEye - Recognition");
                stage.setScene(scene);
                // Resizable, not maximized by default
                stage.setResizable(true);
                stage.show();
                ((Node)(event.getSource())).getScene().getWindow().hide();
                
            } catch (IOException e) {
                Logger.getLogger(getClass().getName()).severe("Failed to open upload screen: " + e.getMessage());
            }
    }
    
}
