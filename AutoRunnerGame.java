import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;
import javax.sound.sampled.*;
import java.io.File;

public class AutoRunnerGame extends JPanel implements ActionListener, KeyListener {

    double playerRotation = 0; 
    double rotationSpeed = 0;  
    Clip jumpClip;             
    Clip bgMusic;             

    JFrame frame;
    Timer timer;

    enum State { MENU, DIFFICULTY, GAME }
    State gameState = State.MENU;

    Rectangle player = new Rectangle(100, 300, 40, 40);
    int yVelocity = 0;
    final int GRAVITY = 1;
    boolean onGround = true;

    int jumpCount = 0;
    final int MAX_JUMPS = 2;

    ArrayList<Polygon> obstacles = new ArrayList<>();
    ArrayList<Rectangle> coins = new ArrayList<>();
    ArrayList<Rectangle> platforms = new ArrayList<>();

    Random rand = new Random();

    int score = 0;
    boolean gameOver = false;

    // Menu buttons
    Rectangle playButton = new Rectangle(300, 200, 200, 60);
    Rectangle quitButton = new Rectangle(300, 300, 200, 60);

    // Difficulty buttons
    Rectangle easyButton = new Rectangle(150, 200, 150, 60);
    Rectangle normalButton = new Rectangle(325, 200, 150, 60);
    Rectangle hardButton = new Rectangle(500, 200, 150, 60);
    boolean platformsEnabled = true;
    String difficulty = "EASY"; 

    public AutoRunnerGame() {
        frame = new JFrame("Dumb Little Game I Made In A Day");
        frame.setSize(800, 500);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(this);
        frame.addKeyListener(this);
        frame.setVisible(true);
        setBackground(Color.white);

        timer = new Timer(16, this);
        timer.start();

        // Load jump sound
        try {
            AudioInputStream audioIn = AudioSystem.getAudioInputStream(
                    new File("C:/path/to/your/file/ytmp3free.cc_jump-sound-effect-youtubemp3free.org.wav")
            );
            jumpClip = AudioSystem.getClip();
            jumpClip.open(audioIn);
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Load background music
        try {
            AudioInputStream musicStream = AudioSystem.getAudioInputStream(
                    getClass().getResource("/Sounds/Cyberattack - Renextremo.wav")
            );
            bgMusic = AudioSystem.getClip();
            bgMusic.open(musicStream);
            bgMusic.loop(Clip.LOOP_CONTINUOUSLY);
            bgMusic.stop(); // start stopped
        } catch (Exception e) {
            e.printStackTrace();
        }

        frame.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                handleMouseClick(e.getX(), e.getY());
            }
        });
    }

    private void handleMouseClick(int mx, int my) {
        if (gameState == State.MENU) {
            if (playButton.contains(mx, my)) {
                gameState = State.DIFFICULTY;
            }
            if (quitButton.contains(mx, my)) {
                System.exit(0);
            }
        } else if (gameState == State.DIFFICULTY) {
            handleDifficultyClick(mx, my);
        }
    }

    private void handleDifficultyClick(int mx, int my) {
        if (easyButton.contains(mx, my)) {
            platformsEnabled = true;
            difficulty = "EASY";
            startGame();
        }
        if (normalButton.contains(mx, my)) {
            platformsEnabled = false;
            difficulty = "NORMAL";
            startGame();
        }
        if (hardButton.contains(mx, my)) {
            platformsEnabled = false;
            difficulty = "HARD";
            startGame();
        }
    }

    private void startGame() {
        gameState = State.GAME;
        restartGame();

        if (bgMusic != null && !bgMusic.isRunning()) {
            bgMusic.setFramePosition(0);
            bgMusic.start();
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (gameState == State.GAME && !gameOver) {
            updatePlayer();
            spawnObjects();
            moveObjects();
            checkCollisions();
        }
        repaint();
    }

    private void updatePlayer() {
        yVelocity += GRAVITY;
        player.y += yVelocity;

        if (player.y >= 300) {
            player.y = 300;
            yVelocity = 0;
            onGround = true;
            jumpCount = 0;
            rotationSpeed = 0;
            playerRotation = 0;
        }

        onGround = false;
        if (platformsEnabled) {
            for (Rectangle p : platforms) {
                boolean falling = yVelocity >= 0;
                boolean withinX = player.x + player.width > p.x && player.x < p.x + p.width;
                boolean hittingTop = player.y + player.height >= p.y && player.y + player.height <= p.y + 20;
                if (falling && withinX && hittingTop) {
                    player.y = p.y - player.height;
                    yVelocity = 0;
                    onGround = true;
                    jumpCount = 0;
                    rotationSpeed = 0;
                    playerRotation = 0;
                }
            }
        }

        if (player.y < 0) player.y = 0;

        if (!onGround) {
            playerRotation += rotationSpeed;
        }
    }

    private void spawnObjects() {
        if (platformsEnabled) {
            int minDistance = 250;
            boolean canSpawn = true;
            if (!platforms.isEmpty()) {
                Rectangle lastPlatform = platforms.get(platforms.size() - 1);
                if (lastPlatform.x > 800 - minDistance) canSpawn = false;
            }
            if (rand.nextInt(200) == 1 && canSpawn) {
                int platformY = 80 + rand.nextInt(250);
                Rectangle newPlatform = new Rectangle(800, platformY, 120, 20);
                boolean overlaps = false;
                for (Rectangle p : platforms) if (newPlatform.intersects(p)) overlaps = true;
                if (!overlaps) platforms.add(newPlatform);
            }
        }

        int obstacleChance = 80; 
        if (difficulty.equals("NORMAL")) obstacleChance = 50;
        if (difficulty.equals("HARD")) obstacleChance = 30;

        if (rand.nextInt(obstacleChance) == 1) {
            int x = 800;
            int y = 300;
            int size = 40;
            int[] xPoints = { x, x + size, x + size/2 };
            int[] yPoints = { y + size, y + size, y };
            obstacles.add(new Polygon(xPoints, yPoints, 3));
        }

        if (rand.nextInt(60) == 1) {
            Rectangle coin = new Rectangle(800, 250 + rand.nextInt(80), 20, 20);
            boolean coinOverlaps = false;
            for (Polygon o : obstacles) if (o.intersects(coin)) coinOverlaps = true;
            if (!coinOverlaps) coins.add(coin);
        }
    }

    private void moveObjects() {
        Iterator<Polygon> obIt = obstacles.iterator();
        while (obIt.hasNext()) {
            Polygon o = obIt.next();
            for (int i = 0; i < o.npoints; i++) o.xpoints[i] -= 8;
            o.invalidate();
            if (o.getBounds().x + o.getBounds().width < 0) obIt.remove();
        }

        Iterator<Rectangle> coinIt = coins.iterator();
        while (coinIt.hasNext()) {
            Rectangle c = coinIt.next();
            c.x -= 8;
            if (c.x < -20) coinIt.remove();
        }

        if (platformsEnabled) {
            Iterator<Rectangle> platIt = platforms.iterator();
            while (platIt.hasNext()) {
                Rectangle p = platIt.next();
                p.x -= 8;
                if (p.x < -150) platIt.remove();
            }
        }
    }

    private void checkCollisions() {
        for (Polygon o : obstacles) {
            if (o.intersects(player)) gameOver = true;
        }

        Iterator<Rectangle> it = coins.iterator();
        while (it.hasNext()) {
            Rectangle c = it.next();
            if (player.intersects(c)) {
                score++;
                it.remove();
            }
        }
    }

    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (gameState == State.MENU) drawMenu(g);
        else if (gameState == State.DIFFICULTY) drawDifficultyScreen(g);
        else if (gameState == State.GAME) drawGame(g);
    }

    private void drawMenu(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;

        g2.setColor(Color.black);
        g2.setFont(new Font("Arial", Font.BOLD, 48));
        g2.drawString("DLGIMIAD", 285, 120);
        g2.setColor(Color.blue);
        g2.setFont(new Font("Arial", Font.BOLD, 60));
        g2.drawString("2", 380, 180);

        g2.setFont(new Font("Arial", Font.BOLD, 24));
        g2.setColor(Color.green);
        g2.fill(playButton);
        g2.setColor(Color.black);
        g2.drawString("PLAY", playButton.x + 65, playButton.y + 40);

        g2.setColor(Color.red);
        g2.fill(quitButton);
        g2.setColor(Color.black);
        g2.drawString("QUIT", quitButton.x + 65, quitButton.y + 40);
    }

    private void drawDifficultyScreen(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;

        g2.setColor(Color.black);
        g2.setFont(new Font("Arial", Font.BOLD, 48));
        g2.drawString("CHOOSE DIFFICULTY", 150, 120);

        g2.setFont(new Font("Arial", Font.BOLD, 24));
        g2.setColor(Color.green);
        g2.fill(easyButton);
        g2.setColor(Color.black);
        g2.drawString("EASY", easyButton.x + 45, easyButton.y + 40);

        g2.setColor(Color.orange);
        g2.fill(normalButton);
        g2.setColor(Color.black);
        g2.drawString("NORMAL", normalButton.x + 25, normalButton.y + 40);

        g2.setColor(Color.red);
        g2.fill(hardButton);
        g2.setColor(Color.black);
        g2.drawString("HARD", hardButton.x + 40, hardButton.y + 40);
    }

    private void drawGame(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;

        g2.setColor(Color.lightGray);
        g2.fillRect(0, 340, 800, 200);

        Graphics2D g2d = (Graphics2D) g2.create();
        g2d.setColor(Color.blue);
        g2d.rotate(playerRotation, player.x + player.width / 2, player.y + player.height / 2);
        g2d.fillRect(player.x, player.y, player.width, player.height);
        g2d.dispose();

        g2.setColor(Color.red);
        for (Polygon tri : obstacles) g2.fillPolygon(tri);

        g2.setColor(Color.yellow);
        for (Rectangle c : coins) g2.fillOval(c.x, c.y, c.width, c.height);

        if (platformsEnabled) {
            g2.setColor(Color.darkGray);
            for (Rectangle p : platforms) g2.fillRect(p.x, p.y, p.width, p.height);
        }

        g2.setColor(Color.black);
        g2.setFont(new Font("Arial", Font.BOLD, 24));
        g2.drawString("Score: " + score, 10, 25);

        if (gameOver) {
            g2.setFont(new Font("Arial", Font.BOLD, 48));
            g2.drawString("GAME OVER", 250, 200);

            g2.setFont(new Font("Arial", Font.BOLD, 28));
            g2.drawString("Press SPACE to Restart", 235, 260);
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_SPACE) {
            if (jumpCount < MAX_JUMPS) {
                yVelocity = -15;
                jumpCount++;
                onGround = false;

                rotationSpeed = Math.PI / 15;

                if (jumpClip != null) {
                    if (jumpClip.isRunning()) jumpClip.stop();
                    jumpClip.setFramePosition(0);
                    jumpClip.start();
                }
            }
            if (gameOver) restartGame();
        }

        if (e.getKeyCode() == KeyEvent.VK_DOWN) onGround = false;
    }

    @Override
    public void keyReleased(KeyEvent e) {}
    @Override public void keyTyped(KeyEvent e) {}

    private void restartGame() {
        score = 0;
        obstacles.clear();
        coins.clear();
        platforms.clear();
        player.y = 300;
        yVelocity = 0;
        jumpCount = 0;
        playerRotation = 0;
        rotationSpeed = 0;
        gameOver = false;
    }

    public static void main(String[] args) {
        new AutoRunnerGame();
    }
}
