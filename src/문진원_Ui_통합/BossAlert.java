package 문진원_Ui_통합;

import java.awt.*; // 배경, 경고 띠, 글자 그리기
import javax.swing.*; // 경고 화면에 쓸 JPanel

// 발표 파트: 문진원_Ui_통합 — 보스전 직전에 표시하는 경고 화면
final class BossAlert extends JPanel {
    private final String name; // 화면에 표시할 다음 보스 이름
    private final Image boss; // 다음 보스 그림
    private final Image map; // 경고 뒤에 깔리는 협곡 배경

    // 스테이지 관리 코드에서 받은 이름과 그림을 저장
    BossAlert(String name, Image boss, Image map) {
        this.name = name;
        this.boss = boss;
        this.map = map;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        // 복사본을 써서 확대나 색 변경이 원래 그래픽에 남지 않게 함
        Graphics2D g = (Graphics2D) graphics.create();
        // 960 × 540 기준으로 그린 것을 실제 화면에 맞춰 확대
        g.scale(getWidth() / 960.0, getHeight() / 540.0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        // 협곡을 먼저 그리고 어두운 색을 덮음
        g.drawImage(map, 0, 0, 960, 540, this);
        g.setColor(new Color(30, 3, 10, 207));
        g.fillRect(0, 0, 960, 540);

        // 보스는 원래 가로세로 비율을 유지하고 화면 가운데에 둠
        int imageHeight = 266;
        int imageWidth = imageHeight * boss.getWidth(this) / boss.getHeight(this);
        g.drawImage(boss, (960 - imageWidth) / 2, 34, imageWidth, imageHeight, this);

        // 아래쪽 경고 띠의 바탕과 위아래 테두리
        g.setColor(new Color(65, 6, 17, 240));
        g.fillRect(0, 328, 960, 116);
        g.setColor(new Color(240, 54, 66));
        g.fillRect(0, 328, 960, 3);
        g.fillRect(0, 441, 960, 3);
        // 사선 무늬를 일정한 간격으로 반복해서 그림
        for (int x = -18; x < 960; x += 23) {
            int[] xs = {x, x + 9, x + 21, x + 12};
            g.fillPolygon(xs, new int[]{331, 331, 342, 342}, 4);
            g.fillPolygon(xs, new int[]{430, 430, 441, 441}, 4);
        }

        // 마름모와 느낌표를 경고 문구 위에 그림
        int[] diamondX = {480, 512, 480, 448};
        int[] diamondY = {291, 323, 355, 323};
        g.setColor(new Color(31, 6, 14));
        g.fillPolygon(diamondX, diamondY, 4);
        g.setColor(new Color(255, 88, 94));
        g.setStroke(new BasicStroke(3));
        g.drawPolygon(diamondX, diamondY, 4);
        g.setFont(new Font("Dialog", Font.BOLD, 33));
        drawCentered(g, "!", 335);

        // 경고 문구 아래에 지금 나올 보스의 이름 표시
        g.setColor(new Color(255, 93, 101));
        g.setFont(new Font("SansSerif", Font.BOLD, 63));
        drawCentered(g, "BOSS ALERT", 410);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Dialog", Font.BOLD, 29));
        drawCentered(g, name, 490);
        g.dispose(); // 이 화면에서 만든 그래픽 복사본 정리
    }

    // 글자 너비를 빼고 남은 공간을 반으로 나누면 시작 X좌표가 됨
    private void drawCentered(Graphics g, String text, int y) {
        int left = (960 - g.getFontMetrics().stringWidth(text)) / 2;
        g.drawString(text, left, y);
    }
}
