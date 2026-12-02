package 김도현_일반몹; // 촉수 피하기 패키지에 속하는 클래스

import javax.swing.*; // 게임 화면, 패널, 타이머 사용
import javax.imageio.ImageIO; // 이미지 파일 불러오기
import java.awt.image.BufferedImage; // 이미지 데이터 저장
import java.io.IOException; // 파일 입출력 예외 처리
import java.awt.*; // 색상, 글꼴, 그래픽 기능 사용
import java.awt.event.*; // 키보드 입력 및 이벤트 처리
import java.awt.geom.*; // 도형 생성, 회전, 충돌 판정
import java.util.ArrayList; // 여러 공격 객체를 저장하는 리스트
import java.util.HashSet; // 중복된 값을 저장하지 않는 자료구조
import java.util.Random; // 무작위 숫자 생성


// JPanel을 상속받아 게임 화면을 만드는 클래스
public class BombDodgePanel extends JPanel {

    // ==============================
    // 1. 게임 기본 변수 설정
    // ==============================

    static final int WIDTH = 960; // 게임 내부 화면의 가로 크기
    static final int HEIGHT = 540; // 게임 내부 화면의 세로 크기

    static final int RADIUS = 15; // 플레이어의 충돌 판정 반지름
    static final int WARNING = 30; // 공격 예고 시간 (약 0.5초)
    static final int SLAM = 18; // 촉수가 내려친 상태의 유지 시간 (약 0.3초)

    double x = WIDTH / 2.0; // 플레이어의 초기 X좌표 (480)
    double y = HEIGHT / 2.0; // 플레이어의 초기 Y좌표 (270)

    int hp = 5; // 플레이어의 초기 체력
    int ticks = 0; // 게임이 갱신된 횟수


    // ==============================
    // 2. 촉수 위치 설정
    // ==============================

    // 2차원 배열을 이용하여 촉수 8개의 좌표를 저장
    final int[][] tentacles = {
        {35, 35},   // 왼쪽 위 촉수
        {480, 35},  // 위쪽 중앙 촉수
        {925, 35},  // 오른쪽 위 촉수
        {35, 270},  // 왼쪽 중앙 촉수
        {925, 270}, // 오른쪽 중앙 촉수
        {35, 505},  // 왼쪽 아래 촉수
        {480, 505}, // 아래쪽 중앙 촉수
        {925, 505}  // 오른쪽 아래 촉수
    };

    // 현재 누르고 있는 키보드의 키를 저장
    // HashSet은 같은 값을 중복해서 저장하지 않음
    //예를 들면 w를 계속 누르면 arraylist는 www 이런식으로 중복저장되는 반면, hashset은 저장되고 다음 키 입력 때 사라짐
    final HashSet<Integer> keys = new HashSet<>();

    // 현재 진행 중인 촉수 공격 객체들을 저장
    // ArrayList는 객체를 자유롭게 추가하거나 삭제할 수 있음
    final ArrayList<Attack> attacks = new ArrayList<>();

    // 무작위 숫자를 생성하는 객체
    final Random random = new Random();

    // 일정한 시간마다 게임을 갱신하는 타이머
    // Timer는 클래스 이름으로 타이머 시작 정지 등 메서드를 포함함
    final Timer timer;
    static final int SURVIVAL_SECONDS = 30; // 촉수 피하기 제한 시간
    final long startNanos;
    int secondsLeft = SURVIVAL_SECONDS;


    // ==============================
    // 3. 이미지 불러오기
    // ==============================

    // 대기 중인 촉수 이미지 저장
    final BufferedImage idle = loadImage("idle.png");

    // 내려치는 촉수 이미지 저장
    final BufferedImage slam = loadImage("slam.png");

    // 플레이어인 수뭉이 이미지 저장
    final BufferedImage sumoong = loadImage("sumoong.png");


    // 이미지 파일의 이름을 전달받아 이미지를 반환하는 메서드
    private BufferedImage loadImage(String name) {

        // 이미지 파일을 읽는 과정에서 오류가 발생할 수 있으므로 try 사용
        // 실제 이미지 파일이 존재하는지까지 확인하지 않음->컴파일 오류가 생기지 않음
        //try는 항상 실행 이미지경로가 정확하고 정상적이면 catch는 실행x
        try {

            // images 폴더에서 해당 이미지의 위치를 찾고
            // ImageIO.read()를 이용하여 이미지를 읽은 뒤 반환
            return ImageIO.read(
                BombDodgePanel.class.getResource("/images/" + name)
                //getresource는 파일 찾기
            );

        }

        // 파일을 읽지 못하거나 이미지 경로가 잘못된 경우 실행
        catch (IOException | IllegalArgumentException e) {

            // 어떤 이미지에서 오류가 발생했는지 알려주고 예외 발생
            throw new IllegalStateException("Image missing: " + name, e);

        }
    }


    // ==============================
    // 4. 촉수 공격 내부 클래스
    // ==============================

    // 촉수 공격 하나의 정보를 저장하는 클래스
    static class Attack {
        //밑에 있는 놈들이 멤버변수
        double sx; // 촉수 공격의 시작 X좌표 sx = start x
        double sy; // 촉수 공격의 시작 Y좌표 sy = start y

        double angle; // 촉수가 공격하는 방향의 각도
        double length; // 촉수가 공격하는 길이

        int age = 0; // 공격이 생선된 이후 얼마나 시간이 지났는지 기록함->공격 예고와 공격하는데 사용하는 시간


        // Attack 클래스의 생성자
        // 촉수의 위치와 플레이어의 위치를 전달받음
        Attack(double sx, double sy, double x, double y) {

            // 전달받은 촉수의 X좌표를 멤버 변수에 저장
            this.sx = sx;

            // 전달받은 촉수의 Y좌표를 멤버 변수에 저장
            this.sy = sy;

            // 촉수에서 플레이어를 바라보는 방향의 각도를 계산
            // atan2()는 방향의 각도를 라디안 단위로 반환
            //플레이어의 위치와 촉수의 위치의 차이를 이용해 방향각도를 계산(아크탄젠트)
            angle = Math.atan2(y - sy, x - sx);

            // 촉수와 플레이어 사이의 직선거리를 계산(hypot=피타고라스로 빗변 길이계산)
            // 플레이어 위치보다 65만큼 더 길게 공격하도록 설정-> 플레이어가 맞도록 하기 위해
            length = Math.hypot(x - sx, y - sy) + 65;
        }


        // 촉수의 공격 판정 범위를 반환하는 메서드
        Shape area() {

            // 도형을 이동하거나 회전시키기 위한 객체 생성
            AffineTransform t = new AffineTransform();

            // 공격 도형의 시작점을 촉수의 위치로 이동
            t.translate(sx, sy);

            // 공격 도형을 플레이어를 향하는 각도로 회전
            t.rotate(angle);

            // 가로 길이가 length이고 세로 길이가 56인 사각형 생성->56은 난이도 조절로 임의로 설정한 길이
            //length는 hypot으로 구한 길이+65
            // -28은 공격 중심선 위쪽으로 28만큼 배치하기 위한 값
            // 이동과 회전이 적용된 사각형을 반환
            return t.createTransformedShape(
                new Rectangle2D.Double(0, -28, length, 56)
            );
        }
    }


    // ==============================
    // 5. 게임 패널 생성자
    // ==============================

    // BombDodgePanel 객체가 생성될 때 실행되는 생성자
    public BombDodgePanel() {

        // 게임 패널의 기본 가로, 세로 크기 설정
        setPreferredSize(new Dimension(WIDTH, HEIGHT));

        // 게임 패널이 키보드 입력을 받을 수 있도록 설정
        setFocusable(true);


        // 키보드 입력을 감지하는 이벤트 등록
        addKeyListener(new KeyAdapter() {

            // 키보드의 키를 눌렀을 때 실행되는 메서드
       
            public void keyPressed(KeyEvent e) {

                // 누른 키가 ESC인지 확인
                //KeyEvent.VK_ESCAPE = esc키의 고유 번호를 나타내는 상수
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {

                    // ESC를 눌렀다면 게임 프로그램 종료
                    System.exit(0);
                }

                // 현재 누른 키의 번호를 keys에 저장
                keys.add(e.getKeyCode());
            }


            // 키보드의 키에서 손을 뗐을 때 실행되는 메서드
            public void keyReleased(KeyEvent e) {

                // 손을 뗀 키를 keys에서 제거
                // hashset은 중복저장을 막아주는 것이지 새로운 키를 자동으로 삭제해주는 건 아니기 때문에 필요
                keys.remove(e.getKeyCode());
            }
        });



        // 약 16밀리초마다 update() 메서드를 실행하는 타이머 생성->1초에 60번 게임 갱신
        // e -> update()는 타이머 이벤트 발생 시 update()를 호출하는 람다식
        // 람다식: 인터페이스의 메서드를 간단하게 표현하기 위한 자바 문법
   
        timer = new Timer(1000 / 60, e -> update());

        // 타이머를 시작하여 게임 진행
        // start: Timer 클래스에 포함된 메서드
        startNanos = System.nanoTime();
        timer.start();
    }


    // ==============================
    // 6. 키보드 입력 확인 메서드
    // ==============================

    // 전달받은 두 개의 키 중 하나라도 눌려 있는지 확인
    // pressed란 메서드를 직접 만드는 과정->간단히 하기 위함
    boolean pressed(int a, int b) {

        // contains()는 해당 값이 저장되어 있는지 확인
        // ||는 두 조건 중 하나라도 참이면 참을 반환
        return keys.contains(a) || keys.contains(b);
    }


    // ==============================
    // 7. 플레이어 이동 메서드
    // ==============================

    // 키보드 입력에 따라 플레이어의 위치를 변경
    void movePlayer() {

        int dx = 0; // 플레이어의 가로 이동 방향
        int dy = 0; // 플레이어의 세로 이동 방향


        // A키 또는 왼쪽 방향키를 누르면 왼쪽으로 이동
        if (pressed(KeyEvent.VK_A, KeyEvent.VK_LEFT)) {
            dx--;
        }

        // D키 또는 오른쪽 방향키를 누르면 오른쪽으로 이동
        if (pressed(KeyEvent.VK_D, KeyEvent.VK_RIGHT)) {
            dx++;
        }

        // W키 또는 위쪽 방향키를 누르면 위쪽으로 이동
        if (pressed(KeyEvent.VK_W, KeyEvent.VK_UP)) {
            dy--;
        }

        // S키 또는 아래쪽 방향키를 누르면 아래쪽으로 이동
        if (pressed(KeyEvent.VK_S, KeyEvent.VK_DOWN)) {
            dy++;
        }


        // 가로 이동 방향과 세로 이동 방향을 이용하여
        // 이동 방향 벡터의 길이를 계산
        double len = Math.hypot(dx, dy);


        // 이동 방향 벡터의 길이가 0보다 크면 이동
        // 0인 경우에는 이동하지 않음
        if (len > 0) {

            // 플레이어의 X좌표 변경
            // 4.5는 한 번 갱신할 때 이동하는 거리
            x += 4.5 * dx / len;

            // 플레이어의 Y좌표 변경
            // len으로 나누어 대각선 이동 속도가 빨라지는 것을 방지
            // 그 이유로는 대각선으로 이동 시에 빗변의 길이로 계산되기 때문에 이동길이가 루트2만큼 길어짐
            y += 4.5 * dy / len;
        }


        // 플레이어의 X좌표가 화면 왼쪽이나 오른쪽을 벗어나지 않도록 제한
        // math.max는 둘중 큰걸 반환, math.min은 둘중 작은걸 반환
        //따라서 max는 왼쪽 벽을 넘지 못하게 반환, min은 오른쪽 벽을 넘지 못하게 반환
        x = Math.max(RADIUS, Math.min(WIDTH - RADIUS, x));

        // 플레이어의 Y좌표가 화면 위쪽이나 아래쪽을 벗어나지 않도록 제한
        //위와 같은 방식
        y = Math.max(RADIUS, Math.min(HEIGHT - RADIUS, y));
    }


    // ==============================
    // 8. 촉수 공격 생성 메서드
    // ==============================

    // 무작위로 촉수를 선택하여 공격을 생성
    void spawnAttack() {

        // nextInt(2)는 0 또는 1을 무작위로 반환
        // 따라서 count에는 3 또는 4가 저장됨 (3+0,3+1)
        int count = 3 + random.nextInt(2);

        // 이번 공격에서 선택된 촉수의 번호를 저장
        // 같은 촉수가 중복으로 선택되는 것을 방지-> hashset 사용
        HashSet<Integer> selected = new HashSet<>();


        // 선택된 촉수의 개수가 count보다 적으면 반복
        while (selected.size() < count) {

            // 0부터 7까지의 촉수 번호 중 하나를 무작위로 선택
            // tentacles.length는 전체 촉수 개수인 8
            // 위에 있는 2차원 배열에서 8개인 것이 정해짐
            int index = random.nextInt(tentacles.length);


            // 선택된 촉수 번호를 selected에 추가
            // 이미 존재하는 번호라면 false를 반환
            // 처음 선택된 번호라면 true를 반환
            if (selected.add(index)) {

                // 선택된 촉수의 X좌표와 Y좌표를 배열에 저장
                int[] p = tentacles[index];

                // 새로운 촉수 공격 객체를 생성하여 attacks에 추가
                // p[0]은 촉수의 X좌표
                // p[1]은 촉수의 Y좌표
                // x, y는 현재 플레이어의 위치
                attacks.add(new Attack(p[0], p[1], x, y));

                // 공격 생성 이후에는 플레이어의 위치를 추적하지 않음
            }
        }
    }


    // ==============================
    // 9. 게임 갱신 메서드
    // ==============================

    // 타이머에 의해 반복적으로 실행되는 게임의 핵심 메서드
    void update() {
        // 타이머가 울린 횟수 대신 실제로 지난 시간으로 계산
        int elapsed = (int) ((System.nanoTime() - startNanos) / 1_000_000_000L);
        secondsLeft = Math.max(0, SURVIVAL_SECONDS - elapsed);
        if (secondsLeft == 0) {
            stopGame();
            repaint();
            return;
        }

        // 키보드 입력에 따라 플레이어 이동
        movePlayer();

        // 게임 갱신 횟수를 1 증가
        ticks++;

        //촉수가 85번 갱신될때마다 공격
        if (ticks % 85 == 0) spawnAttack();


        // 공격 리스트의 마지막 객체부터 첫 번째 객체까지 반복
        // 뒤에서부터 검사하면 객체를 삭제할 때 인덱스 오류를 방지할 수 있음
        // arraylist는 length 대신 size 사용
        for (int i = attacks.size() - 1; i >= 0; i--) {

            // 공격 리스트에서 i번째 공격 객체를 가져옴
            Attack a = attacks.get(i);

            // 해당 공격의 갱신 횟수를 1 증가
            // 공격 예고를 하고 공격을 하기까지 시간 측정때문
            a.age++;


            // 공격 예고 시간이 끝나는 순간인지 확인
            // 촉수가 내려치는 순간에만 충돌 판정
            if (a.age == WARNING) {

                // 촉수의 사각형 공격 범위를 Area 객체로 생성
                // Area는 도형의 영역을 관리하고 도형끼리 겹치는 부분을 계산할 수 있는 자바 기본 클래스
                Area hit = new Area(a.area());


                // 촉수 공격 범위와 플레이어 충돌 범위가 서로 겹치는 부분 계산
                // intersect: 두 도형이 겹치는 부분만 남기는 메서드
                hit.intersect(

                    // 플레이어의 원형 충돌 범위를 Area 객체로 생성
                    new Area(

                        // 플레이어의 충돌 판정 원 생성
                        // ellipse2d: 2차원 원을 만들기 위해 제공하는 클래스
                        new Ellipse2D.Double(

                            x - RADIUS, // 원의 왼쪽 시작 X좌표
                            y - RADIUS, // 원의 위쪽 시작 Y좌표
                            RADIUS * 2, // 원의 가로 길이 (30)
                            RADIUS * 2  // 원의 세로 길이 (30)

                        )
                    )
                );


                // isEmpty()는 겹치는 영역이 없는지 확인
                // 만약 겹치는 영역이 있다면
                if (!hit.isEmpty()) {

                    // 플레이어의 체력을 1 감소
                    // Maht.max로 체력이 0보다 작아지지 않도록 제한
                    hp = Math.max(0, hp - 1);
                }
            }


            // 공격 예고 시간과 내려치기 시간이 모두 끝났는지 확인
            if (a.age >= WARNING + SLAM) {

                // 공격이 끝난 객체를 공격 리스트에서 제거
                attacks.remove(i);
            }
        }


        // 체력이 떨어지면 남은 시간과 관계없이 종료
        if (hp == 0) {

            // 타이머를 정지하여 게임 진행을 멈춤
            timer.stop();
        }


        // 변경된 게임 상태를 화면에 다시 그리도록 요청
        // 플레이어 좌표나 체력 변경 시 바로 반영되도록
        repaint();
    }


    // 통합 화면이 확인하는 결과 (0 진행, 1 성공, -1 실패)
    public int getResult() {
        if (hp == 0) return -1;
        if (secondsLeft == 0) return 1;
        return 0;
    }

    // 다음 스테이지로 가거나 메뉴로 나갈 때 호출함
    public void stopGame() {
        timer.stop();
        keys.clear();
    }

    // ==============================
    // 10. 게임 화면 출력 메서드
    // ==============================

    // 게임 화면에 배경, 촉수, 플레이어 등을 그리는 메서드
    protected void paintComponent(Graphics graphics) {

        // 부모 클래스인 JPanel의 화면 그리기 메서드 호출
        // 이전 화면을 정리하고 새로운 화면을 그릴 준비
        super.paintComponent(graphics);


        // 기존 그래픽 객체의 복사본을 생성
        // Graphics2D: 이미지, 도형, 글자 등을 화면에 그리기 위한 클래스
        // Graphics2D로 형변환하여 회전, 확대 등의 기능 사용
        Graphics2D g = (Graphics2D) graphics.create();


        // 실제 화면 크기에 맞춰 게임 전체를 확대하거나 축소
        g.scale(

            // 실제 화면 가로 크기(getwidth)를 기본 가로 크기로 나눔
            // 모니터마다 크기가 다르기 때문에 맞춰주기 위해 사용
            getWidth() / (double) WIDTH,

            // 실제 화면 세로 크기(getheight)를 기본 세로 크기로 나눔
            getHeight() / (double) HEIGHT
        );


        // 도형의 테두리를 부드럽게 출력하도록 설정
        g.setRenderingHint(
            RenderingHints.KEY_ANTIALIASING,
            RenderingHints.VALUE_ANTIALIAS_ON
        );


        // 이미지가 확대되거나 축소될 때 부드럽게 출력하도록 설정
        g.setRenderingHint(
            RenderingHints.KEY_INTERPOLATION,
            RenderingHints.VALUE_INTERPOLATION_BILINEAR
        );


        // ==============================
        // 11. 게임 배경 출력
        // ==============================

        // 배경에 사용할 어두운 초록색 설정
        // 각각 빨강, 초록, 파랑의 색상값을 의미
        g.setColor(new Color(22, 43, 39));

        // 화면 전체를 지정한 색상으로 채움
        // 0, 0은 화면의 왼쪽 위 좌표
        g.fillRect(0, 0, WIDTH, HEIGHT);


        // ==============================
        // 12. 촉수 공격 범위 출력
        // ==============================

        // 현재 진행 중인 모든 공격 객체를 하나씩 가져옴
        for (Attack a : attacks) {

            // 삼항 연산자를 이용하여 공격 상태에 따라 색상 변경
            // 공격 예고 중이면 반투명한 빨간색
            // 내려치는 중이면 반투명한 청록색
            g.setColor(
                a.age < WARNING
                ? new Color(255, 50, 50, 75)
                : new Color(70, 240, 190, 110)
            );


            // 촉수의 공격 판정 범위 내부를 지정된 색으로 채움
            g.fill(a.area());


            // 공격 예고 중이면 빨간색 테두리 설정
            // 내려치는 중이면 청록색 테두리 설정
            g.setColor(
                a.age < WARNING ? Color.RED : Color.CYAN
            );


            // 공격 범위 테두리의 굵기를 2로 설정
            g.setStroke(new BasicStroke(2));


            // 촉수 공격 범위의 테두리를 그림
            g.draw(a.area());


            // 공격 예고 시간이 끝났는지 확인
            if (a.age >= WARNING) {

                // 촉수 이미지만 회전시키기 위한 별도의 그래픽 객체 생성
                Graphics2D h = (Graphics2D) g.create();


                // 이미지 출력의 기준점을 촉수의 위치로 이동
                h.translate(a.sx, a.sy);


                // 촉수 이미지를 공격 방향의 각도로 회전
                h.rotate(a.angle);


                // 내려치는 촉수 이미지 출력
                h.drawImage(

                    slam, // 내려치는 촉수 이미지

                    0, // 이미지의 시작 X좌표

                    -28, // 이미지의 시작 Y좌표

                    (int) a.length, // 이미지의 가로 길이

                    56, // 이미지의 세로 길이

                    null // 별도의 이미지 관찰 객체를 사용하지 않음

                );


                // 사용이 끝난 그래픽 객체 h의 자원 해제
                // 다른 게임 화면에 회전이 적용되지 않도록 함
                h.dispose();
            }
        }


        // ==============================
        // 13. 대기 중인 촉수 이미지 출력
        // ==============================

        // 촉수 8개의 좌표 배열을 하나씩 가져옴
        for (int[] p : tentacles) {

            // 현재 촉수가 내려치고 있는지 확인하는 변수
            // 처음에는 공격 중이 아니라고 설정
            boolean striking = false;


            // 현재 진행 중인 모든 공격을 검사
            for (Attack a : attacks) {

                // 공격의 시작 X좌표와 촉수의 X좌표가 같고
                // 공격의 시작 Y좌표와 촉수의 Y좌표가 같고
                // 공격 예고 시간이 끝났는지 확인
                // &&는 모든 조건이 참일 때 참을 반환
                if (
                    a.sx == p[0]
                    && a.sy == p[1]
                    && a.age >= WARNING
                ) {

                    // 해당 촉수가 현재 내려치고 있다고 설정
                    striking = true;
                }
            }


            // 해당 촉수가 내려치고 있지 않다면 실행
            if (!striking) {

                // 대기 중인 촉수 이미지 출력
                g.drawImage(

                    idle, // 대기 중인 촉수 이미지

                    p[0] - 23, // 이미지의 왼쪽 시작 X좌표

                    p[1] - 30, // 이미지의 위쪽 시작 Y좌표

                    46, // 이미지의 가로 크기

                    60, // 이미지의 세로 크기

                    null // 별도의 이미지 관찰 객체를 사용하지 않음

                );
            }
        }


        // ==============================
        // 14. 플레이어 이미지 출력
        // ==============================

        // 현재 플레이어의 위치에 수뭉이 이미지 출력
        g.drawImage(

            sumoong, // 수뭉이 이미지

            (int) x - 15, // 이미지의 왼쪽 시작 X좌표

            (int) y - 21, // 이미지의 위쪽 시작 Y좌표

            30, // 이미지의 가로 크기

            42, // 이미지의 세로 크기

            null // 별도의 이미지 관찰 객체를 사용하지 않음

        );


        // ==============================
        // 15. 체력 및 남은 시간 출력
        // ==============================

        // 글자 색상을 흰색으로 설정
        g.setColor(Color.WHITE);


        // 글꼴을 SansSerif, 굵은 글씨, 크기 20으로 설정
        g.setFont(new Font("SansSerif", Font.BOLD, 20));


        // 현재 플레이어의 체력을 화면에 출력
        // 80, 28은 글자를 출력할 X좌표와 Y좌표
        g.drawString("HP: " + hp, 80, 28);


        // update에서 계산한 남은 시간을 오른쪽 위에 표시
        g.drawString(
            "TIME: " + secondsLeft,
            760,
            28
        );


        // ==============================
        // 16. 게임 종료 화면 출력
        // ==============================

        // 플레이어의 체력이 0이거나 제한 시간에 도달했는지 확인
        if (hp == 0 || secondsLeft == 0) {

            // 반투명한 검은색 설정
            // 160은 투명도를 나타내는 값
            g.setColor(new Color(0, 0, 0, 160));


            // 게임 화면 전체를 반투명한 검은색으로 덮음
            // (0,0)부터 가로 960,세로 540 사각형 그리기->위에서 width height 상수 선언함.
            g.fillRect(0, 0, WIDTH, HEIGHT);


            // 결과 문구의 색상을 흰색으로 설정
            g.setColor(Color.WHITE);


            // 결과 문구의 글꼴과 크기 설정
            g.setFont(new Font("SansSerif", Font.BOLD, 48));


            // 체력이 0이면 GAME OVER 문자열 저장
            // 체력이 0이 아니면 SUCCESS! 문자열 저장
            String s = hp == 0 ? "GAME OVER" : "SUCCESS!";


            // 게임 결과 문구를 화면에 출력
            // 화면에 문자열 그리는 자바 기본 메서드!!
            g.drawString(

                s, // 출력할 결과 문자열->위에 있는 s임.

                // 화면 가로 크기에서 문자열의 가로 길이를 빼고
                // 2로 나누어 글자를 가로 중앙에 배치
                //
                (WIDTH - g.getFontMetrics().stringWidth(s)) / 2,

                // 글자의 기준선을 화면 세로 중앙 위치에 배치
                HEIGHT / 2

            );
        }


        // 사용이 끝난 그래픽 객체 g의 자원 해제
        //위에서 graphics2d로 생성한 그림들을 dispose로 마무리
        g.dispose();
    }
}