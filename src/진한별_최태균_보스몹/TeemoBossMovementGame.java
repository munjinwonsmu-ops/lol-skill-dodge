package 진한별_최태균_보스몹;

// 발표 파트: 진한별_최태균_보스몹 — 티모 생존전
import javax.swing.Timer;
import javax.swing.KeyStroke;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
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
import 문진원_Ui_통합.BufferedGamePanel;
import 문진원_Ui_통합.HealthBar;

/**
 * 보스 티모와 플레이어 수뭉이의 이동을 확인하는 간단한 게임입니다.
 * 방향키 또는 WASD로 수뭉이를 상하좌우로 움직일 수 있습니다.
 * 티모는 맵의 여러 위치에서 나타나며 투사체와 버섯으로 공격합니다.
 */
public class TeemoBossMovementGame extends BufferedGamePanel {
    private static final int GAME_WIDTH = 960;
    private static final int GAME_HEIGHT = 540;
    private static final int SCREEN_WIDTH = 1920;
    private static final int SCREEN_HEIGHT = 1080;

    private static final int PLAYER_DRAW_SIZE = 82;
    private static final int BOSS_DRAW_WIDTH = 150;
    private static final int BOSS_DRAW_HEIGHT = 140;
    private static final double PLAYER_SPEED = 300.0;
    private static final double GAME_DURATION_SECONDS = 30.0;

    private final Timer gameTimer;
    private int result;
    private final BufferedImage map;
    private double hp=100, poison, poisonTick, blind, slow, stasis, haste, shield, invulnerable;
    private double attackClock=0.7, dashX=0, dashY=-1;
    private int potions=2;
    private final double[] cooldown=new double[6];
    private final java.util.List<Attack> attacks=new java.util.ArrayList<>();
    private final java.util.Random random=new java.util.Random();
    private static class Attack {
        int type; double x,y,vx,vy,age,delay,life,r;
        Attack(int type,double x,double y,double vx,double vy,double delay,double life,double r){
            this.type=type;this.x=x;this.y=y;this.vx=vx;this.vy=vy;this.delay=delay;this.life=life;this.r=r;
        }
    }

    private final Set<Integer> pressedKeys = new HashSet<>();

    private final BufferedImage playerImage;
    private final BufferedImage bossImage;

    private double playerX = GAME_WIDTH / 2.0;
    private double playerY = GAME_HEIGHT - 85.0;

    private double bossX = GAME_WIDTH / 2.0;
    private double bossY = -BOSS_DRAW_HEIGHT;
    private float bossAlpha = 0.0f;
    private double bossPhaseTime = 0.0;
    private BossPhase bossPhase = BossPhase.HIDDEN;

    private long lastFrameTime;
    private double elapsedSeconds = 0.0;

    private enum BossPhase {
        HIDDEN, APPEARING, VISIBLE, DISAPPEARING
    }

    public TeemoBossMovementGame() throws IOException {
        setPreferredSize(new Dimension(SCREEN_WIDTH, SCREEN_HEIGHT));
        setFocusable(true);
        addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusLost(java.awt.event.FocusEvent event) {
                pressedKeys.clear();
            }
        });
        setDoubleBuffered(true);

        // 두 이미지가 모두 있어야 게임을 시작합니다.
        playerImage = loadRequiredImage("/images/sumoong.png");
        bossImage = loadRequiredImage("/images/teemo.png");
        map = loadRequiredImage("/images/rift.png");

        installKeyBindings();
        for(int i=0;i<6;i++) bindItem(i, i==5?KeyEvent.VK_SPACE:KeyEvent.VK_1+i);

        gameTimer = new Timer(16, this::updateGame);
        lastFrameTime = System.nanoTime();
        gameTimer.start();
    }

    public int getResult() {
        return result;
    }

    public void stopGame() {
        gameTimer.stop();
        pressedKeys.clear();
    }

    // 프로젝트의 src/images 폴더에 있는 필수 이미지를 읽습니다.
    private BufferedImage loadRequiredImage(String resourcePath) throws IOException {
        URL imageUrl = getClass().getResource(resourcePath);
        if (imageUrl == null) {
            throw new IOException("이미지 파일을 찾을 수 없습니다: " + resourcePath);
        }

        BufferedImage image = ImageIO.read(imageUrl);
        if (image == null) {
            throw new IOException("이미지 파일을 읽을 수 없습니다: " + resourcePath);
        }

        return image;
    }

    // 방향키와 WASD를 눌렀을 때 키 상태를 저장하고, 뗄 때 제거합니다.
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

    private void bindMovementKey(String name, int keyCode) {
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(keyCode, 0, false), name + "_PRESSED");
        getActionMap().put(name + "_PRESSED", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                pressedKeys.add(keyCode);
            }
        });

        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(keyCode, 0, true), name + "_RELEASED");
        getActionMap().put(name + "_RELEASED", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                pressedKeys.remove(keyCode);
            }
        });
    }

    private void updateGame(ActionEvent event) {
        long now = System.nanoTime();
        double deltaSeconds = (now - lastFrameTime) / 1_000_000_000.0;
        lastFrameTime = now;
        deltaSeconds = Math.min(deltaSeconds, 0.05);

        elapsedSeconds += deltaSeconds;
        if (elapsedSeconds >= GAME_DURATION_SECONDS) {
            result = 1;
            stopGame();
            return;
        }

        updateStatus(deltaSeconds);
        if(stasis<=0) movePlayer(deltaSeconds);
        updateBoss(deltaSeconds);
        updateAttacks(deltaSeconds);
        if (hp <= 0) {
            result = -1;
            stopGame();
        }
        repaint();
    }

    // 키 입력에 따라 수뭉이를 네 방향으로 이동시킵니다.
    private void movePlayer(double deltaSeconds) {
        double dx = 0.0;
        double dy = 0.0;

        if (pressedKeys.contains(KeyEvent.VK_LEFT) || pressedKeys.contains(KeyEvent.VK_A)) {
            dx -= 1.0;
        }
        if (pressedKeys.contains(KeyEvent.VK_RIGHT) || pressedKeys.contains(KeyEvent.VK_D)) {
            dx += 1.0;
        }
        if (pressedKeys.contains(KeyEvent.VK_UP) || pressedKeys.contains(KeyEvent.VK_W)) {
            dy -= 1.0;
        }
        if (pressedKeys.contains(KeyEvent.VK_DOWN) || pressedKeys.contains(KeyEvent.VK_S)) {
            dy += 1.0;
        }

        // 대각선으로 움직일 때 속도가 더 빨라지지 않도록 방향 벡터를 정규화합니다.
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length > 0.0) {
            dx /= length;
            dy /= length;
        }

        if(length>0){dashX=dx;dashY=dy;}
        double speed=PLAYER_SPEED*(haste>0?1.5:1)*(slow>0?0.6:1);
        playerX += dx * speed * deltaSeconds;
        playerY += dy * speed * deltaSeconds;

        // 수뭉이가 화면 밖으로 나가지 않도록 위치를 제한합니다.
        playerX = clamp(playerX, PLAYER_DRAW_SIZE / 2.0, GAME_WIDTH - PLAYER_DRAW_SIZE / 2.0);
        playerY = clamp(playerY, PLAYER_DRAW_SIZE / 2.0, GAME_HEIGHT - PLAYER_DRAW_SIZE / 2.0);
    }

    // 티모는 맵의 무작위 위치에서 나타났다가 투명해지는 동작을 반복합니다.
    private void updateBoss(double deltaSeconds) {
        bossPhaseTime += deltaSeconds;

        switch (bossPhase) {
            case HIDDEN:
                bossAlpha = 0.0f;
                if (bossPhaseTime >= 0.8) {
                    // 티모가 나타날 위치를 맵 안에서 무작위로 정합니다.
                    bossX = BOSS_DRAW_WIDTH / 2.0
                            + Math.random() * (GAME_WIDTH - BOSS_DRAW_WIDTH);
                    bossY = BOSS_DRAW_HEIGHT / 2.0
                            + Math.random() * (GAME_HEIGHT - BOSS_DRAW_HEIGHT);
                    changeBossPhase(BossPhase.APPEARING);
                }
                break;

            case APPEARING: {
                double progress = Math.min(1.0, bossPhaseTime / 0.6);
                bossAlpha = (float) easeInOut(progress);
                if (progress >= 1.0) {
                    changeBossPhase(BossPhase.VISIBLE);
                }
                break;
            }

            case VISIBLE:
                bossAlpha = 1.0f;
                if (bossPhaseTime >= 1.2) {
                    changeBossPhase(BossPhase.DISAPPEARING);
                }
                break;

            case DISAPPEARING: {
                double progress = Math.min(1.0, bossPhaseTime / 0.6);
                bossAlpha = (float) (1.0 - easeInOut(progress));
                if (progress >= 1.0) {
                    changeBossPhase(BossPhase.HIDDEN);
                }
                break;
            }
        }
    }

    private void changeBossPhase(BossPhase nextPhase) {
        bossPhase = nextPhase;
        bossPhaseTime = 0.0;
    }

    private double easeInOut(double value) {
        return value * value * (3.0 - 2.0 * value);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    protected void drawFrame(Graphics2D g) {
        double scaleX = getWidth() / (double) GAME_WIDTH;
        double scaleY = getHeight() / (double) GAME_HEIGHT;
        g.scale(scaleX, scaleY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        drawBackground(g);
        drawAttacks(g);
        drawBoss(g);
        drawPlayer(g);
        if(blind>0){
            java.awt.geom.Area darkness=new java.awt.geom.Area(new Rectangle(0,0,GAME_WIDTH,GAME_HEIGHT));
            darkness.subtract(new java.awt.geom.Area(new java.awt.geom.Ellipse2D.Double(playerX-125,playerY-125,250,250)));
            g.setColor(new Color(0,0,0,220));g.fill(darkness);
        }
        drawTimer(g); drawHUD(g);
    }

    // 아이템: 키를 누른 순간에만 사용 (키 반복 방지)
    private void bindItem(int i,int key){
        String name="item"+i;
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key,0,false),name);
        getActionMap().put(name,new AbstractAction(){public void actionPerformed(ActionEvent e){if(pressedKeys.add(key))useItem(i);}});
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key,0,true),name+"up");
        getActionMap().put(name+"up",new AbstractAction(){public void actionPerformed(ActionEvent e){pressedKeys.remove(key);}});
    }
    private void useItem(int i){
        if(cooldown[i]>0 || stasis>0 || hp<=0)return;
        switch(i){
            case 0: stasis=2;cooldown[i]=15;break;
            case 1: poison=blind=slow=0;cooldown[i]=10;break;
            case 2: if(potions>0 && hp<100){potions--;hp=Math.min(100,hp+30);}break;
            case 3: haste=3;cooldown[i]=10;break;
            case 4: shield=5;cooldown[i]=15;break;
            case 5:
                playerX=clamp(playerX+dashX*150,41,GAME_WIDTH-41);
                playerY=clamp(playerY+dashY*150,41,GAME_HEIGHT-41);cooldown[i]=8;break;
        }
    }
    private void updateStatus(double dt){
        for(int i=0;i<6;i++)cooldown[i]=Math.max(0,cooldown[i]-dt);
        blind-=dt;slow-=dt;stasis-=dt;haste-=dt;shield-=dt;invulnerable-=dt;
        if(poison>0){poison-=dt;poisonTick-=dt;if(poisonTick<=0){if(stasis<=0)hp=Math.max(0,hp-3);poisonTick+=1;}}
    }
    private void hit(int type){
        if(stasis>0 || invulnerable>0)return;
        if(shield>0){shield=0;return;}
        int[] damage={15,20,10,25,30};hp=Math.max(0,hp-damage[type]);invulnerable=0.5;
        if(type==0)blind=2;
        if(type==2){poison=3;poisonTick=1;}
        if(type==3)slow=2;
    }
    private void spawnAttack(){
        int type=random.nextInt(elapsedSeconds<10?2:elapsedSeconds<20?4:5);
        double angle=Math.atan2(playerY-bossY,playerX-bossX);
        if(type==0 || type==2){
            int count=type==0?1:5;
            for(int i=0;i<count;i++){
                double a=angle+(i-(count-1)/2.0)*0.25;
                attacks.add(new Attack(type,bossX,bossY,Math.cos(a)*420,Math.sin(a)*420,0.5,3,8));
            }
        }else if(type==1){
            attacks.add(new Attack(1,bossX,bossY,Math.cos(angle)*650,Math.sin(angle)*650,0.6,1.25,32));
        }else if(type==3){
            for(int i=0;i<5;i++)attacks.add(new Attack(3,45+random.nextDouble()*(GAME_WIDTH-90),45+random.nextDouble()*(GAME_HEIGHT-90),0,0,0.5,12,38));
        }else{
            for(int i=0;i<5;i++){
                double a=i*2*Math.PI/5;
                attacks.add(new Attack(4,clamp(playerX+(i==0?0:Math.cos(a)*100),30,GAME_WIDTH-30),clamp(playerY+(i==0?0:Math.sin(a)*100),30,GAME_HEIGHT-30),0,0,1,1.25,48));
            }
        }
    }
    private void updateAttacks(double dt){
        attackClock-=dt;
        if(attackClock<=0 && bossPhase==BossPhase.VISIBLE){spawnAttack();attackClock=elapsedSeconds<10?1.6:elapsedSeconds<20?1.1:0.75;}
        java.util.Iterator<Attack> it=attacks.iterator();
        while(it.hasNext()){
            Attack a=it.next();a.age+=dt;
            if(a.age>=a.life){it.remove();continue;}
            if(a.age<a.delay)continue;
            double step=Math.min(dt,a.age-a.delay);
            a.x+=a.vx*step;a.y+=a.vy*step;
            if(Math.hypot(playerX-a.x,playerY-a.y)<a.r+18){hit(a.type);it.remove();continue;}
            if(a.x<-80||a.x>GAME_WIDTH+80||a.y<-80||a.y>GAME_HEIGHT+80)it.remove();
        }
    }
    private void drawAttacks(Graphics2D g){
        for(Attack a:attacks){
            int x=(int)a.x,y=(int)a.y,r=(int)a.r;
            if(a.age<a.delay){
                g.setColor(new Color(255,65,65,150));
                if(a.type<=2){g.setStroke(new java.awt.BasicStroke(a.type==1?12:3));g.drawLine(x,y,x+(int)(a.vx*(a.type==1?0.65:2)),y+(int)(a.vy*(a.type==1?0.65:2)));g.setStroke(new java.awt.BasicStroke(1));}
                else {g.fillOval(x-r,y-r,r*2,r*2);g.setColor(Color.RED);g.drawOval(x-r,y-r,r*2,r*2);}
            }else if(a.type==3){
                g.setColor(new Color(100,220,80,a.age>1.5?90:230));g.fillOval(x-15,y-13,30,20);g.fillRect(x-4,y,8,15);g.drawOval(x-r,y-r,r*2,r*2);
            }else{
                g.setColor(a.type==4?new Color(170,60,230,180):a.type==1?new Color(255,110,60,210):new Color(170,255,70));g.fillOval(x-r,y-r,r*2,r*2);
            }
        }
    }
    private void drawHUD(Graphics2D g){
        g.setFont(new Font("Malgun Gothic",Font.BOLD,13));
        HealthBar.draw(g, (int) hp, 100);
        g.setColor(Color.WHITE);
        String status=(poison>0?"독 ":"")+(blind>0?"실명 ":"")+(slow>0?"둔화 ":"")+(stasis>0?"무적 ":"")+(haste>0?"가속 ":"")+(shield>0?"보호막":"");
        g.drawString(status,245,30);
        String[] names={"1 존야","2 수은","3 물약","4 장화","5 밴시","SPACE 점멸"};
        for(int i=0;i<6;i++){
            // 체력바 양옆에 아이템을 세 개씩 배치한다.
            int x = 103 + i * 91;
            if (i >= 3) x += 213;
            int y = GAME_HEIGHT - 57;
            g.setColor(new Color(0,0,0,190));g.fillRoundRect(x,y,86,49,8,8);
            boolean ready=i==2?potions>0:cooldown[i]<=0;
            g.setColor(ready?new Color(230,205,110):Color.GRAY);g.drawRoundRect(x,y,86,49,8,8);g.drawString(names[i],x+5,y+17);
            g.drawString(i==2?potions+"개":ready?"사용 가능":String.format("%.1f초",cooldown[i]),x+5,y+36);
        }
        if(stasis>0||shield>0){g.setColor(stasis>0?Color.YELLOW:Color.CYAN);g.setStroke(new java.awt.BasicStroke(3));g.drawOval((int)playerX-42,(int)playerY-42,84,84);g.setStroke(new java.awt.BasicStroke(1));}
    }

    private void drawTimer(Graphics2D g) {
        String timerText = String.format("티모  |  %.1f / 30.0초", Math.min(elapsedSeconds, GAME_DURATION_SECONDS));
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRoundRect(12, 12, 178, 30, 12, 12);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Malgun Gothic", Font.BOLD, 12));
        g.drawString(timerText, 22, 32);
    }

    private void drawBackground(Graphics2D g) {
        g.drawImage(map, 0, 0, GAME_WIDTH, GAME_HEIGHT, null);
        g.setColor(new Color(0, 0, 0, 94));
        g.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT);
    }

    private void drawBoss(Graphics2D g) {
        if (bossAlpha <= 0.0f) {
            return;
        }

        Graphics2D bossGraphics = (Graphics2D) g.create();
        bossGraphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, bossAlpha));
        int drawX = (int) bossX - BOSS_DRAW_WIDTH / 2;
        int drawY = (int) bossY - BOSS_DRAW_HEIGHT / 2;
        bossGraphics.drawImage(bossImage, drawX, drawY,
                BOSS_DRAW_WIDTH, BOSS_DRAW_HEIGHT, null);
        bossGraphics.dispose();
    }

    private void drawPlayer(Graphics2D g) {
        int drawX = (int) playerX - PLAYER_DRAW_SIZE / 2;
        int drawY = (int) playerY - PLAYER_DRAW_SIZE / 2;
        g.drawImage(playerImage, drawX, drawY,
                PLAYER_DRAW_SIZE, PLAYER_DRAW_SIZE, null);
    }
}
