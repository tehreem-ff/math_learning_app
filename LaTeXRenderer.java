package com.mathapp.util;

import org.scilab.forge.jlatexmath.TeXConstants;
import org.scilab.forge.jlatexmath.TeXFormula;
import org.scilab.forge.jlatexmath.TeXIcon;

import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.util.logging.Level;
import java.util.logging.Logger;


public class LaTeXRenderer {

    private static final Logger LOGGER =
            Logger.getLogger(LaTeXRenderer.class.getName());

    public static final float DEFAULT_SIZE = 24f;
    public static final Color DEFAULT_BACKGROUND = new Color(0, 0, 0, 0);
    public static final Color DEFAULT_FOREGROUND = Color.BLACK;


    private LaTeXRenderer() {}

    public static ImageView render(String latex) {
        return render(latex, DEFAULT_SIZE, DEFAULT_FOREGROUND, DEFAULT_BACKGROUND);
    }

    public static ImageView render(String latex, float size) {
        return render(latex, size, DEFAULT_FOREGROUND, DEFAULT_BACKGROUND);
    }

    public static ImageView render(String latex,
                                   float  size,
                                   Color  foreground,
                                   Color  background) {

        ImageView imageView = new ImageView();
        imageView.setPreserveRatio(true);
        imageView.setSmooth(true);

        if (latex == null || latex.isBlank()) {
            LOGGER.warning("LaTeXRenderer.render() called with blank input.");
            return imageView;
        }

        try {
            Image fxImage = latexToFXImage(latex, size, foreground, background);
            imageView.setImage(fxImage);

        } catch (Exception e) {
            LOGGER.log(Level.SEVERE,
                    "Failed to render LaTeX: [" + latex + "]", e);
        }

        return imageView;
    }

    public static void renderInto(javafx.scene.layout.Pane container,
                                  String latex) {
        renderInto(container, latex, DEFAULT_SIZE);
    }

    public static void renderInto(javafx.scene.layout.Pane container,
                                  String latex,
                                  float  size) {
        container.getChildren().clear();
        ImageView view = render(latex, size);
        container.getChildren().add(view);
    }


    private static Image latexToFXImage(String latex,
                                        float  size,
                                        Color  foreground,
                                        Color  background) {

        TeXFormula formula = new TeXFormula(latex);

        TeXIcon icon = formula.createTeXIcon(TeXConstants.STYLE_DISPLAY, size);

        icon.setInsets(new Insets(4, 4, 4, 4));

        int width  = icon.getIconWidth();
        int height = icon.getIconHeight();

        BufferedImage buffered = new BufferedImage(
                width, height, BufferedImage.TYPE_INT_ARGB);

        Graphics2D g2 = buffered.createGraphics();
        applyRenderingHints(g2);
        g2.setColor(background);
        g2.fillRect(0, 0, width, height);

        icon.setForeground(foreground);
        icon.paintIcon(new JLabel(), g2, 0, 0);
        g2.dispose();

        return SwingFXUtils.toFXImage(buffered, null);
    }

    private static void applyRenderingHints(Graphics2D g2) {
        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(
                RenderingHints.KEY_RENDERING,
                RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(
                RenderingHints.KEY_FRACTIONALMETRICS,
                RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }
}