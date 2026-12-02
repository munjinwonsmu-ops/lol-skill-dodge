package 문진원_Ui_통합;

import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import javax.swing.*;

import 진한별_최태균_보스몹.TeemoBossMovementGame;
import 진한별_최태균_보스몹.VeigarBossMovementGame;
import 송종인_일반몹.GamePanel;
import 김도현_일반몹.BombDodgePanel;

// 발표 파트: 문진원_Ui_통합 — 가짜 바탕화면, 전체화면, 진행 순서
public class LoL_SkillDodge extends MouseAdapter implements ActionListener {
    private static final String NAME = "LoL_SkillDodge";
    private static final Color NAVY = new Color(14, 24, 43);
    private static final String[] STAGES = {"촉수 피하기", "일반전", "티모", "베이가"};

    private static final String[] BOSS_IMAGES = {"teemo.png", "veigar.png"};

    private final JFrame frame = new JFrame(NAME);
    private final CardLayout cards = new CardLayout();
    private final JPanel screens = new JPanel(cards);
    private final Timer stageTimer = new Timer(100, this);
    private final Timer alertTimer = new Timer(2500, this);
    private final Image map = loadImage("rift.png");

    private JPanel activeScreen;
    private int stage;
    private BombDodgePanel training;
    private GamePanel general;
    private TeemoBossMovementGame teemo;
    private VeigarBossMovementGame veigar;

    private int startX, startY, endX, endY;
    private boolean dragging;
    private JPanel desktop, gamePanel;
    private JButton shortcut, start, close, back;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoL_SkillDodge().showDesktop());
    }

    private void showDesktop() {
        Image background = loadImage("bloom.jpg");
        desktop = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.drawImage(background, 0, 0, getWidth(), getHeight(), this);
                drawDragBox(g);
            }
        };
        desktop.setBackground(NAVY);

        shortcut = new JButton(NAME, loadIcon("game.png", 48));
        shortcut.setPreferredSize(new Dimension(148, 84));
        shortcut.setVerticalTextPosition(SwingConstants.BOTTOM);
        shortcut.setHorizontalTextPosition(SwingConstants.CENTER);
        shortcut.setForeground(Color.WHITE);
        shortcut.setContentAreaFilled(false);
        shortcut.setBorder(BorderFactory.createLineBorder(new Color(132, 188, 255)));
        shortcut.setBorderPainted(false);
        shortcut.setFocusable(false);
        shortcut.addMouseListener(this);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 16));
        left.setOpaque(false);
        left.add(shortcut);
        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(12, 0, 12, 12));
        gamePanel = createGamePanel();
        gamePanel.setVisible(false);
        center.add(gamePanel, BorderLayout.CENTER);

        JPanel[] backgroundAreas = {left, center};
        for (int i = 0; i < backgroundAreas.length; i++) {
            backgroundAreas[i].addMouseListener(this);
            backgroundAreas[i].addMouseMotionListener(this);
        }

        Image taskbar = loadImage("taskbar.png");
        JPanel taskbarPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.drawImage(taskbar, 0, 0, getWidth(), getHeight(), this);
            }
        };
        taskbarPanel.setPreferredSize(new Dimension(1, 42));
        desktop.add(left, BorderLayout.WEST);
        desktop.add(center, BorderLayout.CENTER);
        desktop.add(taskbarPanel, BorderLayout.SOUTH);

        screens.add(desktop, "desktop");
        frame.setContentPane(screens);
        frame.setUndecorated(true);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        alertTimer.setRepeats(false);

        JRootPane root = frame.getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "back");
        root.getActionMap().put("back", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                if (activeScreen != null) showMenu();
                else if (gamePanel.isVisible()) gamePanel.setVisible(false);
                else frame.dispose();
            }
        });

        // 테두리 없는 창으로 화면을 채워 일반 창 캡처로 녹화할 수 있게 한다.
        frame.setBounds(frame.getGraphicsConfiguration().getBounds());
        frame.setVisible(true);
    }

    private JPanel createGamePanel() {
        start = new JButton("게임 시작");
        close = new JButton("×");
        close.getAccessibleContext().setAccessibleName("닫기");
        start.addActionListener(this);
        close.addActionListener(this);

        JLabel title = new JLabel(NAME, loadIcon("game.png", 88), SwingConstants.CENTER);
        title.setVerticalTextPosition(SwingConstants.BOTTOM);
        title.setHorizontalTextPosition(SwingConstants.CENTER);
        title.setFont(new Font("Dialog", Font.BOLD, 32));
        title.setForeground(new Color(243, 211, 145));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(6, 13, 27));
        JLabel name = new JLabel("  " + NAME);
        name.setForeground(Color.WHITE);
        header.add(name, BorderLayout.CENTER);
        header.add(close, BorderLayout.EAST);

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.add(start);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(NAVY);
        panel.setBorder(BorderFactory.createLineBorder(new Color(130, 157, 185)));
        panel.add(header, BorderLayout.NORTH);
        panel.add(title, BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        Object source = event.getSource();
        if (source == start) {
            stage = 0;
            playStage();
        } else if (source == close) {
            gamePanel.setVisible(false);
        } else if (source == back) {
            showMenu();
        } else if (source == stageTimer) {
            checkStage();
        } else if (source == alertTimer) {
            playStage();
        }
    }

    private void playStage() {
        try {
            if (stage == 0) {
                training = new BombDodgePanel();
                showScreen(training);
            } else if (stage == 1) {
                general = new GamePanel();
                showScreen(general);
            } else if (stage == 2) {
                teemo = new TeemoBossMovementGame();
                showScreen(teemo);
            } else if (stage == 3) {
                veigar = new VeigarBossMovementGame();
                showScreen(veigar);
            }
            stageTimer.start();
        } catch (IOException | IllegalStateException error) {
            showMenu();
            JOptionPane.showMessageDialog(frame, error.getMessage(), "이미지 오류", JOptionPane.ERROR_MESSAGE);
        }
    }

    // 배열과 if로 진행 순서를 결정한다. 결과는 0(진행), 1(성공), -1(실패)이다.
    private void checkStage() {
        int result = 0;
        if (training != null) result = training.getResult();
        else if (general != null) result = general.getResult();
        else if (teemo != null) result = teemo.getResult();
        else if (veigar != null) result = veigar.getResult();

        if (result == 0) return;
        stopStage();
        if (result < 0) {
            showEnd(STAGES[stage] + " 실패");
            return;
        }

        stage++;
        if (stage == STAGES.length) {
            showEnd("모든 스테이지 클리어!");
        } else if (stage >= 2) {
            Image boss = loadImage(BOSS_IMAGES[stage - 2]);
            showScreen(new BossAlert(STAGES[stage], boss, map));
            alertTimer.restart();
        } else {
            playStage();
        }
    }

    private void stopStage() {
        stageTimer.stop();
        alertTimer.stop();
        if (training != null) training.stopGame();
        if (general != null) general.stopGame();
        if (teemo != null) teemo.stopGame();
        if (veigar != null) veigar.stopGame();
        training = null;
        general = null;
        teemo = null;
        veigar = null;
    }

    private void showEnd(String message) {
        JPanel result = new JPanel(new BorderLayout());
        result.setBackground(NAVY);
        JLabel title = new JLabel(message, SwingConstants.CENTER);
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Dialog", Font.BOLD, 38));
        back = new JButton("시작 화면으로");
        back.addActionListener(this);
        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.add(back);
        result.add(title, BorderLayout.CENTER);
        result.add(buttons, BorderLayout.SOUTH);
        showScreen(result);
        back.requestFocusInWindow();
    }

    private void showScreen(JPanel panel) {
        if (activeScreen != null) screens.remove(activeScreen);
        activeScreen = panel;
        screens.add(activeScreen, "active");
        cards.show(screens, "active");
        activeScreen.requestFocusInWindow();
    }

    private void showMenu() {
        stopStage();
        cards.show(screens, "desktop");
        if (activeScreen != null) screens.remove(activeScreen);
        activeScreen = null;
        gamePanel.setVisible(true);
        start.requestFocusInWindow();
    }

    @Override
    public void mouseClicked(MouseEvent event) {
        if (event.getButton() != MouseEvent.BUTTON1) return;

        if (event.getSource() == shortcut) {
            shortcut.setBorderPainted(true);
            if (event.getClickCount() == 2) gamePanel.setVisible(true);
        } else {
            shortcut.setBorderPainted(false);
        }
    }

    @Override
    public void mousePressed(MouseEvent event) {
        if (event.getSource() == shortcut || event.getButton() != MouseEvent.BUTTON1) return;

        // 마우스 좌표에 배경 패널의 위치를 더해 바탕화면 기준으로 바꾼다.
        startX = event.getX() + event.getComponent().getX();
        startY = event.getY() + event.getComponent().getY();
        endX = startX;
        endY = startY;
        dragging = true;
    }

    @Override
    public void mouseDragged(MouseEvent event) {
        if (dragging) {
            endX = event.getX() + event.getComponent().getX();
            endY = event.getY() + event.getComponent().getY();
            desktop.repaint();
        }
    }

    @Override
    public void mouseReleased(MouseEvent event) {
        if (dragging && event.getButton() == MouseEvent.BUTTON1) {
            dragging = false;
            desktop.repaint();
        }
    }

    private void drawDragBox(Graphics g) {
        if (!dragging || (startX == endX && startY == endY)) return;

        int x = startX;
        int y = startY;
        if (endX < x) x = endX;
        if (endY < y) y = endY;
        int width = Math.abs(endX - startX);
        int height = Math.abs(endY - startY);
        g.setColor(new Color(70, 155, 255, 65));
        g.fillRect(x, y, width, height);
        g.setColor(new Color(104, 182, 255));
        g.fillRect(x, y, width + 1, 1);
        g.fillRect(x, y + height, width + 1, 1);
        g.fillRect(x, y, 1, height + 1);
        g.fillRect(x + width, y, 1, height + 1);
    }

    private Image loadImage(String file) {
        return new ImageIcon(getClass().getResource("/images/" + file)).getImage();
    }

    private ImageIcon loadIcon(String file, int size) {
        return new ImageIcon(loadImage(file).getScaledInstance(size, size, Image.SCALE_SMOOTH));
    }
}
