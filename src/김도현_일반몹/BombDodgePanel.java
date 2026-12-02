package 김도현_일반몹;

// 발표 파트: 김도현_일반몹 — 촉수 피하기
import javax.swing.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Random;
import 문진원_Ui_통합.BufferedGamePanel;
import 문진원_Ui_통합.HealthBar;

// 기존 폭탄 피하기의 생성, 갱신, 충돌 판정 구조를 응용한 독립 패널
public class BombDodgePanel extends BufferedGamePanel {
    static final int WIDTH=960, HEIGHT=540;
    static final int RADIUS=15, WARNING=30, SLAM=18;
    static final int SURVIVAL_SECONDS = 30;
    double x=WIDTH/2.0, y=HEIGHT/2.0;
    static final int MAX_HP = 5;
    int hp=MAX_HP, ticks=0;
    int secondsLeft = SURVIVAL_SECONDS;
    final long startNanos;
    final int[][] tentacles={{35,35},{480,35},{925,35},{35,270},{925,270},{35,505},{480,505},{925,505}};
    final HashSet<Integer> keys=new HashSet<>();
    final ArrayList<Attack> attacks=new ArrayList<>();
    final Random random=new Random();
    final Timer timer;
    // src/images 폴더에서 이미지 읽기
    final BufferedImage idle=loadImage("idle.png"), slam=loadImage("slam.png"), sumoong=loadImage("training-sumoong.png");
    final BufferedImage map=loadImage("rift.png");
    private BufferedImage loadImage(String name){
        try { return ImageIO.read(BombDodgePanel.class.getResource("/images/"+name)); }
        catch(IOException | IllegalArgumentException e){ throw new IllegalStateException("Image missing: "+name,e); }
    }
    // 공격 시작 위치와 예고 시점의 목표 위치를 저장
    static class Attack {
        double sx,sy,angle,length;
        int age=0;
        Attack(double sx,double sy,double x,double y){
            this.sx=sx; this.sy=sy;
            angle=Math.atan2(y-sy,x-sx);
            length=Math.hypot(x-sx,y-sy)+65;
        }
        Shape area(){
            AffineTransform t=new AffineTransform();
            t.translate(sx,sy); t.rotate(angle);
            return t.createTransformedShape(new Rectangle2D.Double(0,-28,length,56));
        }
    }
    public int getResult() {
        if (hp == 0) return -1;
        if (secondsLeft == 0) return 1;
        return 0;
    }

    public void stopGame() {
        timer.stop();
        keys.clear();
    }

    public BombDodgePanel(){
        setPreferredSize(new Dimension(WIDTH,HEIGHT));
        setFocusable(true);
        addKeyListener(new KeyAdapter(){
            public void keyPressed(KeyEvent e){keys.add(e.getKeyCode());}
            public void keyReleased(KeyEvent e){keys.remove(e.getKeyCode());}
        });
        addFocusListener(new FocusAdapter(){public void focusLost(FocusEvent e){keys.clear();}});
        timer=new Timer(1000/60,e->update());
        startNanos = System.nanoTime();
        timer.start();
    }
    boolean pressed(int a,int b){return keys.contains(a)||keys.contains(b);}
    void movePlayer(){
        int dx=0,dy=0;
        if(pressed(KeyEvent.VK_A,KeyEvent.VK_LEFT)) dx--;
        if(pressed(KeyEvent.VK_D,KeyEvent.VK_RIGHT)) dx++;
        if(pressed(KeyEvent.VK_W,KeyEvent.VK_UP)) dy--;
        if(pressed(KeyEvent.VK_S,KeyEvent.VK_DOWN)) dy++;
        double len=Math.hypot(dx,dy);
        if(len>0){x+=4.5*dx/len;y+=4.5*dy/len;}
        x=Math.max(RADIUS,Math.min(WIDTH-RADIUS,x));
        y=Math.max(RADIUS,Math.min(HEIGHT-RADIUS,y));
    }
    // 무작위 촉수가 현재 플레이어 위치를 향해 공격 예고 (이후 추적하지 않음)
    void spawnAttack(){
        // 한 번에 3개 또는 4개의 촉수를 선택한다.
        int count=3+random.nextInt(2);
        HashSet<Integer> selected=new HashSet<>();
        while(selected.size()<count){
            int index=random.nextInt(tentacles.length);
            // 이미 선택된 촉수는 중복 생성하지 않는다.
            if(selected.add(index)){
                int[] p=tentacles[index];
                attacks.add(new Attack(p[0],p[1],x,y));
            }
        }
    }
    // 매 프레임 이동, 공격 생성, 충돌 검사
    void update(){
        int elapsedSeconds = (int) ((System.nanoTime() - startNanos) / 1_000_000_000L);
        secondsLeft = Math.max(0, SURVIVAL_SECONDS - elapsedSeconds);
        if (secondsLeft == 0) {
            timer.stop();
            repaint();
            return;
        }

        movePlayer(); ticks++;
        int interval=Math.max(25,85-(ticks/1200)*10);
        if(ticks%interval==0) spawnAttack();
        for(int i=attacks.size()-1;i>=0;i--){
            Attack a=attacks.get(i); a.age++;
            // 내려치는 순간에만 한 번 충돌 판정
            if(a.age==WARNING){
                Area hit=new Area(a.area());
                hit.intersect(new Area(new Ellipse2D.Double(x-RADIUS,y-RADIUS,RADIUS*2,RADIUS*2)));
                if(!hit.isEmpty()) hp=Math.max(0,hp-1);
            }
            if(a.age>=WARNING+SLAM) attacks.remove(i);
        }
        if(hp==0) timer.stop();
        repaint();
    }
    @Override
    protected void drawFrame(Graphics2D g) {
        // 실제 화면 크기에 맞게 게임 전체를 확대
        g.scale(getWidth() / (double) WIDTH, getHeight() / (double) HEIGHT);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(map, 0, 0, WIDTH, HEIGHT, null);
        g.setColor(new Color(0, 0, 0, 72));
        g.fillRect(0, 0, WIDTH, HEIGHT);
        for(Attack a:attacks){
            g.setColor(a.age<WARNING?new Color(255,50,50,75):new Color(70,240,190,110));g.fill(a.area());
            g.setColor(a.age<WARNING?Color.RED:Color.CYAN);g.setStroke(new BasicStroke(2));g.draw(a.area());
            if(a.age>=WARNING){
                Graphics2D h=(Graphics2D)g.create();h.translate(a.sx,a.sy);h.rotate(a.angle);
                // 공격 방향으로 회전한 좌표계에 촉수 이미지 출력
                h.drawImage(slam,0,-28,(int)a.length,56,null); h.dispose();
            }
        }
        // 가장자리 8곳에 대기 촉수 배치 (공격 중에는 내려치기 이미지로 대체)
        for(int[] p:tentacles){
            boolean striking=false;
            for(Attack a:attacks) if(a.sx==p[0] && a.sy==p[1] && a.age>=WARNING) striking=true;
            if(!striking) g.drawImage(idle,p[0]-23,p[1]-30,46,60,null);
        }
        // 플레이어 이미지: 기존 충돌 반경은 그대로 유지
        g.drawImage(sumoong,(int)x-15,(int)y-21,30,42,null);
        g.setColor(new Color(0, 0, 0, 175));
        g.fillRoundRect(70, 8, 285, 58, 10, 10);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Dialog", Font.BOLD, 16));
        g.drawString("1. 촉수 피하기  |  " + secondsLeft + "초", 82, 30);
        g.setFont(new Font("Dialog", Font.PLAIN, 13));
        g.drawString("방향키 / WASD로 이동  ·  ESC로 돌아가기", 82, 52);
        // 아래쪽 가운데 촉수 위에 체력바를 표시한다.
        HealthBar.draw(g, hp, MAX_HP, 439);
    }
}
