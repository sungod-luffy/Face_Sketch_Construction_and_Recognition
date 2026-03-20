package thirdeye.v2;

import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/**
 * Utility helpers for responsive JavaFX scenes.
 */
public final class UIUtils {
    private UIUtils() {}

    /**
     * Wraps the given root into a StackPane and binds a scale transform so the
     * original design size (baseWidth/baseHeight) scales to fit the window while
     * preserving aspect ratio. Content remains centered.
     */
    public static Scene createScaledScene(Parent root, double baseWidth, double baseHeight) {
        // If root is a Region, lock its preferred size to the base design size
        if (root instanceof Region) {
            Region r = (Region) root;
            r.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
            r.setPrefSize(baseWidth, baseHeight);
            r.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        }

        StackPane wrapper = new StackPane(root);
        Scene scene = new Scene(wrapper);

        Runnable applyScale = () -> {
            double w = wrapper.getWidth();
            double h = wrapper.getHeight();
            if (w <= 0 || h <= 0) return;
            double scale = Math.min(w / baseWidth, h / baseHeight);
            root.setScaleX(scale);
            root.setScaleY(scale);
        };

        wrapper.widthProperty().addListener((obs, oldV, newV) -> applyScale.run());
        wrapper.heightProperty().addListener((obs, oldV, newV) -> applyScale.run());
        // Apply once after first layout pass
        Platform.runLater(applyScale);
        return scene;
    }
}
