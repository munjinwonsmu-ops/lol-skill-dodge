package 문진원_Ui_통합;

import java.awt.*; // 창 크기, 색상, 화면 그리기에 사용
import java.awt.event.*; // 마우스와 버튼 입력 처리
import java.io.IOException;
import javax.swing.*; // 창, 패널, 버튼, 타이머 사용

import 진한별_최태균_보스몹.TeemoBossMovementGame;
import 진한별_최태균_보스몹.VeigarBossMovementGame;
import 송종인_일반몹.GamePanel;
import 김도현_일반몹.BombDodgePanel;

// 발표 파트: 문진원_Ui_통합 — 가짜 바탕화면, 전체화면, 진행 순서
public class LoL_SkillDodge extends MouseAdapter implements ActionListener {
    private static final String NAME = "LoL_SkillDodge";
    private static final Color NAVY = new Color(14, 24, 43);
    // 배열에 적힌 순서대로 게임을 진행함
    private static final String[] STAGES = {"촉수 피하기", "일반전", "티모", "베이가"};

    private static final String[] BOSS_IMAGES = {"teemo.png", "veigar.png"};

    // 창 하나에서 CardLayout으로 바탕화면과 게임 화면을 바꿈
    private final JFrame frame = new JFrame(NAME);
    private final CardLayout cards = new CardLayout();
    private final JPanel screens = new JPanel(cards);
    private final Timer stageTimer = new Timer(100, this); // 0.1초마다 현재 판의 결과 확인
    private final Timer alertTimer = new Timer(2500, this); // 보스 경고를 2.5초 띄우는 타이머
    private final Image map = loadImage("rift.png");

    private JPanel activeScreen; // 지금 표시 중인 게임, 경고 또는 결과 화면
    private int stage;
    // 플레이 중인 패널만 만들어 두고, 스테이지가 끝나면 비움
    private BombDodgePanel training;
    private GamePanel general;
    private TeemoBossMovementGame teemo;
    private VeigarBossMovementGame veigar;

    private int startX, startY, endX, endY; // 마우스 드래그 시작점과 현재 끝점
    private boolean dragging;
    private JPanel desktop, gamePanel;
    private JButton shortcut, start, close, back;

    public static void main(String[] args) {
        // 스윙이 화면을 처리하는 스레드에서 시작 화면을 만듦
        SwingUtilities.invokeLater(() -> new LoL_SkillDodge().showDesktop());
    }

    private void showDesktop() {
        // 바탕화면을 먼저 준비하고 게임 메뉴는 숨겨 둠
        Image background = loadImage("bloom.jpg");
        desktop = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.drawImage(background, 0, 0, getWidth(), getHeight(), this);
                drawDragBox(g); // 드래그 중일 때만 선택 영역을 그림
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
        shortcut.addMouseListener(this); // 더블 클릭하면 게임 메뉴를 열기 위해 등록

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 16));
        left.setOpaque(false);
        left.add(shortcut);
        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(12, 0, 12, 12));
        gamePanel = createGamePanel();
        gamePanel.setVisible(false);
        center.add(gamePanel, BorderLayout.CENTER);

        // 아이콘 주변과 메뉴 주변의 빈 영역에서도 드래그할 수 있게 함
        JPanel[] backgroundAreas = {left, center};
        for (int i = 0; i < backgroundAreas.length; i++) {
            backgroundAreas[i].addMouseListener(this);
            backgroundAreas[i].addMouseMotionListener(this);
        }

        // 작업 표시줄 그림은 바탕화면 아래쪽에 붙임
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
        alertTimer.setRepeats(false); // 경고가 끝났을 때 보스전은 한 번만 시작

        // 다른 버튼이나 패널에 포커스가 있어도 ESC를 받을 수 있게 연결
        JRootPane root = frame.getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "back");
        root.getActionMap().put("back", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                // 게임 화면이면 메뉴, 메뉴가 열려 있으면 바탕화면으로 돌아감
                if (activeScreen != null) showMenu();
                else if (gamePanel.isVisible()) gamePanel.setVisible(false);
                else frame.dispose();
            }
        });

        // 모니터 전체를 게임 창으로 사용
        GraphicsDevice screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        screen.setFullScreenWindow(frame);
    }

    // 시작 버튼과 닫기 버튼이 있는 게임 메뉴 만들기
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
        // 같은 함수에서 버튼과 타이머를 구분해서 처리함
        Object source = event.getSource();
        if (source == start) {
            stage = 0; // 게임을 새로 시작하면 촉수 피하기부터 진행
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

    // 현재 번호에 맞는 팀원 스테이지 패널을 만들어 화면에 넣음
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
            stageTimer.start(); // 화면을 띄운 뒤 결과 확인 시작
        } catch (IOException | IllegalStateException error) {
            // 이미지 준비에 실패하면 메뉴로 돌아가고 어떤 오류인지 보여 줌
            showMenu();
            JOptionPane.showMessageDialog(frame, error.getMessage(), "이미지 오류", JOptionPane.ERROR_MESSAGE);
        }
    }

    // 배열과 if로 진행 순서를 결정한다. 결과는 0(진행), 1(성공), -1(실패)이다.
    private void checkStage() {
        // 지금 만들어져 있는 패널 하나에서 결과를 가져옴
        int result = 0;
        if (training != null) result = training.getResult();
        else if (general != null) result = general.getResult();
        else if (teemo != null) result = teemo.getResult();
        else if (veigar != null) result = veigar.getResult();

        if (result == 0) return; // 진행 중이면 다음 타이머까지 기다림
        stopStage(); // 이전 게임의 타이머를 먼저 끔
        if (result < 0) {
            showEnd(STAGES[stage] + " 실패");
            return;
        }

        stage++; // 성공했을 때만 다음 번호로 넘어감
        if (stage == STAGES.length) {
            showEnd("모든 스테이지 클리어!");
        } else if (stage >= 2) {
            // 티모와 베이가 전에는 경고 화면을 먼저 띄움
            Image boss = loadImage(BOSS_IMAGES[stage - 2]);
            showScreen(new BossAlert(STAGES[stage], boss, map));
            alertTimer.restart();
        } else {
            playStage();
        }
    }

    // 화면을 바꾸기 전에 진행 중인 타이머와 게임 패널 정리
    private void stopStage() {
        stageTimer.stop();
        alertTimer.stop();
        if (training != null) training.stopGame();
        if (general != null) general.stopGame();
        if (teemo != null) teemo.stopGame();
        if (veigar != null) veigar.stopGame();
        // 정리한 패널은 다음 결과 확인 때 다시 읽지 않도록 비워 둠
        training = null;
        general = null;
        teemo = null;
        veigar = null;
    }

    // 성공이나 실패 메시지와 시작 화면으로 돌아가는 버튼 표시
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

    // 전에 쓰던 카드를 빼고 전달받은 패널을 같은 창에 넣음
    private void showScreen(JPanel panel) {
        if (activeScreen != null) screens.remove(activeScreen);
        activeScreen = panel;
        screens.add(activeScreen, "active");
        cards.show(screens, "active");
        // 새 패널이 방향키 같은 입력을 바로 받을 수 있게 함
        activeScreen.requestFocusInWindow();
    }

    // 게임 화면을 닫은 뒤 바탕화면에 있는 메뉴 다시 띄우기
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
            // 한 번 클릭하면 선택 표시만 하고 두 번이면 메뉴를 엶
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
            desktop.repaint(); // 바뀐 끝점을 기준으로 선택 영역 다시 그리기
        }
    }

    @Override
    public void mouseReleased(MouseEvent event) {
        if (dragging && event.getButton() == MouseEvent.BUTTON1) {
            dragging = false; // 버튼을 떼면 선택 영역을 지움
            desktop.repaint();
        }
    }

    private void drawDragBox(Graphics g) {
        if (!dragging || (startX == endX && startY == endY)) return;

        // 어느 방향으로 끌었든 두 점 중 작은 좌표가 사각형의 왼쪽 위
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

    // src/images에 넣어 둔 그림을 이름으로 불러옴
    private Image loadImage(String file) {
        return new ImageIcon(getClass().getResource("/images/" + file)).getImage();
    }

    // 같은 그림을 버튼이나 메뉴에 맞는 크기로 바꿔서 사용
    private ImageIcon loadIcon(String file, int size) {
        return new ImageIcon(loadImage(file).getScaledInstance(size, size, Image.SCALE_SMOOTH));
    }
}
