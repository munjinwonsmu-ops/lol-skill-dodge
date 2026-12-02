package 문진원_Ui_통합;

import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import javax.swing.ImageIcon;

// 발표 파트: 문진원_Ui_통합 — 네 스테이지가 함께 쓰는 체력바
public class HealthBar {
    private static final int X = 384;
    private static final int BOTTOM_Y = 501;
    private static final int WIDTH = 192;
    private static final int HEIGHT = 31;
    private static final int BAR_WIDTH = 149;
    private static final int BAR_HEIGHT = 19;
    private static final Font FONT = new Font("Dialog", Font.BOLD, 12);
    private static final Image FRAME = new ImageIcon(
            HealthBar.class.getResource("/images/health-frame.png")).getImage();

    public static void draw(Graphics graphics, int hp, int maxHp) {
        draw(graphics, hp, maxHp, BOTTOM_Y);
    }

    public static void draw(Graphics graphics, int hp, int maxHp, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        int current = Math.max(0, Math.min(hp, maxHp));
        int barX = X + 34;
        int barY = y + 6;

        g.setColor(new Color(26, 38, 36));
        g.fillRect(barX, barY, BAR_WIDTH, BAR_HEIGHT);
        g.setPaint(new GradientPaint(0, barY, new Color(125, 217, 96),
                0, barY + BAR_HEIGHT, new Color(45, 121, 63)));
        g.fillRect(barX, barY, BAR_WIDTH * current / maxHp, BAR_HEIGHT);
        g.drawImage(FRAME, X, y, WIDTH, HEIGHT, null);

        g.setFont(FONT);
        g.setColor(new Color(237, 220, 178));
        g.drawString("HP", X + 8, y + 20);
        g.setColor(Color.WHITE);
        String amount = current + " / " + maxHp;
        int amountX = barX + (BAR_WIDTH - g.getFontMetrics().stringWidth(amount)) / 2;
        g.drawString(amount, amountX, y + 20);
        g.dispose();
    }
}
