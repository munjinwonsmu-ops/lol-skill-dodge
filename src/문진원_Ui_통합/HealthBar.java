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
    private static final int X = 384; // 체력바 왼쪽 X좌표
    private static final int BOTTOM_Y = 501; // 화면 아래에 놓을 때 기본 Y좌표
    // 바깥 테두리와 그 안에 채울 영역의 크기
    private static final int WIDTH = 192;
    private static final int HEIGHT = 31;
    private static final int BAR_WIDTH = 149;
    private static final int BAR_HEIGHT = 19;
    private static final Font FONT = new Font("Dialog", Font.BOLD, 12);
    // 모든 스테이지에서 같은 테두리 그림을 사용
    private static final Image FRAME = new ImageIcon(
            HealthBar.class.getResource("/images/health-frame.png")).getImage();

    public static void draw(Graphics graphics, int hp, int maxHp) {
        draw(graphics, hp, maxHp, BOTTOM_Y); // 높이를 따로 안 받으면 기본 위치
    }

    // 촉수 피하기처럼 위치를 따로 정할 때는 Y좌표를 함께 받음
    public static void draw(Graphics graphics, int hp, int maxHp, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        // 체력이 0보다 작거나 최대 체력을 넘지 않도록 맞춤
        int current = Math.max(0, Math.min(hp, maxHp));
        int barX = X + 34;
        int barY = y + 6;

        // 빈 칸을 먼저 그린 뒤 남은 체력만큼 초록색으로 채움
        g.setColor(new Color(26, 38, 36));
        g.fillRect(barX, barY, BAR_WIDTH, BAR_HEIGHT);
        g.setPaint(new GradientPaint(0, barY, new Color(125, 217, 96),
                0, barY + BAR_HEIGHT, new Color(45, 121, 63)));
        g.fillRect(barX, barY, BAR_WIDTH * current / maxHp, BAR_HEIGHT);
        // 초록색 칸 위에 테두리 그림을 올림
        g.drawImage(FRAME, X, y, WIDTH, HEIGHT, null);

        g.setFont(FONT);
        g.setColor(new Color(237, 220, 178));
        g.drawString("HP", X + 8, y + 20);
        g.setColor(Color.WHITE);
        String amount = current + " / " + maxHp;
        // 현재 체력과 최대 체력을 막대 가운데에 적기
        int amountX = barX + (BAR_WIDTH - g.getFontMetrics().stringWidth(amount)) / 2;
        g.drawString(amount, amountX, y + 20);
        g.dispose(); // 다른 그림의 글꼴이나 색에 영향을 주지 않도록 복사본 정리
    }
}
