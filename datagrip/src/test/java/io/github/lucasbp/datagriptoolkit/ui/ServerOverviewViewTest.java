package io.github.lucasbp.datagriptoolkit.ui;

import io.github.lucasbp.datagriptoolkit.mysql.SqlExecutor;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ServerOverviewViewTest {
    @Test void rendersDashboardAndReflectsVerifiedLoadingAndFailureStates() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                var view = new ServerOverviewView();
                assertTrue(labels(view).contains("●  Not checked"));
                view.loading();
                assertTrue(labels(view).contains("●  Checking connection…"));
                view.display(new SqlExecutor.QueryResult(List.of("Property", "Value"), List.of(
                    List.of("server hostname", "sample-aurora-mysql"), List.of("version", "8.0.40"),
                    List.of("edition", "Aurora MySQL"), List.of("server port", "3306"),
                    List.of("uptime", "183600"), List.of("threads connected", "24"),
                    List.of("max connections", "1000"), List.of("max used connections", "81"),
                    List.of("threads running", "3"), List.of("read only", "0"),
                    List.of("authenticated account", "administrator@%"), List.of("current schema", "sample_app"),
                    List.of("connection id", "2841"), List.of("autocommit", "ON"),
                    List.of("transaction isolation", "REPEATABLE-READ"), List.of("version compile os", "Linux"),
                    List.of("version compile machine", "aarch64"), List.of("character set server", "utf8mb4"),
                    List.of("collation server", "utf8mb4_0900_ai_ci"), List.of("time zone", "UTC"),
                    List.of("system time zone", "UTC"), List.of("sql mode", "STRICT_TRANS_TABLES,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION"),
                    List.of("questions", "2850491"), List.of("connections", "14931"),
                    List.of("slow queries", "7"), List.of("bytes received", "72943618"), List.of("bytes sent", "287329174"))));
                assertTrue(labels(view).contains("●  Connection verified"));
                assertTrue(labels(view).contains("2d 3h"));
                view.setSize(1180, 780);
                layout(view);
                var image = new BufferedImage(1180, 780, BufferedImage.TYPE_INT_ARGB);
                var graphics = image.createGraphics();
                view.paint(graphics);
                graphics.dispose();
                var output = Path.of("build", "preview", "server-info.png");
                Files.createDirectories(output.getParent());
                assertTrue(ImageIO.write(image, "png", output.toFile()));
                view.failed();
                assertTrue(labels(view).contains("●  Connection unavailable"));
                assertFalse(labels(view).contains("●  Connection verified"));
            } catch (Exception problem) { throw new AssertionError(problem); }
        });
    }

    private static List<String> labels(Container parent) {
        var result = new ArrayList<String>();
        for (var child : parent.getComponents()) {
            if (child instanceof JLabel label) result.add(label.getText());
            if (child instanceof Container container) result.addAll(labels(container));
        }
        return result;
    }

    private static void layout(Container parent) {
        parent.doLayout();
        for (var child : parent.getComponents()) if (child instanceof Container container) layout(container);
    }
}
