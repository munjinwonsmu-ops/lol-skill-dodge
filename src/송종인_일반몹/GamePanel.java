package 송종인_일반몹;

// 발표 파트: 송종인_일반몹 — 아이템으로 일반 적 처치
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import 문진원_Ui_통합.HealthBar;

public class GamePanel extends JPanel implements ActionListener, KeyListener {
    private static final long SPEED_DURATION_MS = 4000L;

    private static final int width = 960;
    private static final int height = 540;

    private BufferedImage map;
    private BufferedImage swordImg;
    private BufferedImage potionImg;
    private BufferedImage speedImg;

    private Timer timer;
    private int frameCount = 0;
    private boolean isVictory = false;
    private boolean isGameOver = false;

    private double playerX;
    private double playerY;
    private final int playerSize = 44;
    private final double basePlayerSpeed = 5.0;
    private double playerSpeed = basePlayerSpeed;
    private final List<Long> speedBoostEndTimes = new ArrayList<>();

    private final int maxHp = 5;
    private int playerHp = 5;
    private long lastPlayerHitTime = 0;

    private final boolean[] keys = new boolean[256];

    private double enemyX;
    private double enemyY;
    private final int enemySize = 76;
    private double enemyVx = 3.0;
    private final int enemyMaxHp = 5;
    private int enemyHp = 5;

    private final List<FallingItem> items = new ArrayList<>();
    private final List<EnemyBullet> bullets = new ArrayList<>();
    private final Random random = new Random();

    public GamePanel() {
        this.playerX = width / 2.0;
        this.playerY = height - 110;
        this.enemyX = width / 2.0;
        this.enemyY = Math.max(140, height * 0.18);

        setPreferredSize(new Dimension(width, height));
        setBackground(new Color(18, 22, 32));
        setFocusable(true);
        addKeyListener(this);
        addFocusListener(new FocusAdapter() {
            public void focusLost(FocusEvent event) {
                clearKeys();
            }
        });

        loadImages();

        timer = new Timer(16, this);
        timer.start();
    }

    private void loadImages() {
        map = loadImage("rift.png");
        swordImg = loadImage("sword.png");
        potionImg = loadImage("potion.png");
        speedImg = loadImage("speed.png");
    }

    private BufferedImage loadImage(String file) {
        try {
            return ImageIO.read(GamePanel.class.getResource("/images/" + file));
        } catch (IOException | IllegalArgumentException error) {
            throw new IllegalStateException("이미지를 열 수 없습니다. " + file, error);
        }
    }

    public int getResult() {
        if (isVictory) return 1;
        if (isGameOver) return -1;
        return 0;
    }

    public void stopGame() {
        timer.stop();
        clearKeys();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (!isVictory && !isGameOver) {
            update();
        }
        repaint();
    }

    private void update() {
        frameCount++;
        long now = System.currentTimeMillis();

        updateSpeedBuffs(now);

        if ((keys[KeyEvent.VK_LEFT] || keys[KeyEvent.VK_A]) && playerX - playerSize / 2.0 > 0) playerX -= playerSpeed;
        if ((keys[KeyEvent.VK_RIGHT] || keys[KeyEvent.VK_D]) && playerX + playerSize / 2.0 < width) playerX += playerSpeed;
        if ((keys[KeyEvent.VK_UP] || keys[KeyEvent.VK_W]) && playerY - playerSize / 2.0 > 0) playerY -= playerSpeed;
        if ((keys[KeyEvent.VK_DOWN] || keys[KeyEvent.VK_S]) && playerY + playerSize / 2.0 < height) playerY += playerSpeed;

        enemyX += enemyVx;
        if (enemyX - enemySize / 2.0 <= 20 || enemyX + enemySize / 2.0 >= width - 20) {
            enemyVx = -enemyVx;
        }

        if (frameCount % 60 == 0) {
            bullets.add(new EnemyBullet(enemyX, enemyY + enemySize / 2.0, 0, 4.5));
        }

        if (frameCount % 70 == 0) {
            int spawnRange = Math.max(100, width - 100);
            int x = 50 + random.nextInt(spawnRange);
            int roll = random.nextInt(3);
            ItemType type = (roll == 0) ? ItemType.SWORD : (roll == 1) ? ItemType.POTION : ItemType.SPEED;
            items.add(new FallingItem(x, -30, type));
        }

        Iterator<FallingItem> itemIt = items.iterator();
        while (itemIt.hasNext()) {
            FallingItem item = itemIt.next();
            item.y += item.vy;

            if (item.y > height + 40) {
                itemIt.remove();
                continue;
            }

            double dist = Math.hypot(playerX - item.x, playerY - item.y);
            if (dist < (playerSize / 2.0) + (item.size / 2.0)) {
                applyItemEffect(item.type, now);
                itemIt.remove();

                if (enemyHp <= 0) {
                    enemyHp = 0;
                    isVictory = true;
                    timer.stop();
                    return;
                }
            }
        }

        Iterator<EnemyBullet> bulletIt = bullets.iterator();
        while (bulletIt.hasNext()) {
            EnemyBullet b = bulletIt.next();
            b.x += b.vx;
            b.y += b.vy;

            if (b.y > height + 30) {
                bulletIt.remove();
                continue;
            }

            double dist = Math.hypot(playerX - b.x, playerY - b.y);
            if (dist < (playerSize / 2.0) + b.radius) {
                bulletIt.remove();
                long hitNow = System.currentTimeMillis();
                if (hitNow - lastPlayerHitTime > 500) {
                    lastPlayerHitTime = hitNow;
                    playerHp--;
                    if (playerHp <= 0) {
                        playerHp = 0;
                        isGameOver = true;
                        timer.stop();
                        return;
                    }
                }
            }
        }
    }

    private void updateSpeedBuffs(long now) {
        Iterator<Long> it = speedBoostEndTimes.iterator();
        while (it.hasNext()) {
            if (it.next() <= now) {
                it.remove();
            }
        }
        playerSpeed = basePlayerSpeed + speedBoostEndTimes.size();
    }

    private void applyItemEffect(ItemType type, long now) {
        switch (type) {
            case SWORD:
                enemyHp--;
                break;
            case POTION:
                if (playerHp < maxHp) {
                    playerHp++;
                }
                break;
            case SPEED:
                speedBoostEndTimes.add(now + SPEED_DURATION_MS);
                updateSpeedBuffs(now);
                break;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.scale(getWidth() / (double) width, getHeight() / (double) height);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.drawImage(map, 0, 0, width, height, null);
        g2d.setColor(new Color(0, 0, 0, 82));
        g2d.fillRect(0, 0, width, height);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 1. 단일 적 그리기 + 상단 체력 5칸 표시
        g2d.setColor(new Color(175, 55, 85));
        g2d.fillOval((int) (enemyX - enemySize / 2.0), (int) (enemyY - enemySize / 2.0), enemySize, enemySize);
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("맑은 고딕", Font.BOLD, 14));
        drawCenteredString(g2d, "ENEMY", (int) enemyX, (int) (enemyY + 5));

        int barWidth = 130;
        int cellGap = 4;
        int cellWidth = (barWidth - cellGap * (enemyMaxHp - 1)) / enemyMaxHp;
        int barStartX = (int) (enemyX - barWidth / 2.0);
        int barStartY = (int) (enemyY - enemySize / 2.0 - 22);
        for (int i = 0; i < enemyMaxHp; i++) {
            int cx = barStartX + i * (cellWidth + cellGap);
            if (i < enemyHp) {
                g2d.setColor(new Color(235, 65, 65));
                g2d.fillRect(cx, barStartY, cellWidth, 12);
            } else {
                g2d.setColor(new Color(60, 60, 70));
                g2d.fillRect(cx, barStartY, cellWidth, 12);
            }
            g2d.setColor(Color.WHITE);
            g2d.drawRect(cx, barStartY, cellWidth, 12);
        }

        // 2. 낙하 아이템 그리기
        for (FallingItem item : items) {
            BufferedImage img = getImageByType(item.type);
            int drawX = (int) (item.x - item.size / 2.0);
            int drawY = (int) (item.y - item.size / 2.0);

            if (img != null) {
                g2d.drawImage(img, drawX, drawY, item.size, item.size, null);
            } else {
                if (item.type == ItemType.SWORD) g2d.setColor(Color.LIGHT_GRAY);
                else if (item.type == ItemType.POTION) g2d.setColor(Color.PINK);
                else g2d.setColor(Color.YELLOW);
                g2d.fillOval(drawX, drawY, item.size, item.size);
            }
        }

        // 3. 적 탄막 그리기
        g2d.setColor(new Color(120, 220, 255));
        for (EnemyBullet b : bullets) {
            g2d.fillOval((int) (b.x - b.radius), (int) (b.y - b.radius), b.radius * 2, b.radius * 2);
        }

        // 4. 플레이어 그리기
        g2d.setColor(speedBoostEndTimes.isEmpty() ? new Color(70, 180, 255) : new Color(255, 215, 70));
        g2d.fillOval((int) (playerX - playerSize / 2.0), (int) (playerY - playerSize / 2.0), playerSize, playerSize);
        g2d.setColor(Color.BLACK);
        g2d.setFont(new Font("맑은 고딕", Font.BOLD, 12));
        drawCenteredString(g2d, "P", (int) playerX, (int) (playerY + 4));

        // 5. 좌측 상단 HUD
        g2d.setColor(new Color(0, 0, 0, 178));
        g2d.fillRoundRect(12, 8, 306, 31, 10, 10);
        g2d.fillRoundRect(328, 8, 544, 31, 10, 10);
        g2d.setColor(Color.WHITE);

        g2d.setFont(new Font("맑은 고딕", Font.BOLD, 15));
        String speedText = String.format("이동속도: %.1f", playerSpeed);
        if (!speedBoostEndTimes.isEmpty()) {
            long maxEnd = 0;
            for (long end : speedBoostEndTimes) {
                if (end > maxEnd) maxEnd = end;
            }
            double remainingSec = Math.max(0.0, (maxEnd - System.currentTimeMillis()) / 1000.0);
            speedText += String.format(" (버프 %.1f초 남음)", remainingSec);
            g2d.setColor(new Color(255, 215, 70));
        }
        g2d.drawString(speedText, 20, 28);

        g2d.setFont(new Font("맑은 고딕", Font.PLAIN, 13));
        g2d.setColor(new Color(190, 200, 215));
        g2d.drawString("2. 일반전  ·  방향키 / WASD  ·  검 5개로 적 처치  ·  물약은 회복, 속도 아이템은 4초 가속", 338, 28);
        HealthBar.draw(g2d, playerHp, maxHp);
        g2d.dispose();
    }

    private BufferedImage getImageByType(ItemType type) {
        if (type == ItemType.SWORD) return swordImg;
        if (type == ItemType.POTION) return potionImg;
        return speedImg;
    }

    private void drawCenteredString(Graphics2D g, String text, int centerX, int y) {
        FontMetrics fm = g.getFontMetrics();
        int x = centerX - fm.stringWidth(text) / 2;
        g.drawString(text, x, y);
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();
        if (0 <= code && code < keys.length) keys[code] = true;
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int code = e.getKeyCode();
        if (0 <= code && code < keys.length) keys[code] = false;
    }

    @Override
    public void keyTyped(KeyEvent e) {}

    private void clearKeys() {
        for (int i = 0; i < keys.length; i++) keys[i] = false;
    }

    private enum ItemType {
        SWORD, POTION, SPEED
    }

    private static class FallingItem {
        double x, y, vy = 3.2;
        int size = 38;
        ItemType type;

        FallingItem(double x, double y, ItemType type) {
            this.x = x;
            this.y = y;
            this.type = type;
        }
    }

    private static class EnemyBullet {
        double x, y, vx, vy;
        int radius = 8;

        EnemyBullet(double x, double y, double vx, double vy) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
        }
    }
}
