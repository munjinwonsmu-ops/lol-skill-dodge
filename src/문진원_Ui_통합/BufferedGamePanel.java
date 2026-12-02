package 문진원_Ui_통합;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;

public abstract class BufferedGamePanel extends JPanel {
    private BufferedImage frame;

    @Override
    protected final void paintComponent(Graphics graphics) {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;

        if (frame == null || frame.getWidth() != width || frame.getHeight() != height) {
            frame = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        }

        // 배경과 캐릭터를 이미지에 모두 그린 뒤 화면에 한 번에 표시한다.
        Graphics2D drawing = frame.createGraphics();
        try {
            drawFrame(drawing);
        } finally {
            drawing.dispose();
        }
        graphics.drawImage(frame, 0, 0, this);
    }

    protected abstract void drawFrame(Graphics2D graphics);
}
