package 문진원_Ui_통합;

import java.awt.*;

// 발표 파트: 문진원_Ui_통합 — 보스전 직전에 표시하는 경고 화면
final class BossAlert extends BufferedGamePanel {
    private final String name;
    private final Image boss;
    private final Image map;

    BossAlert(String name, Image boss, Image map) {
        this.name = name;
        this.boss = boss;
        this.map = map;
    }

    @Override
    protected void drawFrame(Graphics2D g) {
        g.scale(getWidth() / 960.0, getHeight() / 540.0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(map, 0, 0, 960, 540, this);
        g.setColor(new Color(30, 3, 10, 207));
        g.fillRect(0, 0, 960, 540);

        int imageHeight = 266;
        int imageWidth = imageHeight * boss.getWidth(this) / boss.getHeight(this);
        g.drawImage(boss, (960 - imageWidth) / 2, 34, imageWidth, imageHeight, this);

        g.setColor(new Color(65, 6, 17, 240));
        g.fillRect(0, 328, 960, 116);
        g.setColor(new Color(240, 54, 66));
        g.fillRect(0, 328, 960, 3);
        g.fillRect(0, 441, 960, 3);
        for (int x = -18; x < 960; x += 23) {
            int[] xs = {x, x + 9, x + 21, x + 12};
            g.fillPolygon(xs, new int[]{331, 331, 342, 342}, 4);
            g.fillPolygon(xs, new int[]{430, 430, 441, 441}, 4);
        }

        int[] diamondX = {480, 512, 480, 448};
        int[] diamondY = {291, 323, 355, 323};
        g.setColor(new Color(31, 6, 14));
        g.fillPolygon(diamondX, diamondY, 4);
        g.setColor(new Color(255, 88, 94));
        g.setStroke(new BasicStroke(3));
        g.drawPolygon(diamondX, diamondY, 4);
        g.setFont(new Font("Dialog", Font.BOLD, 33));
        drawCentered(g, "!", 335);

        g.setColor(new Color(255, 93, 101));
        g.setFont(new Font("SansSerif", Font.BOLD, 63));
        drawCentered(g, "BOSS ALERT", 410);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Dialog", Font.BOLD, 29));
        drawCentered(g, name, 490);
    }

    private void drawCentered(Graphics g, String text, int y) {
        int left = (960 - g.getFontMetrics().stringWidth(text)) / 2;
        g.drawString(text, left, y);
    }
}
