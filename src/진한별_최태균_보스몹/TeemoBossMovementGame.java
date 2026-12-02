// [파일 역할] 수뭉이 플레이어가 티모의 공격을 피하면서 30초 동안 생존하는 스테이지를 구현합니다.
// 이 파일은 Swing JPanel을 상속해 게임 화면, 입력 처리, 시간 업데이트, 충돌 판정을 한 클래스에서 관리합니다.
package 진한별_최태균_보스몹;

// 발표 파트: 진한별_최태균_보스몹 — 티모 생존전
// [라이브러리] 아래 import는 화면 구성, 키 입력, 이미지 처리, 시간 갱신에 필요한 Java 표준 라이브러리입니다.
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.KeyStroke;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Font;
import java.awt.AlphaComposite;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
// 프로젝트의 공용 체력바 그리기 클래스입니다. 실제 체력바 모양과 좌표 처리는 이 외부 클래스의 draw 메서드가 담당합니다.
import 문진원_Ui_통합.HealthBar;

// [클래스 개요] 게임의 상태 데이터와 동작 메서드를 보유하는 JPanel 기반 게임 패널입니다.
// 좌표·속도·시간은 별도 언급이 없는 한 게임 내부 좌표계(GAME_WIDTH × GAME_HEIGHT)를 기준으로 계산합니다.
/**
 * 보스 티모와 플레이어 수뭉이의 이동을 확인하는 간단한 게임입니다.
 * 방향키 또는 WASD로 수뭉이를 상하좌우로 움직일 수 있습니다.
 * 티모는 맵의 여러 위치에서 나타나며 투사체와 버섯으로 공격합니다.
 */
public class TeemoBossMovementGame extends JPanel {
    // [화면 크기] GAME_WIDTH/GAME_HEIGHT는 게임 로직과 그림을 그릴 때 사용하는 기준 해상도입니다.
    // 실제 창의 기본 크기는 아래 SCREEN_WIDTH/SCREEN_HEIGHT이며, paintComponent에서 기준 좌표를 창 크기에 맞게 확대합니다.
    private static final int GAME_WIDTH = 960;
    private static final int GAME_HEIGHT = 540;
    private static final int SCREEN_WIDTH = 1920;
    private static final int SCREEN_HEIGHT = 1080;

    // [캐릭터 크기] 플레이어와 보스 이미지를 화면에 그릴 때 사용할 가로·세로 크기입니다. 원본 이미지 파일의 픽셀 크기와는 별개입니다.
    private static final int PLAYER_DRAW_SIZE = 82;
    private static final int BOSS_DRAW_WIDTH = 150;
    private static final int BOSS_DRAW_HEIGHT = 140;
    // PLAYER_SPEED는 초당 이동하는 게임 좌표 단위이며, 프레임 수와 무관하게 이동하도록 deltaSeconds와 곱합니다.
    // GAME_DURATION_SECONDS에 도달하면 생존 성공으로 판정합니다.
    private static final double PLAYER_SPEED = 300.0;
    private static final double GAME_DURATION_SECONDS = 30.0;

    // [게임 상태] 타이머는 주기적으로 updateGame을 호출하고, result는 진행/성공/실패 결과를 외부에서 확인할 때 사용합니다.
    private final Timer gameTimer;
    private int result;
    private final BufferedImage map;
    // hp: 현재 체력(최대 100). poison/poisonTick: 중독 지속시간과 다음 독 피해까지 남은 시간입니다.
    // blind, slow, stasis, haste, shield: 각각 실명·둔화·정지/무적·가속·보호막 효과의 남은 시간(초)입니다.
    // invulnerable: 피해를 받은 직후 일정 시간 추가 피격을 막는 무적 시간입니다. 각 효과는 양수일 때 활성 상태로 취급합니다.
    private double hp=100, poison, poisonTick, blind, slow, stasis, haste, shield, invulnerable;
    // attackClock은 다음 공격 생성까지 남은 시간이고, dashX/dashY는 점멸을 사용할 때 참고할 마지막 이동 방향입니다.
    private double attackClock=0.7, dashX=0, dashY=-1;
    // 회복 물약의 남은 개수입니다. 이 값은 3번 아이템의 사용 가능 여부와 화면 표시에도 사용됩니다.
    private int potions=2;
    // 아이템별 재사용 대기시간을 초 단위로 저장합니다. 배열 인덱스 0~5가 화면의 1~5번과 SPACE 아이템에 대응합니다.
    private final double[] cooldown=new double[6];
    // 현재 화면에 남아 있는 공격 객체 목록입니다. 생성된 공격은 시간이 흐르며 이동·충돌하거나 수명이 끝나면 목록에서 제거됩니다.
    private final java.util.List<Attack> attacks=new java.util.ArrayList<>();
    private final java.util.Random random=new java.util.Random();
    // [내부 클래스 Attack] 투사체와 장판 공격 하나의 상태를 묶어 표현합니다. 별도 파일 없이 이 게임 클래스 안에서만 사용합니다.
    private static class Attack {
        // type: 공격 종류, x/y: 현재 위치, vx/vy: 초당 이동량, age: 생성 후 경과시간입니다.
        // delay: 실제 움직임/위험 판정이 시작되기 전의 예고 시간, life: 객체 전체 수명, r: 충돌 및 표시 반경입니다.
        int type; double x,y,vx,vy,age,delay,life,r;
        // 생성 시 공격의 종류·시작 좌표·속도·예고 시간·수명·반경을 전달받아 각 필드에 보관합니다.
        Attack(int type,double x,double y,double vx,double vy,double delay,double life,double r){
            this.type=type;this.x=x;this.y=y;this.vx=vx;this.vy=vy;this.delay=delay;this.life=life;this.r=r;
        }
    }

    // 현재 눌려 있는 키의 키 코드를 보관합니다. Set을 사용하므로 같은 키가 중복 등록되지 않으며 여러 방향키를 동시에 감지할 수 있습니다.
    private final Set<Integer> pressedKeys = new HashSet<>();

    // 게임에서 사용할 수뭉이와 티모의 이미지입니다. 생성자에서 리소스를 읽어 온 뒤 게임이 끝날 때까지 재사용합니다.
    private final BufferedImage playerImage;
    private final BufferedImage bossImage;

    // 플레이어 중심 좌표입니다. 시작 위치는 화면 가로 중앙, 아래쪽에서 85만큼 위입니다.
    private double playerX = GAME_WIDTH / 2.0;
    private double playerY = GAME_HEIGHT - 85.0;

    // 보스의 중심 좌표와 투명도입니다. 초기에는 화면 위쪽 좌표와 alpha 0으로 설정해 보이지 않게 시작합니다.
    private double bossX = GAME_WIDTH / 2.0;
    private double bossY = -BOSS_DRAW_HEIGHT;
    private float bossAlpha = 0.0f;
    // bossPhaseTime은 현재 보스 상태에 머문 시간입니다. 상태가 바뀔 때 0으로 초기화해 단계별 지속시간을 계산합니다.
    private double bossPhaseTime = 0.0;
    private BossPhase bossPhase = BossPhase.HIDDEN;

    // lastFrameTime은 직전 업데이트 시각(나노초), elapsedSeconds는 게임 시작 이후 누적된 시간(초)입니다.
    private long lastFrameTime;
    private double elapsedSeconds = 0.0;

    // [보스 상태] 보스의 등장 연출을 네 단계로 나눕니다. 각 단계는 updateBoss의 switch문에서 처리합니다.
    // HIDDEN(숨김) → APPEARING(서서히 등장) → VISIBLE(완전히 보임) → DISAPPEARING(서서히 사라짐) 순서입니다.
    private enum BossPhase {
        HIDDEN, APPEARING, VISIBLE, DISAPPEARING
    }

    // [생성자] 게임 패널을 준비하고 이미지·키 입력·아이템 입력·주기 타이머를 등록한 뒤 게임을 시작합니다.
    public TeemoBossMovementGame() throws IOException {
        // JFrame에 추가되었을 때 패널이 요청하는 기본 크기를 1920×1080으로 지정합니다.
        setPreferredSize(new Dimension(SCREEN_WIDTH, SCREEN_HEIGHT));
        // 키 입력 처리를 받을 수 있도록 패널을 포커스 가능한 컴포넌트로 설정합니다.
        setFocusable(true);
        // 창이나 다른 컴포넌트로 포커스를 잃었을 때 키 해제 이벤트를 놓쳐 이동이 계속되는 현상을 방지합니다.
        addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusLost(java.awt.event.FocusEvent event) {
                pressedKeys.clear();
            }
        });
        // 더블 버퍼링을 켜서 화면을 메모리에서 먼저 완성한 다음 보여 주어 깜빡임을 줄입니다.
        setDoubleBuffered(true);

        // [이미지 로딩] getResource로 클래스패스의 /images 폴더에서 필수 리소스를 읽습니다. 이미지가 없으면 예외가 발생합니다.
        // 두 이미지가 모두 있어야 게임을 시작합니다.
        playerImage = loadRequiredImage("/images/sumoong.png");
        bossImage = loadRequiredImage("/images/teemo.png");
        map = loadRequiredImage("/images/rift.png");

        // 방향키/WASD와 아이템 키를 각각 입력 맵에 등록합니다.
        installKeyBindings();
        // i=0~4는 숫자 1~5, i=5는 SPACE에 연결합니다. 삼항 연산자는 마지막 아이템만 SPACE를 선택하도록 합니다.
        for(int i=0;i<6;i++) bindItem(i, i==5?KeyEvent.VK_SPACE:KeyEvent.VK_1+i);

        // [게임 루프] Swing Timer가 약 16ms 간격으로 updateGame을 호출합니다(이론상 약 1초에 62.5회). 실제 간격은 실행 환경에 따라 달라질 수 있습니다.
        gameTimer = new Timer(16, this::updateGame);
        // 첫 프레임의 시간 차이가 비정상적으로 커지지 않도록 타이머 시작 직전의 나노초 시각을 저장합니다.
        lastFrameTime = System.nanoTime();
        // 타이머를 시작하면 이후 주기적으로 게임 상태 업데이트가 실행됩니다.
        gameTimer.start();
    }

    // 상위 게임/화면 관리 코드가 스테이지 결과를 가져갈 수 있도록 result를 반환합니다.
    // 이 파일에서는 1이 30초 생존 성공, -1이 체력 소진 실패이며 초기값 0은 아직 결과가 정해지지 않은 상태입니다.
    public int getResult() {
        return result;
    }

    // 게임 타이머를 중지하고 눌림 상태를 비웁니다. 스테이지 종료나 실패 후 입력이 계속 처리되지 않게 합니다.
    public void stopGame() {
        gameTimer.stop();
        pressedKeys.clear();
    }

    // 프로젝트의 src/images 폴더에 있는 필수 이미지를 읽습니다.
    // [필수 이미지 읽기] resourcePath에 해당하는 클래스패스 리소스를 BufferedImage로 반환합니다.
    private BufferedImage loadRequiredImage(String resourcePath) throws IOException {
        // 경로 맨 앞의 /는 패키지 상대경로가 아니라 클래스패스 루트에서 찾겠다는 의미입니다.
        URL imageUrl = getClass().getResource(resourcePath);
        // URL이 null이면 해당 경로에 리소스가 없다는 뜻이므로 원인을 명확히 알 수 있도록 IOException을 발생시킵니다.
        if (imageUrl == null) {
            throw new IOException("이미지 파일을 찾을 수 없습니다: " + resourcePath);
        }

        // ImageIO가 이미지 파일을 디코딩해 픽셀 데이터를 가진 BufferedImage 객체로 읽습니다.
        BufferedImage image = ImageIO.read(imageUrl);
        // URL은 존재해도 지원하지 않는 형식 등으로 읽기 결과가 null일 수 있어 한 번 더 검사합니다.
        if (image == null) {
            throw new IOException("이미지 파일을 읽을 수 없습니다: " + resourcePath);
        }

        // 정상적으로 읽은 이미지 객체를 호출한 생성자에 돌려줍니다.
        return image;
    }

    // 방향키와 WASD를 눌렀을 때 키 상태를 저장하고, 뗄 때 제거합니다.
    // [이동 키 등록] 방향키 4개와 WASD 4개를 동일한 이동 기능에 연결합니다.
    private void installKeyBindings() {
        bindMovementKey("LEFT", KeyEvent.VK_LEFT);
        bindMovementKey("RIGHT", KeyEvent.VK_RIGHT);
        bindMovementKey("UP", KeyEvent.VK_UP);
        bindMovementKey("DOWN", KeyEvent.VK_DOWN);
        bindMovementKey("A", KeyEvent.VK_A);
        bindMovementKey("D", KeyEvent.VK_D);
        bindMovementKey("W", KeyEvent.VK_W);
        bindMovementKey("S", KeyEvent.VK_S);
    }

    // 키 하나에 대해 눌림 동작과 해제 동작을 각각 등록하는 공통 메서드입니다.
    private void bindMovementKey(String name, int keyCode) {
        // WHEN_IN_FOCUSED_WINDOW는 이 창이 활성화되어 있을 때 해당 컴포넌트가 포커스를 직접 갖지 않아도 키 바인딩을 사용할 수 있게 합니다.
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
        // 세 번째 인수 false는 키를 누르는 순간의 KeyStroke를 등록하며, 문자열은 실행할 ActionMap 항목의 이름입니다.
                .put(KeyStroke.getKeyStroke(keyCode, 0, false), name + "_PRESSED");
        // 눌림 이벤트에 연결할 동작 객체를 등록합니다.
        getActionMap().put(name + "_PRESSED", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // 누른 키 코드를 Set에 추가합니다. 이후 movePlayer가 이 집합을 확인해 이동 방향을 계산합니다.
                pressedKeys.add(keyCode);
            }
        });

        // 같은 키의 해제 이벤트는 세 번째 인수를 true로 하여 별도로 구분합니다.
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
        // 키를 뗐을 때 사용할 ActionMap 이름을 PRESS 동작과 다르게 지정합니다.
                .put(KeyStroke.getKeyStroke(keyCode, 0, true), name + "_RELEASED");
        getActionMap().put(name + "_RELEASED", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // 키를 뗀 키 코드를 집합에서 제거하여 해당 방향의 이동을 멈춥니다.
                pressedKeys.remove(keyCode);
            }
        });
    }

    // [핵심 업데이트 함수] 타이머가 호출할 때마다 경과시간을 계산하고, 모든 게임 상태를 한 프레임만큼 진행합니다.
    private void updateGame(ActionEvent event) {
        // System.nanoTime은 경과시간 측정에 적합한 단조 증가 시간원입니다. 날짜/시각을 구하는 용도가 아닙니다.
        long now = System.nanoTime();
        // 직전 프레임부터 현재까지의 나노초 차이를 초 단위 실수로 변환합니다. 1초 = 1,000,000,000 나노초입니다.
        double deltaSeconds = (now - lastFrameTime) / 1_000_000_000.0;
        // 다음 업데이트에서 사용할 기준 시각을 현재 시각으로 갱신합니다.
        lastFrameTime = now;
        // 한 프레임의 시간 차이를 최대 0.05초로 제한합니다. 창을 옮기거나 잠깐 멈췄을 때 캐릭터가 순간이동하듯 움직이는 것을 완화합니다.
        deltaSeconds = Math.min(deltaSeconds, 0.05);

        // 실제 게임 경과시간을 누적해 제한시간과 보스 공격 패턴의 단계 판단에 사용합니다.
        elapsedSeconds += deltaSeconds;
        // 30초에 도달하면 성공 결과를 기록하고 타이머를 정지합니다.
        if (elapsedSeconds >= GAME_DURATION_SECONDS) {
            result = 1;
            stopGame();
            return;
        }

        // 1) 쿨타임과 상태 효과의 남은 시간을 갱신합니다.
        updateStatus(deltaSeconds);
        // 2) 존야 효과(stasis)가 끝난 경우에만 플레이어 이동을 허용합니다.
        if(stasis<=0) movePlayer(deltaSeconds);
        // 3) 티모의 등장/퇴장 단계와 투명도를 갱신합니다.
        updateBoss(deltaSeconds);
        // 4) 공격 생성, 이동, 충돌 및 제거를 처리합니다.
        updateAttacks(deltaSeconds);
        // 공격 처리 후 체력이 0 이하라면 실패로 판정합니다. 시간 성공 조건은 이 검사보다 먼저 확인됩니다.
        if (hp <= 0) {
            result = -1;
            stopGame();
        }
        // Swing에 다시 그리기를 요청합니다. 실제 그리기는 paintComponent가 호출될 때 수행됩니다.
        repaint();
    }

    // 키 입력에 따라 수뭉이를 네 방향으로 이동시킵니다.
    // [플레이어 이동] 눌려 있는 키를 읽어 방향 벡터를 만들고, 시간·속도에 맞춰 좌표를 이동시킵니다.
    private void movePlayer(double deltaSeconds) {
        // 매 프레임 방향을 새로 계산하기 위해 x/y 이동량을 0으로 시작합니다.
        double dx = 0.0;
        double dy = 0.0;

        // 왼쪽 방향키 또는 A가 눌려 있으면 x축 이동량을 -1로 설정합니다.
        if (pressedKeys.contains(KeyEvent.VK_LEFT) || pressedKeys.contains(KeyEvent.VK_A)) {
            dx -= 1.0;
        }
        // 오른쪽 방향키 또는 D가 눌려 있으면 x축 이동량을 +1로 더합니다.
        if (pressedKeys.contains(KeyEvent.VK_RIGHT) || pressedKeys.contains(KeyEvent.VK_D)) {
            dx += 1.0;
        }
        // 위쪽 방향키 또는 W는 화면 좌표계에서 y가 작아지는 방향(-1)입니다.
        if (pressedKeys.contains(KeyEvent.VK_UP) || pressedKeys.contains(KeyEvent.VK_W)) {
            dy -= 1.0;
        }
        // 아래쪽 방향키 또는 S는 화면 좌표계에서 y가 커지는 방향(+1)입니다.
        if (pressedKeys.contains(KeyEvent.VK_DOWN) || pressedKeys.contains(KeyEvent.VK_S)) {
            dy += 1.0;
        }

        // 대각선으로 움직일 때 속도가 더 빨라지지 않도록 방향 벡터를 정규화합니다.
        // 피타고라스 공식으로 방향 벡터의 길이를 구합니다. 대각선 입력이면 길이가 √2가 됩니다.
        double length = Math.sqrt(dx * dx + dy * dy);
        // 입력이 있을 때만 0으로 나누는 일을 피하면서 방향 벡터를 길이 1로 정규화합니다.
        if (length > 0.0) {
            dx /= length;
            dy /= length;
        }

        // 실제 이동 입력이 있을 때 마지막 방향을 저장합니다. 이동을 멈춰도 이 값은 유지되어 점멸 방향으로 재사용됩니다.
        if(length>0){dashX=dx;dashY=dy;}
        // 기본 속도에 가속(1.5배)과 둔화(0.6배)를 각각 적용합니다. 둘 다 활성화되면 두 배율이 함께 곱해집니다.
        double speed=PLAYER_SPEED*(haste>0?1.5:1)*(slow>0?0.6:1);
        // x 좌표 변화량 = 방향 × 초당 속도 × 이번 프레임의 경과시간입니다.
        playerX += dx * speed * deltaSeconds;
        // y 좌표도 같은 방식으로 계산하므로 프레임 속도가 달라도 실제 시간 기준 이동속도가 유지됩니다.
        playerY += dy * speed * deltaSeconds;

        // 수뭉이가 화면 밖으로 나가지 않도록 위치를 제한합니다.
        // clamp를 이용해 캐릭터 중심 좌표를 화면 안쪽으로 제한합니다. 반 크기만큼 여유를 두어 이미지가 가장자리 밖으로 나가지 않게 합니다.
        playerX = clamp(playerX, PLAYER_DRAW_SIZE / 2.0, GAME_WIDTH - PLAYER_DRAW_SIZE / 2.0);
        playerY = clamp(playerY, PLAYER_DRAW_SIZE / 2.0, GAME_HEIGHT - PLAYER_DRAW_SIZE / 2.0);
    }

    // [보스 등장 연출] 일정 시간 숨긴 뒤 임의 위치에서 나타나고, 잠시 보였다가 다시 사라지는 상태 머신입니다.
    // 티모는 맵의 무작위 위치에서 나타났다가 투명해지는 동작을 반복합니다.
    // deltaSeconds만큼 현재 보스 상태의 경과시간을 누적합니다.
    private void updateBoss(double deltaSeconds) {
        bossPhaseTime += deltaSeconds;

        // 현재 단계에 따라 서로 다른 동작을 실행합니다. break는 한 번의 호출에서 다음 단계 코드까지 연속 실행되는 것을 막습니다.
        switch (bossPhase) {
                // HIDDEN: 보스가 보이지 않는 단계입니다.
            case HIDDEN:
                bossAlpha = 0.0f;
                // 숨김 상태가 0.8초 이상 지속되면 새 등장 위치를 정하고 APPEARING 단계로 넘어갑니다.
                if (bossPhaseTime >= 0.8) {
                    // 보스의 중심 좌표를 이미지가 화면 경계에 걸리지 않는 범위 안에서 무작위로 선택합니다.
                    // 티모가 나타날 위치를 맵 안에서 무작위로 정합니다.
                    // x 좌표는 보스 이미지의 절반 너비만큼 안쪽에서 시작합니다.
                    bossX = BOSS_DRAW_WIDTH / 2.0
                            + Math.random() * (GAME_WIDTH - BOSS_DRAW_WIDTH);
                    // y 좌표도 이미지 절반 높이를 고려해 맵 내부에서 선택합니다.
                    bossY = BOSS_DRAW_HEIGHT / 2.0
                            + Math.random() * (GAME_HEIGHT - BOSS_DRAW_HEIGHT);
                    changeBossPhase(BossPhase.APPEARING);
                }
                break;

                // APPEARING: 0.6초 동안 투명도 값을 0에서 1로 부드럽게 증가시킵니다.
            case APPEARING: {
                    // 진행률은 현재 단계 경과시간을 0.6초로 나눈 값이며, Math.min으로 최대 1을 넘지 않게 합니다.
                double progress = Math.min(1.0, bossPhaseTime / 0.6);
                    // 선형으로 갑자기 나타나는 대신 easeInOut 곡선을 적용해 자연스러운 페이드 인을 만듭니다.
                bossAlpha = (float) easeInOut(progress);
                    // 진행률이 1이면 완전히 나타난 것이므로 VISIBLE 단계로 전환합니다.
                if (progress >= 1.0) {
                    changeBossPhase(BossPhase.VISIBLE);
                }
                break;
            }

                // VISIBLE: 보스를 완전히 불투명하게 표시하며, 이 단계에서 보스 공격 생성이 허용됩니다.
            case VISIBLE:
                bossAlpha = 1.0f;
                // 완전히 보인 상태가 1.2초 지나면 DISAPPEARING 단계로 넘어갑니다.
                if (bossPhaseTime >= 1.2) {
                    changeBossPhase(BossPhase.DISAPPEARING);
                }
                break;

                // DISAPPEARING: 등장과 반대로 투명도를 1에서 0으로 감소시킵니다.
            case DISAPPEARING: {
                    // 사라지는 진행률 역시 0~1 범위로 제한합니다.
                double progress = Math.min(1.0, bossPhaseTime / 0.6);
                    // 1에서 보간값을 빼므로 단계가 진행될수록 투명도가 낮아집니다.
                bossAlpha = (float) (1.0 - easeInOut(progress));
                    // 완전히 투명해지면 숨김 단계로 돌아가 다음 등장 주기를 시작합니다.
                if (progress >= 1.0) {
                    changeBossPhase(BossPhase.HIDDEN);
                }
                break;
            }
        }
    }

    // 보스 상태를 변경하는 공통 메서드입니다. 상태별 시간을 0으로 초기화해야 새 단계의 지속시간을 정확히 잴 수 있습니다.
    private void changeBossPhase(BossPhase nextPhase) {
        bossPhase = nextPhase;
        bossPhaseTime = 0.0;
    }

    // [부드러운 보간] 0~1 사이의 진행률을 부드러운 곡선으로 변환하는 smoothstep 형태의 함수입니다.
    private double easeInOut(double value) {
        // t²(3-2t) 공식은 시작과 끝에서 변화가 완만해져 페이드 인/아웃이 자연스럽게 보입니다.
        return value * value * (3.0 - 2.0 * value);
    }

    // [범위 제한] value가 min보다 작으면 min, max보다 크면 max, 그 사이면 value를 반환합니다.
    private static double clamp(double value, double min, double max) {
        // 안쪽 Math.min으로 최대값을 먼저 제한하고, 바깥 Math.max로 최소값을 제한합니다.
        return Math.max(min, Math.min(max, value));
    }

    @Override
    // [화면 렌더링] Swing이 다시 그리기를 요청할 때 호출되는 메서드입니다. 게임 데이터 변경은 updateGame에서 하고, 이 메서드는 그 상태를 화면에 표현합니다.
    protected void paintComponent(Graphics graphics) {
        // JPanel이 그리는 기본 배경을 먼저 지워 이전 프레임의 잔상이 남지 않게 합니다.
        super.paintComponent(graphics);
        // Graphics를 복제해 사용합니다. 복제본의 크기/색상/투명도 설정이 Swing에서 전달한 원본 Graphics에 영향을 주지 않도록 합니다.
        Graphics2D g = (Graphics2D) graphics.create();

        // 현재 패널 크기를 기준 게임 크기로 나누어 가로·세로 확대 비율을 각각 계산합니다.
        double scaleX = getWidth() / (double) GAME_WIDTH;
        double scaleY = getHeight() / (double) GAME_HEIGHT;
        // 이후 모든 그림이 기준 게임 좌표계에서 그려지고 실제 패널 크기에 맞게 확대/축소됩니다.
        g.scale(scaleX, scaleY);
        // 선과 도형 가장자리의 계단 현상을 완화하는 안티앨리어싱을 활성화합니다.
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // 이미지 크기를 바꿀 때 픽셀 경계를 부드럽게 보간하는 bilinear 보간을 사용합니다.
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        // 그리기 순서 1: 배경을 가장 먼저 그립니다.
        drawBackground(g);
        // 그리기 순서 2: 보스의 투사체·장판을 배경 위에 표시합니다.
        drawAttacks(g);
        // 그리기 순서 3: 현재 등장 단계에 맞는 투명도로 티모를 그립니다.
        drawBoss(g);
        // 그리기 순서 4: 수뭉이를 그립니다. 이후 실명 효과의 어두운 오버레이와 HUD를 표시합니다.
        drawPlayer(g);
        // 실명 상태일 때 화면 대부분을 어둡게 덮되, 플레이어 주변의 원형 영역은 밝게 남깁니다.
        if(blind>0){
            // 먼저 전체 게임 화면을 포함하는 어두움 영역을 만듭니다.
            java.awt.geom.Area darkness=new java.awt.geom.Area(new Rectangle(0,0,GAME_WIDTH,GAME_HEIGHT));
            // 플레이어 중심 반경 125의 타원을 전체 영역에서 빼서 시야가 남는 구멍을 만듭니다.
            darkness.subtract(new java.awt.geom.Area(new java.awt.geom.Ellipse2D.Double(playerX-125,playerY-125,250,250)));
            // 알파값 220의 검은색으로 계산된 영역만 채웁니다. 알파가 255보다 작으므로 완전 불투명은 아닙니다.
            g.setColor(new Color(0,0,0,220));g.fill(darkness);
        }
        // 화면 아래쪽/위쪽의 시간과 상태 정보를 마지막에 그려 캐릭터나 배경에 가려지지 않게 합니다.
        drawTimer(g); drawHUD(g);

        // 복제한 Graphics2D 사용을 마쳤으므로 자원을 해제합니다.
        g.dispose();
    }

    // 아이템: 키를 누른 순간에만 사용 (키 반복 방지)
    // [아이템 키 등록] i번째 아이템을 key에 연결합니다. 눌림 순간에만 발동하고 키를 떼면 다시 사용할 수 있는 입력 상태로 만듭니다.
    private void bindItem(int i,int key){
        // Swing 입력 맵에 등록할 키 이름을 아이템 인덱스로부터 만듭니다.
        String name="item"+i;
        // 키를 누르는 이벤트를 아이템 실행 Action에 연결합니다.
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key,0,false),name);
        // Set.add는 새로 추가된 경우에만 true입니다. 이미 눌린 키의 반복 이벤트는 false가 되어 아이템이 연속 발동하지 않습니다.
        getActionMap().put(name,new AbstractAction(){public void actionPerformed(ActionEvent e){if(pressedKeys.add(key))useItem(i);}});
        // 키를 뗄 때 실행할 별도 입력 항목을 등록합니다.
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key,0,true),name+"up");
        // 키가 해제되면 Set에서 제거하여 다음 눌림 입력을 받을 수 있게 합니다.
        getActionMap().put(name+"up",new AbstractAction(){public void actionPerformed(ActionEvent e){pressedKeys.remove(key);}});
    }
    // [아이템 효과] 인덱스별 효과와 쿨타임을 적용합니다. 실제 화면에 표시되는 이름은 drawHUD의 names 배열과 대응합니다.
    private void useItem(int i){
        // 쿨타임 중이거나 존야 상태이거나 체력이 0 이하이면 아이템 사용을 허용하지 않습니다.
        if(cooldown[i]>0 || stasis>0 || hp<=0)return;
        // 아이템 인덱스로 실행할 효과를 선택합니다.
        switch(i){
            // 1 존야: 2초 동안 stasis를 활성화하고, 재사용 대기시간은 15초입니다. 이 상태에서는 이동과 피격이 막힙니다.
            case 0: stasis=2;cooldown[i]=15;break;
            // 2 수은: 중독·실명·둔화의 남은 시간을 0으로 만들어 해제하고, 재사용 대기시간은 10초입니다.
            case 1: poison=blind=slow=0;cooldown[i]=10;break;
            // 3 물약: 물약이 남아 있고 체력이 100 미만일 때 1개를 소비해 체력을 30 회복합니다. Math.min은 최대 체력 100을 넘지 않게 합니다.
            case 2: if(potions>0 && hp<100){potions--;hp=Math.min(100,hp+30);}break;
            // 4 장화: 3초 동안 haste를 켜 이동속도를 1.5배로 만들며, 재사용 대기시간은 10초입니다.
            case 3: haste=3;cooldown[i]=10;break;
            // 5 밴시: 5초 동안 shield를 켭니다. hit가 호출되면 보호막이 첫 피격 하나를 흡수하며 쿨타임은 15초입니다.
            case 4: shield=5;cooldown[i]=15;break;
            // SPACE 점멸: 마지막으로 저장한 이동 방향으로 150만큼 순간 이동합니다.
            case 5:
                // 현재 x 좌표에 dashX × 150을 더하고 플레이어가 화면 밖으로 나가지 않도록 중심 좌표를 41~919로 제한합니다.
                playerX=clamp(playerX+dashX*150,41,GAME_WIDTH-41);
                // y 좌표도 같은 방식으로 제한하며, 점멸 재사용 대기시간을 8초로 설정합니다.
                playerY=clamp(playerY+dashY*150,41,GAME_HEIGHT-41);cooldown[i]=8;break;
        }
    }
    // [시간 기반 상태 갱신] 모든 쿨타임과 일시 효과의 남은 시간을 프레임 경과시간 dt만큼 줄입니다.
    private void updateStatus(double dt){
        // Math.max(0, ...)로 쿨타임이 음수가 되지 않게 합니다.
        for(int i=0;i<6;i++)cooldown[i]=Math.max(0,cooldown[i]-dt);
        // 각 상태 효과의 남은 시간을 감소시킵니다. 이 값이 0 이하가 되면 해당 효과는 비활성 상태가 됩니다.
        blind-=dt;slow-=dt;stasis-=dt;haste-=dt;shield-=dt;invulnerable-=dt;
        // 중독 중에는 poisonTick을 줄이고, 1초 간격이 되면 체력을 3 감소시킨 뒤 다음 피해 시점을 1초 뒤로 미룹니다.
        // 존야(stasis) 중에는 독 피해만 적용하지 않지만 poison 지속시간과 틱 타이머는 계속 흐릅니다.
        if(poison>0){poison-=dt;poisonTick-=dt;if(poisonTick<=0){if(stasis<=0)hp=Math.max(0,hp-3);poisonTick+=1;}}
    }
    // [피격 처리] 공격 종류(type)에 맞춰 피해량과 추가 상태 효과를 적용합니다.
    private void hit(int type){
        // 존야 또는 피격 후 무적 시간이 남아 있으면 이번 공격은 무시합니다.
        if(stasis>0 || invulnerable>0)return;
        // 보호막이 있으면 보호막을 소모하고 체력 피해 없이 종료합니다.
        if(shield>0){shield=0;return;}
        // type 0~4의 기본 피해량은 각각 15, 20, 10, 25, 30입니다. 체력은 0 아래로 내려가지 않으며, 피해 후 0.5초 피격 무적을 줍니다.
        int[] damage={15,20,10,25,30};hp=Math.max(0,hp-damage[type]);invulnerable=0.5;
        // type 0 공격에 맞으면 2초 동안 실명 상태가 됩니다.
        if(type==0)blind=2;
        // type 2 공격은 3초 중독을 적용하고, 첫 독 피해가 1초 뒤 발생하도록 설정합니다.
        if(type==2){poison=3;poisonTick=1;}
        // type 3 공격은 2초 동안 이동속도를 낮춥니다.
        if(type==3)slow=2;
    }
    // [공격 생성] 보스 위치에서 플레이어를 겨냥하거나 플레이어 주변/맵의 임의 위치에 공격 객체를 추가합니다.
    private void spawnAttack(){
        // 경과시간에 따라 공격 종류 범위를 넓힙니다: 0~10초는 type 0~1, 10~20초는 0~3, 20초 이후는 0~4 중 무작위입니다.
        int type=random.nextInt(elapsedSeconds<10?2:elapsedSeconds<20?4:5);
        // atan2는 보스에서 플레이어를 향하는 방향의 각도(라디안)를 계산합니다. y 차이와 x 차이를 전달합니다.
        double angle=Math.atan2(playerY-bossY,playerX-bossX);
        // type 0과 2는 보스를 출발점으로 하는 방향성 투사체입니다.
        if(type==0 || type==2){
            // type 0은 투사체 1개, type 2는 부채꼴 방향으로 5개를 생성합니다.
            int count=type==0?1:5;
            // 각 투사체의 발사각을 계산하기 위한 반복문입니다.
            for(int i=0;i<count;i++){
                // 중앙 방향 angle을 기준으로 0.25라디안 간격으로 좌우에 퍼지도록 각도를 나눕니다.
                double a=angle+(i-(count-1)/2.0)*0.25;
                // cos/sin으로 각도를 x/y 속도로 바꿉니다. 속력은 420, 경고시간은 0.5초, 수명은 3초, 반경은 8입니다.
                attacks.add(new Attack(type,bossX,bossY,Math.cos(a)*420,Math.sin(a)*420,0.5,3,8));
            }
        // type 1은 한 방향으로 빠르게 날아가는 굵은 직선형 투사체입니다.
        }else if(type==1){
            // 속력 650, 경고시간 0.6초, 수명 1.25초, 충돌 반경 32로 생성합니다.
            attacks.add(new Attack(1,bossX,bossY,Math.cos(angle)*650,Math.sin(angle)*650,0.6,1.25,32));
        // type 3은 플레이어를 직접 겨냥하지 않고 맵의 임의 위치에 남는 버섯형 장판 공격입니다.
        }else if(type==3){
            // 화면 가장자리에서 45만큼 안쪽인 범위에 5개를 무작위 배치합니다. 속도가 0이므로 위치에 남아 있습니다.
            for(int i=0;i<5;i++)attacks.add(new Attack(3,45+random.nextDouble()*(GAME_WIDTH-90),45+random.nextDouble()*(GAME_HEIGHT-90),0,0,0.5,12,38));
        // 나머지 type 4는 플레이어 주변에 여러 개의 위험 구역을 만드는 공격입니다.
        }else{
            // 다섯 개의 공격 위치를 계산합니다.
            for(int i=0;i<5;i++){
                // 2π를 5등분해 원 둘레 방향으로 배치할 각도를 구합니다.
                double a=i*2*Math.PI/5;
                // 첫 번째(i=0)는 플레이어 현재 위치, 나머지는 반경 100의 원형 배치입니다. clamp로 가장자리 밖 배치를 방지합니다.
                // 이 공격은 이동속도 0, 경고시간 1초, 수명 1.25초, 반경 48로 생성됩니다.
                attacks.add(new Attack(4,clamp(playerX+(i==0?0:Math.cos(a)*100),30,GAME_WIDTH-30),clamp(playerY+(i==0?0:Math.sin(a)*100),30,GAME_HEIGHT-30),0,0,1,1.25,48));
            }
        }
    }
    // [공격 업데이트] 공격 생성 타이밍, 공격 객체의 나이·이동·충돌·삭제를 매 프레임 처리합니다.
    private void updateAttacks(double dt){
        // 다음 공격을 만들기까지 남은 시간을 이번 프레임만큼 감소시킵니다.
        attackClock-=dt;
        // 시간이 다 되었고 보스가 완전히 보이는 상태라면 공격을 생성합니다. 이후 공격 간격은 경과시간에 따라 1.6초 → 1.1초 → 0.75초로 짧아집니다.
        if(attackClock<=0 && bossPhase==BossPhase.VISIBLE){spawnAttack();attackClock=elapsedSeconds<10?1.6:elapsedSeconds<20?1.1:0.75;}
        // Iterator로 목록을 순회하면서 삭제도 안전하게 수행합니다. 반복 중 일반 for-each에서 직접 remove하면 오류가 날 수 있습니다.
        java.util.Iterator<Attack> it=attacks.iterator();
        // 남아 있는 모든 공격 객체를 하나씩 확인합니다.
        while(it.hasNext()){
            // 이번 프레임만큼 생성 후 경과시간(age)을 증가시킵니다.
            Attack a=it.next();a.age+=dt;
            // 정해진 수명(life)에 도달한 공격은 더 이상 필요 없으므로 목록에서 제거합니다.
            if(a.age>=a.life){it.remove();continue;}
            // 예고시간(delay)이 끝나지 않았다면 아직 이동·충돌 판정을 하지 않고 다음 공격으로 넘어갑니다.
            if(a.age<a.delay)continue;
            // 현재 프레임 중 경고시간 이후에 해당하는 부분만 계산합니다. 경계 프레임에서 이동 시간이 과도해지는 것을 줄입니다.
            double step=Math.min(dt,a.age-a.delay);
            // 속도(vx/vy)에 실제 이동시간(step)을 곱해 공격 좌표를 갱신합니다.
            a.x+=a.vx*step;a.y+=a.vy*step;
            // 플레이어와 공격 중심 사이 거리를 hypot으로 계산합니다. 거리 < 공격 반경 + 플레이어 판정 반경 18이면 충돌로 처리합니다.
            // 충돌한 공격은 hit으로 피해/상태 효과를 적용한 뒤 목록에서 제거하고, continue로 중복 처리를 막습니다.
            if(Math.hypot(playerX-a.x,playerY-a.y)<a.r+18){hit(a.type);it.remove();continue;}
            // 공격이 화면 경계에서 80만큼 더 벗어나면 보이지 않는 객체가 남지 않도록 제거합니다.
            if(a.x<-80||a.x>GAME_WIDTH+80||a.y<-80||a.y>GAME_HEIGHT+80)it.remove();
        }
    }
    // [공격 그리기] updateAttacks에서 관리하는 공격 상태를 경고 표시 또는 실제 투사체/장판 모양으로 화면에 표현합니다.
    private void drawAttacks(Graphics2D g){
        // 각 공격 객체를 순회하며 현재 시간과 타입에 맞는 모양을 선택합니다.
        for(Attack a:attacks){
            // Graphics의 도형 메서드에 사용할 수 있도록 실수 좌표와 반경을 정수로 변환합니다.
            int x=(int)a.x,y=(int)a.y,r=(int)a.r;
            // delay 이전은 공격이 실제로 작동하기 전의 예고 단계입니다.
            if(a.age<a.delay){
                // 빨간색에 알파 150을 적용해 반투명한 경고 표시를 사용합니다.
                g.setColor(new Color(255,65,65,150));
                // type 0~2는 이동 방향을 알려주는 선으로 예고합니다. type 1은 더 굵게, 나머지는 얇게 그린 뒤 선 굵기를 기본값으로 돌립니다.
                if(a.type<=2){g.setStroke(new java.awt.BasicStroke(a.type==1?12:3));g.drawLine(x,y,x+(int)(a.vx*(a.type==1?0.65:2)),y+(int)(a.vy*(a.type==1?0.65:2)));g.setStroke(new java.awt.BasicStroke(1));}
                // type 3·4는 공격 위치와 반경을 원으로 미리 표시하고, 빨간색 외곽선으로 위험 범위를 구분합니다.
                else {g.fillOval(x-r,y-r,r*2,r*2);g.setColor(Color.RED);g.drawOval(x-r,y-r,r*2,r*2);}
            // 예고가 끝난 type 3은 버섯의 몸통/기둥과 충돌 범위를 그립니다.
            }else if(a.type==3){
                // 나이가 1.5초를 넘으면 알파를 낮춰 버섯의 시각적 강조를 약하게 합니다. fillOval/fillRect가 버섯 모양, drawOval이 범위 테두리입니다.
                g.setColor(new Color(100,220,80,a.age>1.5?90:230));g.fillOval(x-15,y-13,30,20);g.fillRect(x-4,y,8,15);g.drawOval(x-r,y-r,r*2,r*2);
            // 그 외 공격은 타입에 따라 색을 다르게 하여 원형 투사체/위험 영역으로 표시합니다.
            }else{
                // type 4는 보라색, type 1은 주황색, 그 외 type 0·2는 연두색으로 표시합니다.
                g.setColor(a.type==4?new Color(170,60,230,180):a.type==1?new Color(255,110,60,210):new Color(170,255,70));g.fillOval(x-r,y-r,r*2,r*2);
            }
        }
    }
    // [HUD] 체력바, 현재 상태 효과, 아이템 이름/쿨타임, 보호 상태 표시를 화면에 그립니다.
    private void drawHUD(Graphics2D g){
        // 한글 표시를 위해 Malgun Gothic 글꼴의 굵은 13포인트를 사용합니다.
        g.setFont(new Font("Malgun Gothic",Font.BOLD,13));
        // 공용 HealthBar 클래스에 현재 체력과 최대 체력 100을 전달합니다. 체력바의 구체적인 그리기 구현은 해당 클래스에 있습니다.
        HealthBar.draw(g, (int) hp, 100);
        g.setColor(Color.WHITE);
        // 활성화된 상태 효과 이름만 이어 붙입니다. 각 효과의 남은 시간이 0보다 클 때만 이름이 포함됩니다.
        String status=(poison>0?"독 ":"")+(blind>0?"실명 ":"")+(slow>0?"둔화 ":"")+(stasis>0?"무적 ":"")+(haste>0?"가속 ":"")+(shield>0?"보호막":"");
        // 상태 문자열을 화면 좌표 (245, 30)에 출력합니다.
        g.drawString(status,245,30);
        // 아이템 배열 인덱스와 일치하는 표시 이름입니다. 0~4는 숫자키, 마지막은 SPACE로 사용합니다.
        String[] names={"1 존야","2 수은","3 물약","4 장화","5 밴시","SPACE 점멸"};
        // 여섯 아이템의 버튼 모양과 사용 가능 여부를 반복해서 그립니다.
        for(int i=0;i<6;i++){
            // 체력바 양옆에 아이템을 세 개씩 배치한다.
            // 각 버튼의 기본 x좌표를 계산합니다. 아이템 하나당 91만큼 간격을 둡니다.
            int x = 103 + i * 91;
            // 세 번째 이후 아이템은 추가 간격 213을 적용해 체력바의 오른쪽 그룹에 배치합니다.
            if (i >= 3) x += 213;
            // 버튼을 화면 하단에서 57만큼 위에 배치합니다.
            int y = GAME_HEIGHT - 57;
            // 반투명 검은색 둥근 사각형을 채워 아이템 버튼의 배경을 만듭니다.
            g.setColor(new Color(0,0,0,190));g.fillRoundRect(x,y,86,49,8,8);
            // 물약은 남은 개수로, 나머지는 쿨타임이 0 이하인지로 사용 가능 여부를 판단합니다.
            boolean ready=i==2?potions>0:cooldown[i]<=0;
            // 사용 가능하면 금색, 대기 중이면 회색 테두리를 그리고 해당 아이템의 이름을 출력합니다.
            g.setColor(ready?new Color(230,205,110):Color.GRAY);g.drawRoundRect(x,y,86,49,8,8);g.drawString(names[i],x+5,y+17);
            // 물약은 남은 개수, 다른 아이템은 사용 가능 문구 또는 남은 쿨타임을 소수점 첫째 자리까지 표시합니다.
            g.drawString(i==2?potions+"개":ready?"사용 가능":String.format("%.1f초",cooldown[i]),x+5,y+36);
        }
        // 존야 또는 보호막이 활성화된 동안 플레이어 주위에 원을 표시합니다. 존야가 우선이며 노란색, 보호막은 청록색입니다.
        // 원을 그릴 때만 선 굵기를 3으로 높이고, 이후 다른 도형에 영향이 없도록 1로 복구합니다.
        if(stasis>0||shield>0){g.setColor(stasis>0?Color.YELLOW:Color.CYAN);g.setStroke(new java.awt.BasicStroke(3));g.drawOval((int)playerX-42,(int)playerY-42,84,84);g.setStroke(new java.awt.BasicStroke(1));}
    }

    // [타이머 UI] 게임 경과시간을 소수점 첫째 자리까지 표시합니다.
    private void drawTimer(Graphics2D g) {
        // Math.min으로 표시 시간이 30초를 넘지 않게 제한합니다. 실제 종료 판정은 updateGame에서 수행합니다.
        String timerText = String.format("티모  |  %.1f / 30.0초", Math.min(elapsedSeconds, GAME_DURATION_SECONDS));
        // 검은색 반투명 배경으로 글자가 배경 이미지에 묻히지 않게 합니다.
        g.setColor(new Color(0, 0, 0, 150));
        // 좌표 (12,12)에 너비 178, 높이 30의 둥근 사각형을 그립니다.
        g.fillRoundRect(12, 12, 178, 30, 12, 12);
        g.setColor(Color.WHITE);
        // 타이머 문구는 굵은 12포인트 한글 글꼴로 표시합니다.
        g.setFont(new Font("Malgun Gothic", Font.BOLD, 12));
        // 타이머 글자의 기준 좌표를 지정합니다.
        g.drawString(timerText, 22, 32);
    }

    // [배경 그리기] 맵 이미지를 게임 기준 화면 크기에 맞춰 그리고, 그 위에 어두운 반투명 막을 덮습니다.
    private void drawBackground(Graphics2D g) {
        // 원본 이미지의 크기와 관계없이 960×540 게임 화면 전체에 맞춰 배경을 표시합니다.
        g.drawImage(map, 0, 0, GAME_WIDTH, GAME_HEIGHT, null);
        // 배경을 어둡게 만드는 검은색(알파 94)을 선택합니다.
        g.setColor(new Color(0, 0, 0, 94));
        // 게임 화면 전체를 반투명 검은색으로 채워 캐릭터와 HUD가 더 잘 보이게 합니다.
        g.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT);
    }

    // [보스 그리기] 보스의 현재 위치와 bossAlpha에 따라 티모 이미지를 그립니다.
    private void drawBoss(Graphics2D g) {
        // 투명도가 0 이하라면 그릴 필요가 없으므로 바로 반환합니다.
        if (bossAlpha <= 0.0f) {
            return;
        }

        // 보스 전용 Graphics2D 복사본을 만들어 투명도 설정을 보스 이미지에만 적용합니다.
        Graphics2D bossGraphics = (Graphics2D) g.create();
        // SRC_OVER 합성 방식으로 bossAlpha만큼 불투명하게 표시합니다. 0은 투명, 1은 완전 불투명입니다.
        bossGraphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, bossAlpha));
        // 보스 좌표는 이미지 중심이므로 실제 이미지의 왼쪽 위 좌표로 바꿉니다.
        int drawX = (int) bossX - BOSS_DRAW_WIDTH / 2;
        // y좌표도 중심 기준에서 이미지 상단 기준으로 변환합니다.
        int drawY = (int) bossY - BOSS_DRAW_HEIGHT / 2;
        // 계산한 위치에 보스 이미지를 지정한 크기로 출력합니다.
        bossGraphics.drawImage(bossImage, drawX, drawY,
                BOSS_DRAW_WIDTH, BOSS_DRAW_HEIGHT, null);
        // 보스 전용 Graphics2D 복사본을 해제합니다.
        bossGraphics.dispose();
    }

    // [플레이어 그리기] 플레이어 중심 좌표를 이미지의 왼쪽 위 좌표로 변환한 뒤 수뭉이 이미지를 표시합니다.
    private void drawPlayer(Graphics2D g) {
        // x 중심에서 이미지 너비의 절반을 빼 왼쪽 시작점을 구합니다.
        int drawX = (int) playerX - PLAYER_DRAW_SIZE / 2;
        // y 중심에서 이미지 높이의 절반을 빼 위쪽 시작점을 구합니다.
        int drawY = (int) playerY - PLAYER_DRAW_SIZE / 2;
        // 수뭉이 이미지를 PLAYER_DRAW_SIZE × PLAYER_DRAW_SIZE 크기로 그립니다.
        g.drawImage(playerImage, drawX, drawY,
                PLAYER_DRAW_SIZE, PLAYER_DRAW_SIZE, null);
    }
}
