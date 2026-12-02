package 진한별_최태균_보스몹;

// 발표 파트: 진한별_최태균_보스몹 — 베이가 생존전
// Swing JPanel을 상속해 게임 화면을 구성하고, Timer로 일정 간격마다 게임 상태를 갱신합니다.
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.KeyStroke;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
// java.awt 계열은 화면의 크기, 색상, 폰트, 이미지 그리기와 투명도 조절에 사용합니다.
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Font;
import java.awt.AlphaComposite;
import java.awt.RenderingHints;
// 키보드 입력 이벤트와 이미지 파일 읽기, 컬렉션 자료구조를 위한 라이브러리입니다.
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
// HealthBar는 프로젝트의 UI 통합 패키지에 있는 체력바 그리기 기능을 가져옵니다.
import 문진원_Ui_통합.HealthBar;

/**
 * 보스 베이가와 플레이어 수뭉이의 이동을 확인하는 간단한 게임입니다.
 * 방향키 또는 WASD로 수뭉이를 상하좌우로 움직일 수 있습니다.
 * 베이가는 화면 위쪽에서 등장하며 마법 공격을 사용합니다. 30초 동안 생존하세요.
 */
public class VeigarBossMovementGame extends JPanel {
// 게임 내부 좌표계의 가로 크기입니다. 화면 크기와 분리해 두어 창 크기가 바뀌어도 좌표 계산을 일관되게 유지합니다.
    private static final int GAME_WIDTH = 960;
// 게임 내부 좌표계의 세로 크기입니다. 캐릭터 위치와 배경·공격 판정은 이 크기를 기준으로 계산합니다.
    private static final int GAME_HEIGHT = 540;
// 실제 Swing 패널의 초기 가로 크기입니다. 내부 게임 좌표계를 화면에 확대해 표시합니다.
    private static final int SCREEN_WIDTH = 1920;
// 실제 Swing 패널의 초기 세로 크기입니다. 내부 960×540 화면을 1920×1080 크기로 보여줍니다.
    private static final int SCREEN_HEIGHT = 1080;

// 수뭉이 이미지를 화면에 그릴 때 사용할 정사각형 한 변의 길이입니다.
    private static final int PLAYER_DRAW_SIZE = 82;
// 베이가 이미지의 화면상 가로 길이입니다. 원본 이미지 파일의 크기와 별개로 렌더링 크기를 지정합니다.
    private static final int BOSS_DRAW_WIDTH = 150;
// 베이가 이미지의 화면상 세로 길이입니다.
    private static final int BOSS_DRAW_HEIGHT = 140;
// 수뭉이의 기본 이동 속도입니다. 단위는 게임 내부 좌표계 기준 픽셀/초입니다.
    private static final double PLAYER_SPEED = 300.0;
// 생존 제한 시간입니다. 경과 시간이 이 값에 도달하면 성공 결과로 게임을 종료합니다.
    private static final double GAME_DURATION_SECONDS = 30.0;

// 게임 진행을 주기적으로 호출하는 Swing Timer입니다. 생성자에서 약 16ms 간격으로 시작합니다.
    private final Timer gameTimer;
// 게임 종료 결과를 저장합니다. 1은 제한 시간 생존 성공, -1은 체력 소진, 초기값 0은 진행 중을 뜻합니다.
    private int result;
// 배경 이미지를 메모리에 보관합니다. 매 프레임 파일을 다시 읽지 않고 재사용합니다.
    private final BufferedImage map;
// 플레이어의 체력과 상태 효과 남은 시간을 저장합니다. stun은 기절, stasis는 무적, haste는 가속, shield는 보호막, invulnerable은 피격 직후의 추가 무적 시간입니다.
    private double hp=100, stun, stasis, haste, shield, invulnerable;
// attackClock은 다음 공격 생성까지 남은 시간이며, dashX와 dashY는 마지막으로 이동한 방향을 기억해 점멸 방향으로 사용합니다.
    private double attackClock=0.7, dashX=0, dashY=-1;
// 사용 가능한 회복 물약 수입니다. 회복 아이템을 사용할 때 한 개씩 감소합니다.
    private int potions=2;
// 아이템 6개의 개별 재사용 대기시간을 저장하는 배열입니다. 각 아이템 번호를 배열 인덱스로 사용합니다.
    private final double[] cooldown=new double[6];
// 현재 화면에 존재하는 공격 객체 목록입니다. 공격이 생성되면 추가되고, 수명이 끝나거나 화면을 벗어나면 제거됩니다.
    private final java.util.List<Attack> attacks=new java.util.ArrayList<>();
// 공격 유형을 무작위로 선택할 때 사용할 난수 생성기입니다.
    private final java.util.Random random=new java.util.Random();
// 개별 공격 하나의 정보를 담는 내부 클래스입니다. 외부 게임 클래스에서만 사용하므로 private로 선언했습니다.
    private static class Attack {
// type은 공격 종류, x/y는 현재 위치, vx/vy는 초당 이동량, age는 생성 후 경과 시간, delay는 활성화 전 대기 시간, life는 전체 수명, r은 충돌/표시 반경입니다.
        int type; double x,y,vx,vy,age,delay,life,r;
// 공격을 만들 때 필요한 속성을 전달받아 해당 공격 객체의 초기 상태를 설정하는 생성자입니다.
        Attack(int type,double x,double y,double vx,double vy,double delay,double life,double r){
            this.type=type;this.x=x;this.y=y;this.vx=vx;this.vy=vy;this.delay=delay;this.life=life;this.r=r;
        }
    }

// 현재 눌려 있는 키의 키 코드를 저장합니다. Set을 사용하므로 같은 키가 중복 등록되지 않고 눌림/해제를 명확하게 관리할 수 있습니다.
    private final Set<Integer> pressedKeys = new HashSet<>();

// 수뭉이 원본 이미지를 저장합니다. BufferedImage로 읽어 두면 프레임마다 빠르게 그릴 수 있습니다.
    private final BufferedImage playerImage;
// 베이가 원본 이미지를 저장합니다.
    private final BufferedImage bossImage;

// 수뭉이의 중심 X 좌표 초기값입니다. 게임 화면 가로 중앙에서 시작합니다.
    private double playerX = GAME_WIDTH / 2.0;
// 수뭉이의 중심 Y 좌표 초기값입니다. 화면 아래쪽에서 시작하도록 설정했습니다.
    private double playerY = GAME_HEIGHT - 85.0;

// 베이가의 중심 X 좌표 초기값입니다. 첫 위치는 가로 중앙이지만 등장할 때 다시 무작위로 정합니다.
    private double bossX = GAME_WIDTH / 2.0;
// 베이가의 초기 Y 좌표입니다. 화면 위쪽 바깥에 두어 등장 애니메이션으로 화면 안에 내려오게 합니다.
    private double bossY = -BOSS_DRAW_HEIGHT;
// 베이가의 투명도입니다. 0은 완전히 투명, 1은 완전히 불투명한 상태입니다.
    private float bossAlpha = 0.0f;
// 현재 보스 단계에 머문 시간을 측정합니다. 단계가 바뀔 때 0으로 초기화됩니다.
    private double bossPhaseTime = 0.0;
// 보스의 현재 상태를 저장합니다. 상태에 따라 등장, 대기, 퇴장 동작을 구분합니다.
    private BossPhase bossPhase = BossPhase.HIDDEN;

// 직전 프레임의 시스템 시간을 나노초 단위로 기록합니다. 다음 프레임과의 차이를 구해 실제 경과 시간을 계산합니다.
    private long lastFrameTime;
// 게임 시작 후 누적된 경과 시간(초)입니다. 제한 시간과 공격 난이도 구간 판단에 사용합니다.
    private double elapsedSeconds = 0.0;

// 보스 등장/퇴장을 단계별로 관리하는 열거형입니다. 문자열보다 정해진 상태 값만 사용하도록 해 상태 전환을 명확하게 합니다.
    private enum BossPhase {
        HIDDEN, APPEARING, VISIBLE, DISAPPEARING
    }

// 게임 패널을 초기화하는 생성자입니다. 이미지 로드, 입력 연결, 아이템 키 연결, 반복 타이머 시작을 한 번에 준비합니다.
    public VeigarBossMovementGame() throws IOException {
// Swing 레이아웃 관리자에게 패널의 기본 크기를 1920×1080으로 요청합니다.
        setPreferredSize(new Dimension(SCREEN_WIDTH, SCREEN_HEIGHT));
// 패널이 키보드 입력을 받을 수 있도록 포커스 대상이 되게 설정합니다.
        setFocusable(true);
// 패널이 포커스를 잃었을 때 실행할 이벤트 처리기를 등록합니다.
        addFocusListener(new java.awt.event.FocusAdapter() {
// 창 전환 등으로 게임 패널이 포커스를 잃으면 아래 처리가 실행됩니다.
            public void focusLost(java.awt.event.FocusEvent event) {
// 포커스를 잃은 상태에서 키 해제 이벤트를 받지 못해 캐릭터가 계속 움직이는 현상을 막기 위해 눌린 키 목록을 비웁니다.
                pressedKeys.clear();
            }
        });
// 더블 버퍼링을 켜서 화면을 그리는 중간 과정이 직접 보이는 깜빡임을 줄입니다.
        setDoubleBuffered(true);

// 게임에 필요한 이미지 리소스를 불러옵니다. 이 구현은 대체 그림을 만들지 않고 필수 이미지가 없으면 예외를 발생시킵니다.
        // 두 이미지가 모두 있어야 게임을 시작합니다.
// 클래스패스의 /images/sumoong.png를 읽어 플레이어 이미지로 사용합니다.
        playerImage = loadRequiredImage("/images/sumoong.png");
// 클래스패스의 /images/veigar.png를 읽어 보스 이미지로 사용합니다.
        bossImage = loadRequiredImage("/images/veigar.png");
// 클래스패스의 /images/rift.png를 읽어 배경 이미지로 사용합니다.
        map = loadRequiredImage("/images/rift.png");

// 방향키/WASD 입력을 동작에 연결합니다.
        installKeyBindings();
// 아이템 0~4는 숫자 1~5 키, 마지막 아이템 5는 스페이스 키에 연결합니다.
        for(int i=0;i<6;i++) bindItem(i, i==5?KeyEvent.VK_SPACE:KeyEvent.VK_1+i);

// 16ms마다 updateGame을 호출하는 게임 루프 타이머입니다. 이상적으로 초당 약 62.5회 갱신됩니다.
        gameTimer = new Timer(16, this::updateGame);
// 첫 프레임 시간 기준점을 저장합니다. 이후 프레임마다 이 값과 현재 시간을 비교합니다.
        lastFrameTime = System.nanoTime();
// 타이머를 실제로 시작해 게임 업데이트를 반복 실행합니다.
        gameTimer.start();
    }

// 게임이 종료된 뒤 외부 화면이나 상위 게임 관리 클래스가 결과를 확인할 수 있도록 결과값을 반환합니다.
    public int getResult() {
        return result;
    }

// 게임을 종료할 때 타이머와 키 입력 상태를 정리하는 메서드입니다.
    public void stopGame() {
// 반복 업데이트를 중지해 더 이상 게임 시간이 흐르거나 공격이 갱신되지 않게 합니다.
        gameTimer.stop();
// 종료 시 눌린 키 상태를 비워 입력이 남아 있는 문제를 방지합니다.
        pressedKeys.clear();
    }

    // 프로젝트의 src/images 폴더에 있는 필수 이미지를 읽습니다.
// 이미지 경로를 받아 클래스패스에서 실제 이미지 파일을 읽는 메서드입니다.
    private BufferedImage loadRequiredImage(String resourcePath) throws IOException {
// 현재 클래스의 실행 경로를 기준으로 리소스 경로를 찾습니다. 파일 시스템의 절대 경로에 의존하지 않습니다.
        URL imageUrl = getClass().getResource(resourcePath);
// 리소스를 찾지 못하면 URL이 null이므로 바로 예외를 발생시켜 누락을 알립니다.
        if (imageUrl == null) {
// 이미지가 없을 때 사용자에게 경로를 포함한 원인을 알려주는 IOException을 발생시킵니다.
            throw new IOException("이미지 파일을 찾을 수 없습니다: " + resourcePath);
        }

// 찾은 URL을 ImageIO로 읽어 BufferedImage 객체로 변환합니다.
        BufferedImage image = ImageIO.read(imageUrl);
// 지원하지 않는 형식이거나 실제 이미지 데이터가 유효하지 않으면 ImageIO.read가 null을 반환할 수 있습니다.
        if (image == null) {
// 읽기 결과가 이미지가 아니면 이후 그리기 과정에서 문제가 생기므로 예외 처리합니다.
            throw new IOException("이미지 파일을 읽을 수 없습니다: " + resourcePath);
        }

// 정상적으로 읽힌 이미지 객체를 호출한 곳에 반환합니다.
        return image;
    }

// 방향키와 WASD에 해당하는 키 입력을 등록하는 메서드입니다.
    // 방향키와 WASD를 눌렀을 때 키 상태를 저장하고, 뗄 때 제거합니다.
// 같은 bindMovementKey 메서드를 재사용해 각 키를 눌렀을 때와 뗐을 때의 동작을 연결합니다.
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

// 특정 키 하나의 눌림/해제 동작을 Swing Key Binding에 등록합니다.
    private void bindMovementKey(String name, int keyCode) {
// WHEN_IN_FOCUSED_WINDOW는 이 컴포넌트가 포함된 창에 포커스가 있으면 키 바인딩이 동작하도록 하는 조건입니다.
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
// 키를 누르는 순간(false는 key release가 아님)을 name_PRESSED라는 동작 이름과 연결합니다.
                .put(KeyStroke.getKeyStroke(keyCode, 0, false), name + "_PRESSED");
// 키가 눌렸을 때 수행할 Action을 등록합니다.
        getActionMap().put(name + "_PRESSED", new AbstractAction() {
// Swing Action의 actionPerformed를 재정의해 실제 키 눌림 처리를 작성합니다.
            @Override
// 키 입력 이벤트가 발생하면 호출되는 메서드입니다.
            public void actionPerformed(ActionEvent e) {
// 해당 키 코드를 눌린 키 집합에 추가합니다. 이후 매 프레임 이동 계산에서 이 값을 확인합니다.
                pressedKeys.add(keyCode);
            }
        });

// 이번에는 같은 키를 놓는 순간을 등록합니다. 마지막 인자 true는 key release 이벤트입니다.
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
// 키를 놓았을 때 실행할 동작 이름을 입력 맵에 연결합니다.
                .put(KeyStroke.getKeyStroke(keyCode, 0, true), name + "_RELEASED");
// 키 해제에 대응하는 Action을 등록합니다.
        getActionMap().put(name + "_RELEASED", new AbstractAction() {
// 해제 이벤트도 actionPerformed를 통해 처리합니다.
            @Override
// 키를 놓았을 때 호출되는 이벤트 처리 메서드입니다.
            public void actionPerformed(ActionEvent e) {
// 눌린 키 집합에서 키 코드를 제거해 다음 업데이트부터 해당 방향 이동을 멈춥니다.
                pressedKeys.remove(keyCode);
            }
        });
    }

// 게임 상태를 한 프레임만큼 진행시키는 핵심 업데이트 메서드입니다. 타이머가 주기적으로 호출합니다.
    private void updateGame(ActionEvent event) {
// 현재 시스템 시간을 나노초 단위로 가져옵니다. 프레임 간 실제 시간 차이를 계산하는 기준입니다.
        long now = System.nanoTime();
// 직전 프레임부터 이번 프레임까지 실제로 흐른 시간을 초 단위로 계산합니다. 1초는 10억 나노초입니다.
        double deltaSeconds = (now - lastFrameTime) / 1_000_000_000.0;
// 다음 프레임의 시간 차 계산을 위해 기준 시각을 현재 시각으로 갱신합니다.
        lastFrameTime = now;
// 창 이동 등으로 한 프레임이 지나치게 늦어졌을 때 큰 시간값이 물리 이동과 애니메이션에 한꺼번에 적용되지 않도록 최대 0.05초로 제한합니다.
        deltaSeconds = Math.min(deltaSeconds, 0.05);

// 이번 프레임의 실제 경과 시간을 전체 플레이 시간에 누적합니다.
        elapsedSeconds += deltaSeconds;
// 30초 제한에 도달했는지 확인합니다.
        if (elapsedSeconds >= GAME_DURATION_SECONDS) {
// 제한 시간 동안 체력을 유지했으므로 생존 성공 결과를 기록합니다.
            result = 1;
// 타이머와 입력 상태를 정리해 게임을 종료합니다.
            stopGame();
// 게임이 끝났으므로 이번 업데이트의 나머지 처리를 수행하지 않고 반환합니다.
            return;
        }

// 상태 효과의 남은 시간과 아이템 재사용 대기시간을 감소시킵니다.
        updateStatus(deltaSeconds);
// 기절(stun)이나 무적 동작(stasis) 중에는 플레이어를 직접 이동시키지 않습니다. 둘 다 아닐 때만 키 입력 기반 이동을 계산합니다.
        if(stasis<=0 && stun<=0) movePlayer(deltaSeconds);
// 보스의 현재 단계와 등장/퇴장 애니메이션을 갱신합니다.
        updateBoss(deltaSeconds);
// 공격 생성, 이동, 충돌, 제거를 처리합니다.
        updateAttacks(deltaSeconds);
// 체력이 0 이하가 되었는지 확인해 패배를 판정합니다.
        if (hp <= 0) {
// 체력이 모두 소진되었으므로 패배 결과를 기록합니다.
            result = -1;
            stopGame();
        }
// 변경된 위치와 상태가 화면에 반영되도록 다시 그리기를 요청합니다.
        repaint();
    }

    // 키 입력에 따라 수뭉이를 네 방향으로 이동시킵니다.
// 눌린 키를 읽어 수뭉이의 이동 방향과 위치를 계산합니다. deltaSeconds를 곱하므로 프레임 속도와 관계없이 초당 속도를 유지합니다.
    private void movePlayer(double deltaSeconds) {
// 좌우 방향의 이동량을 임시로 저장합니다. 0은 좌우 이동 입력이 없다는 뜻입니다.
        double dx = 0.0;
// 상하 방향의 이동량을 임시로 저장합니다.
        double dy = 0.0;

// 왼쪽 방향키 또는 A키가 눌려 있는지 검사합니다.
        if (pressedKeys.contains(KeyEvent.VK_LEFT) || pressedKeys.contains(KeyEvent.VK_A)) {
// 왼쪽 입력이 있으면 X 이동 방향값을 음수로 조정합니다.
            dx -= 1.0;
        }
// 오른쪽 방향키 또는 D키 입력을 검사합니다.
        if (pressedKeys.contains(KeyEvent.VK_RIGHT) || pressedKeys.contains(KeyEvent.VK_D)) {
// 오른쪽 입력이 있으면 X 이동 방향값을 양수로 조정합니다.
            dx += 1.0;
        }
// 위쪽 방향키 또는 W키 입력을 검사합니다.
        if (pressedKeys.contains(KeyEvent.VK_UP) || pressedKeys.contains(KeyEvent.VK_W)) {
// 화면 좌표계에서는 위쪽이 Y값 감소 방향이므로 dy에서 1을 뺍니다.
            dy -= 1.0;
        }
// 아래쪽 방향키 또는 S키 입력을 검사합니다.
        if (pressedKeys.contains(KeyEvent.VK_DOWN) || pressedKeys.contains(KeyEvent.VK_S)) {
// 아래쪽 이동은 화면 좌표계의 Y값 증가이므로 dy에 1을 더합니다.
            dy += 1.0;
        }

// 가로와 세로 키를 동시에 누르면 대각선 이동이 됩니다. 이때 두 방향을 그대로 쓰면 이동 거리가 더 커지므로 벡터의 길이를 1로 맞춥니다.
        // 대각선으로 움직일 때 속도가 더 빨라지지 않도록 방향 벡터를 정규화합니다.
// 피타고라스 정리로 (dx, dy) 방향 벡터의 길이를 구합니다.
        double length = Math.sqrt(dx * dx + dy * dy);
// 실제로 이동 입력이 있을 때만 나누기를 수행합니다. 입력이 없으면 길이가 0이므로 0으로 나누는 상황을 피합니다.
        if (length > 0.0) {
// X 방향 성분을 벡터 길이로 나눠 정규화합니다.
            dx /= length;
// Y 방향 성분도 같은 방식으로 정규화해 대각선 이동 속도를 일정하게 만듭니다.
            dy /= length;
        }

// 이동 입력이 있는 경우 마지막 이동 방향을 저장합니다. 점멸 아이템이 이 방향을 사용합니다.
        if(length>0){dashX=dx;dashY=dy;}
// 기본 속도에 가속 상태가 남아 있으면 1.5배를 곱하고, 아니면 기본 속도를 사용합니다.
        double speed=PLAYER_SPEED*(haste>0?1.5:1);
// X 좌표를 방향 × 초당 속도 × 경과 시간만큼 이동시킵니다.
        playerX += dx * speed * deltaSeconds;
// Y 좌표도 같은 방식으로 갱신합니다.
        playerY += dy * speed * deltaSeconds;

// 캐릭터 중심 좌표가 화면 테두리 밖으로 넘어가지 않도록 최소/최대 좌표를 제한합니다.
        // 수뭉이가 화면 밖으로 나가지 않도록 위치를 제한합니다.
// 캐릭터의 절반 크기만큼 여백을 둬 이미지 전체가 화면 안에 남도록 X 좌표를 제한합니다.
        playerX = clamp(playerX, PLAYER_DRAW_SIZE / 2.0, GAME_WIDTH - PLAYER_DRAW_SIZE / 2.0);
// Y 좌표도 같은 기준으로 위·아래 경계를 제한합니다.
        playerY = clamp(playerY, PLAYER_DRAW_SIZE / 2.0, GAME_HEIGHT - PLAYER_DRAW_SIZE / 2.0);
    }

    // 베이가는 화면 위쪽에서 등장하고 사라집니다.
// 베이가의 상태 머신을 한 프레임 진행합니다. 현재 단계에 따라 화면 위에서 내려오기, 머무르기, 다시 올라가 사라지기를 처리합니다.
    private void updateBoss(double deltaSeconds) {
// 현재 단계에서 얼마나 시간이 지났는지 deltaSeconds만큼 누적합니다.
        bossPhaseTime += deltaSeconds;

// 현재 bossPhase 값에 맞는 동작 하나를 실행합니다.
        switch (bossPhase) {
// HIDDEN은 보스가 화면에 보이지 않는 대기 상태입니다.
            case HIDDEN:
// 대기 중에는 투명도를 0으로 유지합니다.
                bossAlpha = 0.0f;
// 베이가의 Y 위치를 화면 위쪽 바깥에 고정해 다음 등장 애니메이션의 시작점으로 만듭니다.
                bossY = -BOSS_DRAW_HEIGHT;
// 숨겨진 상태가 1초 이상 지속되면 다음 등장 위치를 정하고 등장 단계로 넘어갑니다.
                if (bossPhaseTime >= 1.0) {
// 등장할 때마다 X 위치를 무작위로 선택해 매번 같은 곳에서만 나타나지 않도록 합니다.
                    // 보스가 나타날 때마다 화면 위쪽의 좌우 위치를 무작위로 정합니다.
// 보스 이미지의 절반 너비만큼 안쪽에서 시작해 화면 왼쪽 밖으로 잘리지 않게 합니다.
                    bossX = BOSS_DRAW_WIDTH / 2.0
// 0 이상 1 미만의 난수를 전체 사용 가능 가로 범위에 곱해 무작위 X 좌표를 만듭니다.
                            + Math.random() * (GAME_WIDTH - BOSS_DRAW_WIDTH);
                    changeBossPhase(BossPhase.APPEARING);
                }
                break;

// APPEARING은 화면 위쪽에서 목표 높이까지 내려오며 나타나는 상태입니다.
            case APPEARING: {
// 등장 애니메이션의 진행률을 계산합니다. 0은 시작, 1은 완료이며 0.9초가 지나면 1이 됩니다.
                double progress = Math.min(1.0, bossPhaseTime / 0.9);
// easeInOut을 적용해 이동이 시작/끝에서 갑자기 튀지 않고 부드럽게 가속·감속하도록 합니다.
                double eased = easeInOut(progress);
// 화면 위쪽 바깥(-BOSS_DRAW_HEIGHT)에서 목표 Y 위치 115까지 진행률에 맞춰 이동시킵니다.
                bossY = -BOSS_DRAW_HEIGHT + (115.0 + BOSS_DRAW_HEIGHT) * eased;
// 등장 중에는 진행률에 비례해 투명도를 높여 점점 선명해지게 합니다.
                bossAlpha = (float) progress;
// 애니메이션 진행률이 1에 도달하면 완전히 등장한 상태로 전환합니다.
                if (progress >= 1.0) {
                    changeBossPhase(BossPhase.VISIBLE);
                }
                break;
            }

// VISIBLE은 베이가가 완전히 나타나 화면에 머무르는 상태입니다.
            case VISIBLE:
// 사인 함수로 Y 좌표를 조금씩 변화시켜 제자리에 멈춰 있는 대신 위아래로 살짝 움직이는 효과를 줍니다.
                bossY = 115.0 + Math.sin(bossPhaseTime * 3.0) * 4.0;
// 완전히 보이는 상태이므로 투명도를 1로 설정합니다.
                bossAlpha = 1.0f;
// 등장 후 1.8초가 지나면 화면에서 빠져나가는 퇴장 단계로 전환합니다.
                if (bossPhaseTime >= 1.8) {
                    changeBossPhase(BossPhase.DISAPPEARING);
                }
                break;

// DISAPPEARING은 베이가가 위쪽으로 이동하면서 사라지는 상태입니다.
            case DISAPPEARING: {
// 퇴장 애니메이션의 진행률을 계산합니다. 최대 0.8초 동안 0에서 1까지 증가합니다.
                double progress = Math.min(1.0, bossPhaseTime / 0.8);
// 이동 경로에도 완만한 가속·감속 곡선을 적용합니다.
                double eased = easeInOut(progress);
// 목표 높이 115에서 시작해 화면 위쪽 바깥으로 다시 올라가도록 Y 좌표를 계산합니다.
                bossY = 115.0 - (115.0 + BOSS_DRAW_HEIGHT) * eased;
// 진행률이 커질수록 투명도를 낮춰 점점 사라지게 합니다.
                bossAlpha = (float) (1.0 - progress);
// 퇴장이 끝나면 다시 숨김 상태로 돌아가 다음 등장 주기를 준비합니다.
                if (progress >= 1.0) {
                    changeBossPhase(BossPhase.HIDDEN);
                }
                break;
            }
        }
    }

// 보스의 상태를 전환하는 공통 메서드입니다. 상태가 바뀔 때마다 단계별 경과 시간을 초기화합니다.
    private void changeBossPhase(BossPhase nextPhase) {
// 전달받은 다음 단계 값을 현재 보스 상태로 저장합니다.
        bossPhase = nextPhase;
// 새 단계의 시간 측정을 0초부터 다시 시작합니다.
        bossPhaseTime = 0.0;
    }

// 0~1 사이 진행률을 부드러운 시작과 끝을 갖는 곡선으로 변환하는 보간 함수입니다.
    private double easeInOut(double value) {
// smoothstep 형태의 수식을 사용해 시작과 끝에서는 변화량이 작고 중간에서 더 빠르게 변하도록 합니다.
        return value * value * (3.0 - 2.0 * value);
    }

// 숫자가 지정된 최소값과 최대값 사이에 있도록 제한하는 공통 함수입니다.
    private static double clamp(double value, double min, double max) {
// 먼저 최소값보다 작지 않게 만든 뒤, 최대값보다 크지 않게 만들어 범위를 벗어나지 않게 합니다.
        return Math.max(min, Math.min(max, value));
    }

    @Override
// Swing이 화면을 다시 그릴 때 호출되는 메서드입니다. 배경, 공격, 보스, 플레이어, HUD 순서로 그립니다.
    protected void paintComponent(Graphics graphics) {
// 부모 JPanel의 기본 배경 지우기 등 기본 페인팅을 먼저 수행합니다.
        super.paintComponent(graphics);
// 원본 Graphics에 직접 상태를 누적하지 않도록 복사본 Graphics2D를 만듭니다.
        Graphics2D g = (Graphics2D) graphics.create();

// 현재 패널 너비와 내부 게임 좌표계 너비의 비율을 구합니다.
        double scaleX = getWidth() / (double) GAME_WIDTH;
// 현재 패널 높이와 내부 게임 좌표계 높이의 비율을 구합니다.
        double scaleY = getHeight() / (double) GAME_HEIGHT;
// 내부 게임 좌표계를 실제 패널 크기에 맞게 확대/축소합니다. 이후 모든 그리기 좌표는 내부 960×540 기준으로 작성할 수 있습니다.
        g.scale(scaleX, scaleY);
// 도형과 이미지 경계가 계단처럼 보이는 현상을 줄이는 안티앨리어싱을 활성화합니다.
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
// 이미지를 확대·축소할 때 주변 픽셀을 보간해 부드럽게 보이도록 설정합니다.
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

// 가장 먼저 배경을 그려 화면 전체의 바탕을 만듭니다.
        drawBackground(g);
// 배경 위에 공격 경고와 투사체를 표시합니다.
        drawAttacks(g);
// 공격 위에 보스를 그려 등장 상태가 잘 보이게 합니다.
        drawBoss(g);
// 플레이어를 그려 공격 요소보다 앞쪽에 표시합니다.
        drawPlayer(g);
// 마지막으로 시간과 체력/아이템 UI를 그려 다른 이미지에 가려지지 않게 합니다.
        drawTimer(g); drawHUD(g);

// 복사해 사용한 Graphics2D 리소스를 해제합니다.
        g.dispose();
    }

    // 아이템: 키를 누른 순간에만 사용 (키 반복 방지)
// 아이템 키에 눌림/해제 동작을 연결합니다. 한 번 누르고 있는 동안 자동 반복 사용되지 않도록 눌린 키 집합을 함께 확인합니다.
    private void bindItem(int i,int key){
// 아이템 인덱스로부터 입력 맵에서 사용할 고유 동작 이름을 만듭니다.
        String name="item"+i;
// 키를 누르는 이벤트를 아이템 사용 동작에 연결합니다.
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key,0,false),name);
// 키가 처음 눌려 pressedKeys.add가 true를 반환할 때만 아이템을 사용합니다. 키를 계속 누르고 있어도 반복 실행되지 않습니다.
        getActionMap().put(name,new AbstractAction(){public void actionPerformed(ActionEvent e){if(pressedKeys.add(key))useItem(i);}});
// 키를 놓는 이벤트를 별도의 up 동작에 연결합니다.
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key,0,true),name+"up");
// 키를 놓으면 pressedKeys에서 제거해 다음 번 누름을 새 입력으로 인식하도록 합니다.
        getActionMap().put(name+"up",new AbstractAction(){public void actionPerformed(ActionEvent e){pressedKeys.remove(key);}});
    }
// 아이템 번호에 따라 각 아이템의 효과와 재사용 대기시간을 적용합니다.
    private void useItem(int i){
// 해당 아이템의 쿨다운이 남아 있거나, 무적 상태 중이거나, 체력이 이미 0 이하이면 사용을 막습니다.
        if(cooldown[i]>0 || stasis>0 || hp<=0)return;
// 아이템 인덱스에 맞춰 서로 다른 효과를 실행합니다.
        switch(i){
// 0번 존야: 2초 동안 stasis 상태를 부여하고 15초 재사용 대기시간을 설정합니다.
            case 0: stasis=2;cooldown[i]=15;break;
// 1번 수은: 현재 기절 시간을 0으로 만들어 기절 상태를 해제하고 10초 재사용 대기시간을 설정합니다.
            case 1: stun=0;cooldown[i]=10;break;
// 2번 물약: 물약이 남아 있고 체력이 최대치보다 낮을 때만 한 개를 소비해 체력을 30 회복합니다. Math.min으로 최대 체력 100을 넘지 않게 합니다.
            case 2: if(potions>0 && hp<100){potions--;hp=Math.min(100,hp+30);}break;
// 3번 장화: 3초 동안 가속 상태를 부여하고 10초 재사용 대기시간을 설정합니다.
            case 3: haste=3;cooldown[i]=10;break;
// 4번 밴시: 5초 동안 보호막 상태를 부여하고 15초 재사용 대기시간을 설정합니다.
            case 4: shield=5;cooldown[i]=15;break;
// 5번 점멸은 현재 위치에서 마지막 이동 방향으로 순간 이동하는 아이템입니다.
            case 5:
// 기절 중에는 점멸을 사용할 수 없으므로 즉시 반환합니다.
                if(stun>0)return;
// 마지막 X 이동 방향으로 150만큼 이동합니다. clamp로 화면 밖으로 넘어가지 않도록 위치를 제한합니다.
                playerX=clamp(playerX+dashX*150,41,GAME_WIDTH-41);
// Y 방향도 같은 방식으로 150만큼 이동하고 점멸의 재사용 대기시간을 8초로 설정합니다.
                playerY=clamp(playerY+dashY*150,41,GAME_HEIGHT-41);cooldown[i]=8;break;
        }
    }
// 매 프레임 상태 효과와 아이템 쿨다운 시간을 감소시킵니다.
    private void updateStatus(double dt){
// 6개 아이템의 남은 재사용 대기시간에서 프레임 경과 시간을 빼고, Math.max로 음수가 되지 않게 합니다.
        for(int i=0;i<6;i++)cooldown[i]=Math.max(0,cooldown[i]-dt);
// 기절, 존야 무적, 가속, 보호막, 피격 직후 무적 시간을 모두 dt만큼 줄입니다.
        stun-=dt;stasis-=dt;haste-=dt;shield-=dt;invulnerable-=dt;
    }
// 공격과 플레이어가 접촉했을 때 피해 및 상태 효과를 적용합니다. type은 공격을 만들 때 저장한 종류 번호입니다.
    private void hit(int type){
// 존야 무적 중이거나 이전 피격으로 잠깐 무적일 때는 추가 피해를 받지 않습니다.
        if(stasis>0 || invulnerable>0)return;
// 보호막이 남아 있으면 보호막만 소모하고 체력 피해는 무시합니다.
        if(shield>0){shield=0;return;}
// 공격 종류별 피해량을 배열에서 가져와 체력에서 차감합니다. 체력은 0 아래로 내려가지 않게 하고, 피격 후 0.5초 동안 추가 무적 시간을 줍니다.
        int[] damage={15,25,10,35,30};hp=Math.max(0,hp-damage[type]);invulnerable=0.5;
// type이 2번인 공격에 맞으면 2초 동안 기절 상태가 됩니다.
        if(type==2)stun=2;
    }
// 현재 보스가 사용하는 공격 하나 또는 여러 개를 생성해 attacks 목록에 추가합니다.
    private void spawnAttack(){
// 생존 시간에 따라 공격 종류 범위를 넓힙니다. 0~9초는 0~1번, 10~19초는 0~3번, 20초 이후는 0~4번 중 무작위로 선택합니다.
        int type=random.nextInt(elapsedSeconds<10?2:elapsedSeconds<20?4:5);
// 베이가 위치에서 플레이어 위치를 향하는 방향의 각도를 라디안으로 계산합니다. 방향성 투사체에 사용합니다.
        double angle=Math.atan2(playerY-bossY,playerX-bossX);
// 선택된 type 값에 해당하는 공격 패턴을 생성합니다.
        switch(type){
// 0번 공격: 베이가 위치에서 플레이어를 향해 초당 430 속도로 날아가는 투사체입니다. 0.5초 경고 후 최대 3초 동안 존재하고 반경은 12입니다.
            case 0: attacks.add(new Attack(0,bossX,bossY,Math.cos(angle)*430,Math.sin(angle)*430,0.5,3,12));break;
// 1번 공격: 공격 생성 시점의 플레이어 좌표에 큰 원형 공격을 예약합니다. 1초 경고 뒤 활성화되며 반경 65를 사용합니다.
            case 1: attacks.add(new Attack(1,playerX,playerY,0,0,1,1.3,65));break;
// 2번 공격: 플레이어 좌표를 중심으로 하는 원형 고리 공격입니다. 0.8초 뒤 활성화되고 반경 110의 고리 경계를 충돌 판정에 사용합니다.
            case 2: attacks.add(new Attack(2,playerX,playerY,0,0,0.8,4,110));break;
// 3번 공격: 베이가 위치에서 생성되는 추적형 공격입니다. 0.8초 경고 후 플레이어를 따라 이동합니다.
            case 3: attacks.add(new Attack(3,bossX,bossY,0,0,0.8,4,25));break;
// 4번 공격: 플레이어 주변 여러 위치에 시간차를 두고 공격을 발생시키는 다중 표식 패턴입니다.
            case 4:
// 표식 6개를 생성하기 위해 0부터 5까지 반복합니다.
                for(int i=0;i<6;i++){
// 각 표식의 각도를 조금씩 다르게 계산해 플레이어 주위에 여러 방향으로 배치합니다.
                    double a=i*Math.PI/2.5;
// 첫 표식은 플레이어 현재 위치에 두고 나머지는 반경 105만큼 떨어진 X 좌표에 배치합니다. clamp로 가장자리 밖으로 나가지 않게 합니다.
                    double x=clamp(playerX+(i==0?0:Math.cos(a)*105),35,GAME_WIDTH-35);
// Y 좌표도 같은 각도와 반경을 이용해 계산하고 화면 범위 안으로 제한합니다.
                    double y=clamp(playerY+(i==0?0:Math.sin(a)*105),35,GAME_HEIGHT-35);
// 각 표식마다 0.22초씩 더 늦게 활성화되도록 지연 시간을 계산합니다.
                    double delay=0.8+i*0.22;
// 계산한 좌표와 지연 시간을 가진 공격 객체를 목록에 추가합니다. life는 delay+0.3으로 설정되어 경고 이후 짧은 활성 구간을 갖습니다.
                    attacks.add(new Attack(4,x,y,0,0,delay,delay+0.3,55));
                }break;
        }
    }
// 공격 생성 타이밍, 경과 시간, 이동, 충돌, 화면 밖 제거를 매 프레임 처리합니다.
    private void updateAttacks(double dt){
// 다음 공격 생성까지 남은 시간을 프레임 경과 시간만큼 줄입니다.
        attackClock-=dt;
// 공격 간격이 끝났고 보스가 화면에 보이는 상태일 때 공격을 생성합니다. 생존 시간이 길어질수록 공격 간격을 줄여 난이도를 높입니다.
        if(attackClock<=0 && bossPhase==BossPhase.VISIBLE){spawnAttack();attackClock=elapsedSeconds<10?1.3:elapsedSeconds<20?1.0:0.65;}
// 목록에서 공격을 안전하게 삭제하기 위해 Iterator를 사용합니다. 반복 도중 원소를 제거할 때 일반 for-each보다 적합합니다.
        java.util.Iterator<Attack> it=attacks.iterator();
// 현재 공격 목록에 있는 각 공격을 순회합니다.
        while(it.hasNext()){
// 해당 공격이 생성된 이후의 경과 시간을 dt만큼 증가시킵니다.
            Attack a=it.next();a.age+=dt;
// 공격이 설정된 전체 수명에 도달하면 목록에서 제거하고 다음 공격으로 넘어갑니다.
            if(a.age>=a.life){it.remove();continue;}
// 경고 대기 시간이 아직 끝나지 않았다면 공격을 움직이거나 충돌시키지 않고 다음 반복으로 넘어갑니다.
            if(a.age<a.delay)continue;
// 활성화된 공격에 실제로 적용할 이동 시간입니다. 지연 직후 프레임에서도 대기 시간을 초과한 부분만 반영합니다.
            double step=Math.min(dt,a.age-a.delay);
// 3번 추적 공격은 매 프레임 플레이어의 현재 위치를 향하는 각도를 다시 계산해 초당 245 속도로 방향을 갱신합니다.
            if(a.type==3){double angle=Math.atan2(playerY-a.y,playerX-a.x);a.vx=Math.cos(angle)*245;a.vy=Math.sin(angle)*245;}
// 계산된 속도와 실제 이동 시간(step)을 곱해 공격의 X/Y 위치를 갱신합니다.
            a.x+=a.vx*step;a.y+=a.vy*step;
// 플레이어 중심과 공격 중심 사이의 거리를 피타고라스 거리로 계산합니다.
            double distance=Math.hypot(playerX-a.x,playerY-a.y);
// 2번 공격은 원형 고리의 선에 가까운지(거리와 반경 차이가 24 미만) 검사합니다. 나머지 공격은 공격 반경에 플레이어 판정 여유 18을 더해 원형 충돌을 확인합니다.
            boolean contact=a.type==2?Math.abs(distance-a.r)<24:distance<a.r+18;
// 충돌하면 해당 공격의 피해/상태 효과를 적용하고 같은 공격은 한 번만 맞도록 목록에서 제거합니다.
            if(contact){hit(a.type);it.remove();continue;}
// 공격 중심이 화면 경계에서 80픽셀 이상 벗어나면 플레이어와 다시 만날 수 없으므로 제거합니다.
            if(a.x<-80||a.x>GAME_WIDTH+80||a.y<-80||a.y>GAME_HEIGHT+80)it.remove();
        }
    }
// 공격 객체의 현재 상태에 맞는 경고 표시 또는 실제 공격 그래픽을 화면에 그립니다.
    private void drawAttacks(Graphics2D g){
// 현재 존재하는 공격을 하나씩 확인해 각각 그립니다.
        for(Attack a:attacks){
// 그리기 함수에 사용할 정수 좌표와 반경으로 변환합니다. 화면 그래픽 함수는 정수 좌표를 사용합니다.
            int x=(int)a.x,y=(int)a.y,r=(int)a.r;
// delay보다 age가 작으면 공격이 실제로 발동하기 전 경고 표시를 그립니다.
            if(a.age<a.delay){
// 경고 영역을 반투명한 붉은색 계열로 설정합니다.
                g.setColor(new Color(255,65,100,160));
// 0번 투사체는 이동 방향을 따라 긴 선으로 표시해 날아올 방향을 미리 알려줍니다.
                if(a.type==0){g.setStroke(new java.awt.BasicStroke(3));g.drawLine(x,y,x+(int)(a.vx*2),y+(int)(a.vy*2));}
// 2번 고리 공격은 활성화될 위치에 원형 테두리를 표시해 위험 범위를 예고합니다.
                else if(a.type==2){g.setStroke(new java.awt.BasicStroke(5));g.drawOval(x-r,y-r,r*2,r*2);}
// 그 외 공격은 원형 표식과 빨간 테두리로 표시해 발동 위치를 알려줍니다.
                else {g.fillOval(x-r,y-r,r*2,r*2);g.setColor(Color.RED);g.drawOval(x-r,y-r,r*2,r*2);}
// 2번 고리 공격이 활성화된 상태는 별도의 보라색 고리 형태로 표시합니다.
            }else if(a.type==2){
// 굵은 보라색 선으로 고리의 충돌 경계를 그립니다.
                g.setColor(new Color(185,85,255));g.setStroke(new java.awt.BasicStroke(9));g.drawOval(x-r,y-r,r*2,r*2);
// 고리 둘레에 작은 원 8개를 45도 간격으로 배치해 공격 효과를 시각적으로 강조합니다.
                for(int i=0;i<8;i++){double angle=i*Math.PI/4;int px=x+(int)(r*Math.cos(angle)),py=y+(int)(r*Math.sin(angle));g.fillOval(px-7,py-7,14,14);}
// 나머지 공격은 보라색 계열의 원형 마법 투사체/위험 영역으로 표시합니다.
            }else{
// 공격의 바깥 원을 반투명한 보라색으로 그립니다.
                g.setColor(new Color(125,45,220,200));g.fillOval(x-r,y-r,r*2,r*2);
// 안쪽에 더 밝은 원을 추가해 입체감과 가시성을 높입니다.
                g.setColor(new Color(220,165,255));g.fillOval(x-r/2,y-r/2,r,r);
            }
// 공격마다 변경했던 선 굵기를 기본 1로 되돌려 다음 UI/그래픽에 영향을 주지 않게 합니다.
            g.setStroke(new java.awt.BasicStroke(1));
        }
    }
// 체력바, 상태 효과, 아이템의 이름과 사용 가능 여부를 화면에 표시합니다.
    private void drawHUD(Graphics2D g){
// HUD에 사용할 한글 폰트, 굵기, 크기를 설정합니다.
        g.setFont(new Font("Malgun Gothic",Font.BOLD,13));
// 외부 HealthBar 클래스의 draw 메서드에 현재 체력과 최대 체력 100을 전달해 체력바를 그립니다.
        HealthBar.draw(g, (int) hp, 100);
// 상태 텍스트의 기본 색상을 흰색으로 지정합니다.
        g.setColor(Color.WHITE);
// 남아 있는 상태 효과만 이름으로 조합합니다. 삼항 연산자의 조건이 거짓이면 해당 상태 이름은 빈 문자열이 됩니다.
        String status=(stun>0?"기절 ":"")+(stasis>0?"무적 ":"")+(haste>0?"가속 ":"")+(shield>0?"보호막":"");
// 현재 상태 문자열을 체력바 옆의 좌표에 출력합니다.
        g.drawString(status,245,30);
// 아이템 인덱스 0~5에 대응하는 화면 표시 이름을 배열에 저장합니다.
        String[] names={"1 존야","2 수은","3 물약","4 장화","5 밴시","SPACE 점멸"};
// 6개 아이템 UI를 순서대로 그립니다.
        for(int i=0;i<6;i++){
// 체력바 왼쪽과 오른쪽에 아이템을 3개씩 나누어 배치하기 위한 좌표 보정입니다.
            // 체력바 양옆에 아이템을 세 개씩 배치한다.
// 기본 X 좌표는 첫 번째 아이템에서 91픽셀 간격으로 증가합니다.
            int x = 103 + i * 91;
// 네 번째 아이템부터는 오른쪽 묶음에 배치하기 위해 추가로 213픽셀 이동합니다.
            if (i >= 3) x += 213;
// 아이템 박스를 화면 아래쪽에서 57픽셀 위에 배치합니다.
            int y = GAME_HEIGHT - 57;
// 어두운 반투명 둥근 사각형을 먼저 그려 아이템 이름과 쿨다운 글자가 배경과 구분되게 합니다.
            g.setColor(new Color(0,0,0,190));g.fillRoundRect(x,y,86,49,8,8);
// 물약은 남은 개수가 1개 이상이면 사용 가능하고, 나머지 아이템은 쿨다운이 0 이하일 때 사용 가능하다고 판단합니다.
            boolean ready=i==2?potions>0:cooldown[i]<=0;
// 사용 가능하면 금색 계열, 사용할 수 없으면 회색으로 테두리를 표시하고 아이템 이름을 출력합니다.
            g.setColor(ready?new Color(230,205,110):Color.GRAY);g.drawRoundRect(x,y,86,49,8,8);g.drawString(names[i],x+5,y+17);
// 물약은 남은 개수를 표시하고, 나머지는 사용 가능 문구 또는 남은 쿨다운을 소수점 한 자리 초 단위로 표시합니다.
            g.drawString(i==2?potions+"개":ready?"사용 가능":String.format("%.1f초",cooldown[i]),x+5,y+36);
        }
// 존야 무적 또는 밴시 보호막이 활성화되어 있으면 플레이어 주변에 상태를 나타내는 원을 그립니다. 존야는 노란색, 보호막은 청록색으로 구분합니다.
        if(stasis>0||shield>0){g.setColor(stasis>0?Color.YELLOW:Color.CYAN);g.setStroke(new java.awt.BasicStroke(3));g.drawOval((int)playerX-42,(int)playerY-42,84,84);g.setStroke(new java.awt.BasicStroke(1));}
    }

// 화면 왼쪽 위에 현재까지의 생존 시간을 표시하는 메서드입니다.
    private void drawTimer(Graphics2D g) {
// 현재 경과 시간과 목표 시간 30초를 소수점 한 자리로 표시합니다. Math.min으로 화면에는 30초를 초과해 보이지 않게 합니다.
        String timerText = String.format("베이가  |  %.1f / 30.0초", Math.min(elapsedSeconds, GAME_DURATION_SECONDS));
// 타이머 글자가 잘 보이도록 어두운 반투명 배경 상자를 그립니다.
        g.setColor(new Color(0, 0, 0, 150));
// 둥근 모서리를 가진 타이머 배경을 화면 왼쪽 위에 표시합니다.
        g.fillRoundRect(12, 12, 178, 30, 12, 12);
// 타이머 글자 색상을 흰색으로 지정합니다.
        g.setColor(Color.WHITE);
// 타이머 글꼴을 한글 지원 폰트인 맑은 고딕, 굵은 글씨, 12pt로 설정합니다.
        g.setFont(new Font("Malgun Gothic", Font.BOLD, 12));
// 타이머 문자열을 지정된 좌표에 출력합니다.
        g.drawString(timerText, 22, 32);
    }

// 배경 이미지를 내부 게임 크기에 맞춰 그리고 전체 화면을 약간 어둡게 처리합니다.
    private void drawBackground(Graphics2D g) {
// 맵 이미지를 960×540 게임 좌표계 전체에 맞춰 확대/축소해 그립니다.
        g.drawImage(map, 0, 0, GAME_WIDTH, GAME_HEIGHT, null);
// 검정색에 알파값 94를 적용해 반투명 어둡기 효과를 설정합니다. 알파값은 0~255 범위입니다.
        g.setColor(new Color(0, 0, 0, 94));
// 반투명 사각형을 화면 전체에 덮어 배경이 너무 밝아 캐릭터와 공격이 묻히지 않게 합니다.
        g.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT);
    }

// 보스의 현재 위치와 투명도를 반영해 베이가 이미지를 그립니다.
    private void drawBoss(Graphics2D g) {
// 투명도가 0 이하이면 화면에 표시할 필요가 없으므로 그리기를 생략합니다.
        if (bossAlpha <= 0.0f) {
            return;
        }

// 원본 Graphics2D 설정을 보존하기 위해 보스 전용 그래픽 복사본을 생성합니다.
        Graphics2D bossGraphics = (Graphics2D) g.create();
// SRC_OVER 합성 모드에 bossAlpha를 적용해 베이가 이미지 전체의 투명도를 조절합니다.
        bossGraphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, bossAlpha));
// 중심 좌표에서 이미지 너비의 절반을 빼 이미지의 왼쪽 위 X 좌표를 구합니다.
        int drawX = (int) bossX - BOSS_DRAW_WIDTH / 2;
// 중심 좌표에서 이미지 높이의 절반을 빼 이미지의 왼쪽 위 Y 좌표를 구합니다.
        int drawY = (int) bossY - BOSS_DRAW_HEIGHT / 2;
// 베이가 이미지를 계산한 위치와 지정한 크기로 그립니다.
        bossGraphics.drawImage(bossImage, drawX, drawY,
                BOSS_DRAW_WIDTH, BOSS_DRAW_HEIGHT, null);
// 베이가 전용 Graphics2D 복사본을 해제해 다른 화면 요소의 그래픽 상태에 영향을 주지 않게 합니다.
        bossGraphics.dispose();
    }

// 수뭉이 캐릭터와 기절 상태 표시를 그리는 메서드입니다.
    private void drawPlayer(Graphics2D g) {
// 기절 중에는 머리 위에 자홍색 원 표시를 그려 현재 움직일 수 없는 상태임을 시각적으로 알려줍니다.
        if(stun>0){g.setColor(Color.MAGENTA);g.drawOval((int)playerX-28,(int)playerY-48,56,14);}
// 수뭉이 중심 좌표를 이미지의 왼쪽 위 X 좌표로 변환합니다.
        int drawX = (int) playerX - PLAYER_DRAW_SIZE / 2;
// 수뭉이 중심 좌표를 이미지의 왼쪽 위 Y 좌표로 변환합니다.
        int drawY = (int) playerY - PLAYER_DRAW_SIZE / 2;
// 수뭉이 이미지를 지정 크기로 플레이어 위치에 그립니다.
        g.drawImage(playerImage, drawX, drawY,
                PLAYER_DRAW_SIZE, PLAYER_DRAW_SIZE, null);
    }
}
