package Asteroids;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Shape;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.prefs.Preferences;

public class Main extends Application {

    private Polygon player;
    private Polygon thrustFlame;
    private Pane pane;

    private double velocityX = 0;
    private double velocityY = 0;
    private double rotationAngle = 0;

    private final double ROTATION_SPEED = 220;
    private final double THRUST_ACCEL = 350;
    private final double FRICTION = 0.985;

    private final Set<KeyCode> activeKeys = new HashSet<>();
    private final List<Particle> particles = new ArrayList<>();
    private final List<Asteroid> asteroids = new ArrayList<>();
    private final List<Laser> lasers = new ArrayList<>();
    private final List<Laser> enemyLasers = new ArrayList<>();

    private Saucer saucer = null;
    private double saucerSpawnTimer = 15.0;

    private double fireCooldown = 0;
    private final double COOLDOWN_TIME = 0.20;

    private double invulnerableTime = 0;
    private final double INVULNERABILITY_DURATION = 2.0;

    private int score = 0;
    private int nextExtraLifeScore = 10000;
    private Text scoreText;
    private int lives = 3;
    private Text livesText;
    private Text gameOverText;
    private boolean isGameOver = false;

    private byte[] laserPCM;
    private byte[] explosionPCM;
    private byte[] hitPCM;
    private byte[] gameOverPCM;

    private int highScore = 0;
    private Text highScoreText;
    private final Preferences prefs = Preferences.userNodeForPackage(Main.class);
    private final Random random = new Random();

    @Override
    public void start(Stage s) {
        pane = new Pane();
        pane.setMinSize(800, 600);
        Scene scene = new Scene(pane, 800, 600);

        initSounds();

        scoreText = new Text("SCORE: 0");
        scoreText.setFill(Color.WHITE);
        scoreText.setFont(Font.font("Courier New", 24));
        scoreText.setTranslateX(20);
        scoreText.setTranslateY(40);

        livesText = new Text("LIVES: 3");
        livesText.setFill(Color.WHITE);
        livesText.setFont(Font.font("Courier New", 24));
        livesText.setTranslateX(650);
        livesText.setTranslateY(40);

        gameOverText = new Text("    GAME OVER\nPRESS R TO RESTART");
        gameOverText.setFill(Color.RED);
        gameOverText.setFont(Font.font("Courier New", 36));
        gameOverText.setTranslateX(200);
        gameOverText.setTranslateY(280);
        gameOverText.setVisible(false);

        highScore = prefs.getInt("HIGH_SCORE", 0);

        highScoreText = new Text("HIGH: " + highScore);
        highScoreText.setFill(Color.YELLOW);
        highScoreText.setFont(Font.font("Courier New", 24));
        highScoreText.setTranslateX(320);
        highScoreText.setTranslateY(40);

        for (int i = 0; i < 80; i++) {
            double radius = 0.5 + (random.nextDouble() * 1.5);
            Circle star = new Circle(radius, Color.WHITE);
            star.setTranslateX(random.nextDouble() * 800);
            star.setTranslateY(random.nextDouble() * 600);
            star.setOpacity(0.2 + (random.nextDouble() * 0.6));
            pane.getChildren().add(star);
        }

        spawnInitialAsteroids(4);

        player = new Polygon(
            15.0, 0.0,
            -10.0, -10.0,
            -6.0, 0.0,
            -10.0, 10.0
        );
        player.setFill(Color.BLACK);
        player.setStroke(Color.WHITE);
        player.setStrokeWidth(2);
        player.setTranslateX(400);
        player.setTranslateY(300);

        thrustFlame = new Polygon(
            -8.0, -5.0,
            -18.0, 0.0,
            -8.0, 5.0
        );
        thrustFlame.setFill(Color.BLACK);
        thrustFlame.setStroke(Color.WHITE);
        thrustFlame.setStrokeWidth(1.5);
        thrustFlame.setVisible(false);
        thrustFlame.setTranslateX(400);
        thrustFlame.setTranslateY(300);

        scene.setFill(Color.BLACK);
        pane.getChildren().addAll(livesText, scoreText, highScoreText, gameOverText, thrustFlame, player);

        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.E&& !isGameOver && invulnerableTime <= 0) {
                triggerHyperspace();
            }
            activeKeys.add(e.getCode());
        });
        scene.setOnKeyReleased(e -> activeKeys.remove(e.getCode()));

        AnimationTimer timer = new AnimationTimer() {
            long lastUpdate = 0;

            @Override
            public void handle(long now) {
                if (lastUpdate == 0) {
                    lastUpdate = now;
                    return;
                }
                double dt = (now - lastUpdate) / 1_000_000_000.0;
                lastUpdate = now;
                updateGame(dt);
            }
        };

        timer.start();

        s.setTitle("Asteroids - Classic Arcade");
        s.setResizable(false);
        s.setScene(scene);
        s.show();
    }

    private void updateGame(double deltaTime) {
        if (isGameOver) {
            if (activeKeys.contains(KeyCode.R)) {
                resetFullGame();
            }
            return;
        }

        if (invulnerableTime > 0) {
            invulnerableTime -= deltaTime;
            boolean visible = ((int) (invulnerableTime * 10) % 2 == 0);
            player.setOpacity(visible ? 0.3 : 1.0);
            thrustFlame.setOpacity(visible ? 0.3 : 1.0);
        } else {
            player.setOpacity(1.0);
            thrustFlame.setOpacity(1.0);
        }

        saucerSpawnTimer -= deltaTime;
        if (saucerSpawnTimer <= 0 && saucer == null) {
            saucer = new Saucer();
            pane.getChildren().add(saucer.shape);
            saucerSpawnTimer = 20.0 + random.nextDouble() * 10.0;
        }

        if (saucer != null) {
            saucer.update(deltaTime, player.getTranslateX(), player.getTranslateY());
            saucer.shootTimer -= deltaTime;
            if (saucer.shootTimer <= 0) {
                double angle = Math.atan2(player.getTranslateY() - saucer.shape.getTranslateY(),
                                          player.getTranslateX() - saucer.shape.getTranslateX());
                angle += (random.nextDouble() - 0.5) * 0.4;
                Laser enemyLaser = new Laser(saucer.shape.getTranslateX(), saucer.shape.getTranslateY(), Math.toDegrees(angle), Color.RED);
                enemyLasers.add(enemyLaser);
                pane.getChildren().add(enemyLaser.shape);
                saucer.shootTimer = 1.8;
            }

            if (saucer.shape.getTranslateX() < -40 || saucer.shape.getTranslateX() > 840) {
                pane.getChildren().remove(saucer.shape);
                saucer = null;
            }
        }

        if (invulnerableTime <= 0) {
            boolean hit = false;
            for (Asteroid ast : asteroids) {
                if (checkCollision(player, ast.shape)) {
                    hit = true;
                    break;
                }
            }
            if (!hit && saucer != null && checkCollision(player, saucer.shape)) {
                hit = true;
            }
            if (!hit) {
                for (Laser el : enemyLasers) {
                    if (checkCollision(player, el.shape)) {
                        hit = true;
                        break;
                    }
                }
            }

            if (hit) {
                createExplosion(player.getTranslateX(), player.getTranslateY(), 25);
                lives--;
                livesText.setText("LIVES: " + lives);

                if (lives <= 0) {
                    isGameOver = true;
                    gameOverText.setVisible(true);
                    player.setVisible(false);
                    thrustFlame.setVisible(false);
                    playSound(gameOverPCM);
                } else {
                    playSound(hitPCM);
                    respawnPlayer();
                }
                return;
            }
        }

        if (activeKeys.contains(KeyCode.A) || activeKeys.contains(KeyCode.LEFT)) {
            rotationAngle -= ROTATION_SPEED * deltaTime;
        }
        if (activeKeys.contains(KeyCode.D) || activeKeys.contains(KeyCode.RIGHT)) {
            rotationAngle += ROTATION_SPEED * deltaTime;
        }
        player.setRotate(rotationAngle);
        thrustFlame.setRotate(rotationAngle);

        double radians = Math.toRadians(rotationAngle);
        if (activeKeys.contains(KeyCode.W) || activeKeys.contains(KeyCode.UP)) {
            velocityX += Math.cos(radians) * THRUST_ACCEL * deltaTime;
            velocityY += Math.sin(radians) * THRUST_ACCEL * deltaTime;

            thrustFlame.setVisible(true);

            double backX = player.getTranslateX() - Math.cos(radians) * 12;
            double backY = player.getTranslateY() - Math.sin(radians) * 12;
            double blastAngle = radians + Math.PI + (random.nextDouble() - 0.5) * 0.5;
            double exhaustSpeed = 120 + random.nextDouble() * 80;

            Particle p = new Particle(backX, backY, Math.cos(blastAngle) * exhaustSpeed, Math.sin(blastAngle) * exhaustSpeed, Color.ORANGE);
            particles.add(p);
            pane.getChildren().add(p.shape);
        } else {
            thrustFlame.setVisible(false);
        }

        velocityX *= FRICTION;
        velocityY *= FRICTION;
        player.setTranslateX(player.getTranslateX() + velocityX * deltaTime);
        player.setTranslateY(player.getTranslateY() + velocityY * deltaTime);
        thrustFlame.setTranslateX(player.getTranslateX());
        thrustFlame.setTranslateY(player.getTranslateY());

        wrapBounds(player, 20);
        wrapBounds(thrustFlame, 20);

        List<Particle> deadParticles = new ArrayList<>();
        for (Particle p : particles) {
            p.shape.setTranslateX(p.shape.getTranslateX() + p.velocityX * deltaTime);
            p.shape.setTranslateY(p.shape.getTranslateY() + p.velocityY * deltaTime);
            p.life -= deltaTime * 2.5;
            p.shape.setOpacity(Math.max(0, p.life));
            if (p.life <= 0) deadParticles.add(p);
        }
        for (Particle p : deadParticles) {
            pane.getChildren().remove(p.shape);
            particles.remove(p);
        }

        for (Asteroid ast : asteroids) {
            ast.shape.setTranslateX(ast.shape.getTranslateX() + ast.velocityX * deltaTime);
            ast.shape.setTranslateY(ast.shape.getTranslateY() + ast.velocityY * deltaTime);
            ast.shape.setRotate(ast.shape.getRotate() + ast.rotationSpeed * deltaTime);
            wrapBounds(ast.shape, 40);
        }

        if (fireCooldown > 0) fireCooldown -= deltaTime;
        if (activeKeys.contains(KeyCode.SPACE) && fireCooldown <= 0) {
            double noseX = player.getTranslateX() + Math.cos(radians) * 15;
            double noseY = player.getTranslateY() + Math.sin(radians) * 15;
            Laser laser = new Laser(noseX, noseY, rotationAngle, Color.WHITE);
            lasers.add(laser);
            pane.getChildren().add(laser.shape);
            fireCooldown = COOLDOWN_TIME;
            playSound(laserPCM);
        }

        updateLasers(lasers, deltaTime);
        updateLasers(enemyLasers, deltaTime);

        List<Asteroid> newAsteroids = new ArrayList<>();
        List<Asteroid> destroyedAsteroids = new ArrayList<>();
        List<Laser> spentLasers = new ArrayList<>();

        for (Laser laser : lasers) {
            for (Asteroid ast : asteroids) {
                if (checkCollision(laser.shape, ast.shape)) {
                    destroyedAsteroids.add(ast);
                    spentLasers.add(laser);
                    addScore(ast.size.points);
                    createExplosion(ast.shape.getTranslateX(), ast.shape.getTranslateY(), ast.size.radius > 20 ? 15 : 8);

                    if (ast.size == AsteroidSize.LARGE) {
                        newAsteroids.add(new Asteroid(ast.shape.getTranslateX(), ast.shape.getTranslateY(), AsteroidSize.MEDIUM));
                        newAsteroids.add(new Asteroid(ast.shape.getTranslateX(), ast.shape.getTranslateY(), AsteroidSize.MEDIUM));
                    } else if (ast.size == AsteroidSize.MEDIUM) {
                        newAsteroids.add(new Asteroid(ast.shape.getTranslateX(), ast.shape.getTranslateY(), AsteroidSize.SMALL));
                        newAsteroids.add(new Asteroid(ast.shape.getTranslateX(), ast.shape.getTranslateY(), AsteroidSize.SMALL));
                    }
                    playSound(explosionPCM);
                    break;
                }
            }
            if (saucer != null && checkCollision(laser.shape, saucer.shape)) {
                spentLasers.add(laser);
                createExplosion(saucer.shape.getTranslateX(), saucer.shape.getTranslateY(), 20);
                pane.getChildren().remove(saucer.shape);
                saucer = null;
                addScore(200);
                playSound(explosionPCM);
            }
        }

        for (Laser laser : spentLasers) {
            pane.getChildren().remove(laser.shape);
            lasers.remove(laser);
        }
        for (Asteroid ast : destroyedAsteroids) {
            pane.getChildren().remove(ast.shape);
            asteroids.remove(ast);
        }

        asteroids.addAll(newAsteroids);
        for (Asteroid ast : newAsteroids) {
            pane.getChildren().add(ast.shape);
        }

        if (asteroids.isEmpty()) {
            spawnInitialAsteroids(5);
        }
    }

    private void updateLasers(List<Laser> list, double deltaTime) {
        List<Laser> dead = new ArrayList<>();
        for (Laser l : list) {
            l.shape.setTranslateX(l.shape.getTranslateX() + l.velocityX * deltaTime);
            l.shape.setTranslateY(l.shape.getTranslateY() + l.velocityY * deltaTime);
            l.lifeTime -= deltaTime;
            if (l.lifeTime <= 0 || l.shape.getTranslateX() < 0 || l.shape.getTranslateX() > 800 ||
                l.shape.getTranslateY() < 0 || l.shape.getTranslateY() > 600) {
                dead.add(l);
            }
        }
        for (Laser l : dead) {
            pane.getChildren().remove(l.shape);
            list.remove(l);
        }
    }

    private void addScore(int pts) {
        score += pts;
        scoreText.setText("SCORE: " + score);
        if (score >= nextExtraLifeScore) {
            lives++;
            livesText.setText("LIVES: " + lives);
            nextExtraLifeScore += 10000;
        }
        if (score > highScore) {
            highScore = score;
            highScoreText.setText("HIGH: " + highScore);
            prefs.putInt("HIGH_SCORE", highScore);
        }
    }

    private void triggerHyperspace() {
        player.setTranslateX(random.nextDouble() * 760 + 20);
        player.setTranslateY(random.nextDouble() * 560 + 20);
        velocityX = 0;
        velocityY = 0;
        invulnerableTime = 1.0;
    }

    private void wrapBounds(Shape shape, double padding) {
        if (shape.getTranslateX() < -padding) shape.setTranslateX(800 + padding);
        if (shape.getTranslateX() > 800 + padding) shape.setTranslateX(-padding);
        if (shape.getTranslateY() < -padding) shape.setTranslateY(600 + padding);
        if (shape.getTranslateY() > 600 + padding) shape.setTranslateY(-padding);
    }

    private boolean checkCollision(Shape shapeA, Shape shapeB) {
        Shape intersect = Shape.intersect(shapeA, shapeB);
        return intersect.getBoundsInLocal().getWidth() > 0;
    }

    private void createExplosion(double x, double y, int count) {
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double speed = 40 + random.nextDouble() * 120;
            Particle p = new Particle(x, y, Math.cos(angle) * speed, Math.sin(angle) * speed, Color.WHITE);
            particles.add(p);
            pane.getChildren().add(p.shape);
        }
    }

    private void respawnPlayer() {
        player.setTranslateX(400);
        player.setTranslateY(300);
        velocityX = 0;
        velocityY = 0;
        invulnerableTime = INVULNERABILITY_DURATION;
    }

    private void spawnInitialAsteroids(int count) {
        for (int i = 0; i < count; i++) {
            double x = random.nextBoolean() ? random.nextDouble() * 200 : 600 + random.nextDouble() * 200;
            double y = random.nextBoolean() ? random.nextDouble() * 150 : 450 + random.nextDouble() * 150;
            Asteroid ast = new Asteroid(x, y, AsteroidSize.LARGE);
            asteroids.add(ast);
            pane.getChildren().add(ast.shape);
        }
    }

    private void resetFullGame() {
        for (Asteroid ast : asteroids) pane.getChildren().remove(ast.shape);
        for (Laser laser : lasers) pane.getChildren().remove(laser.shape);
        for (Laser laser : enemyLasers) pane.getChildren().remove(laser.shape);
        for (Particle particle : particles) pane.getChildren().remove(particle.shape);
        if (saucer != null) pane.getChildren().remove(saucer.shape);

        asteroids.clear();
        lasers.clear();
        enemyLasers.clear();
        particles.clear();
        saucer = null;

        score = 0;
        lives = 3;
        nextExtraLifeScore = 10000;
        velocityX = 0;
        velocityY = 0;
        rotationAngle = 0;

        respawnPlayer();

        scoreText.setText("SCORE: 0");
        livesText.setText("LIVES: 3");
        gameOverText.setVisible(false);
        player.setVisible(true);

        spawnInitialAsteroids(4);
        isGameOver = false;
    }

    private void initSounds() {
        laserPCM = generateLaserPCM();
        explosionPCM = generateExplosionPCM();
        hitPCM = generateHitPCM();
        gameOverPCM = generateGameOverPCM();
    }

    private void playSound(byte[] pcmData) {
        if (pcmData == null) return;
        new Thread(() -> {
            try {
                AudioFormat format = new AudioFormat(22050, 8, 1, false, false);
                SourceDataLine line = AudioSystem.getSourceDataLine(format);
                line.open(format, pcmData.length);
                line.start();
                line.write(pcmData, 0, pcmData.length);
                line.drain();
                line.close();
            } catch (Exception ignored) {}
        }).start();
    }

    private byte[] generateLaserPCM() {
        int sampleRate = 22050;
        double duration = 0.12;
        int samples = (int) (sampleRate * duration);
        byte[] pcm = new byte[samples];
        for (int i = 0; i < samples; i++) {
            double t = (double) i / sampleRate;
            double freq = 900 - (t / duration) * 700;
            pcm[i] = (byte) (Math.sin(2 * Math.PI * freq * t) * 127 * (1.0 - t / duration));
        }
        return pcm;
    }

    private byte[] generateExplosionPCM() {
        int sampleRate = 22050;
        double duration = 0.35;
        int samples = (int) (sampleRate * duration);
        byte[] pcm = new byte[samples];
        for (int i = 0; i < samples; i++) {
            double t = (double) i / sampleRate;
            double noise = (random.nextDouble() * 2 - 1);
            pcm[i] = (byte) (noise * 127 * (1.0 - t / duration));
        }
        return pcm;
    }

    private byte[] generateHitPCM() {
        int sampleRate = 22050;
        double duration = 0.4;
        int samples = (int) (sampleRate * duration);
        byte[] pcm = new byte[samples];
        for (int i = 0; i < samples; i++) {
            double t = (double) i / sampleRate;
            double freq = 180 - (t / duration) * 120;
            pcm[i] = (byte) (Math.sin(2 * Math.PI * freq * t) * 127 * (1.0 - t / duration));
        }
        return pcm;
    }

    private byte[] generateGameOverPCM() {
        int sampleRate = 22050;
        double duration = 0.8;
        int samples = (int) (sampleRate * duration);
        byte[] pcm = new byte[samples];
        for (int i = 0; i < samples; i++) {
            double t = (double) i / sampleRate;
            double freq = 300 - Math.floor(t * 5) * 40;
            pcm[i] = (byte) (Math.sin(2 * Math.PI * freq * t) * 127 * (1.0 - t / duration));
        }
        return pcm;
    }
}

enum AsteroidSize {
    LARGE(35, 20),
    MEDIUM(20, 50),
    SMALL(10, 100);

    final double radius;
    final int points;

    AsteroidSize(double radius, int points) {
        this.radius = radius;
        this.points = points;
    }
}

class Particle {
    Circle shape;
    double velocityX;
    double velocityY;
    double life = 1.0;

    public Particle(double x, double y, double vx, double vy, Color color) {
        this.shape = new Circle(1 + Math.random() * 1.5, color);
        this.shape.setTranslateX(x);
        this.shape.setTranslateY(y);
        this.velocityX = vx;
        this.velocityY = vy;
    }
}

class Asteroid {
    Polygon shape;
    double velocityX;
    double velocityY;
    double rotationSpeed;
    AsteroidSize size;

    public Asteroid(double x, double y, AsteroidSize size) {
        this.size = size;
        this.shape = new Polygon();
        int points = 8 + (int) (Math.random() * 5);

        for (int i = 0; i < points; i++) {
            double angle = (i * 2 * Math.PI) / points;
            double currentRadius = size.radius * (0.75 + Math.random() * 0.45);
            double px = Math.cos(angle) * currentRadius;
            double py = Math.sin(angle) * currentRadius;
            this.shape.getPoints().addAll(px, py);
        }
        this.shape.setFill(Color.BLACK);
        this.shape.setStroke(Color.WHITE);
        this.shape.setStrokeWidth(2);
        this.shape.setTranslateX(x);
        this.shape.setTranslateY(y);

        double moveAngle = Math.random() * 2 * Math.PI;
        double speedMult = (size == AsteroidSize.SMALL) ? 1.6 : (size == AsteroidSize.MEDIUM ? 1.2 : 1.0);
        double speed = (40 + Math.random() * 50) * speedMult;

        this.velocityX = Math.cos(moveAngle) * speed;
        this.velocityY = Math.sin(moveAngle) * speed;
        this.rotationSpeed = (Math.random() - 0.5) * 80;
    }
}

class Saucer {
    Polygon shape;
    double velocityX;
    double velocityY;
    double shootTimer = 1.5;

    public Saucer() {
        this.shape = new Polygon(
            -15.0, 0.0,
            -6.0, -6.0,
            6.0, -6.0,
            15.0, 0.0,
            6.0, 6.0,
            -6.0, 6.0,
            -15.0, 0.0,
            -6.0, -3.0,
            6.0, -3.0
        );
        this.shape.setFill(Color.BLACK);
        this.shape.setStroke(Color.RED);
        this.shape.setStrokeWidth(2);

        boolean fromLeft = Math.random() < 0.5;
        this.shape.setTranslateX(fromLeft ? -20 : 820);
        this.shape.setTranslateY(100 + Math.random() * 400);

        this.velocityX = (fromLeft ? 1 : -1) * (100 + Math.random() * 40);
        this.velocityY = (Math.random() - 0.5) * 40;
    }

    public void update(double dt, double playerX, double playerY) {
        this.shape.setTranslateX(this.shape.getTranslateX() + velocityX * dt);
        this.shape.setTranslateY(this.shape.getTranslateY() + velocityY * dt);
    }
}

class Laser {
    Line shape;
    double velocityX;
    double velocityY;
    double lifeTime = 1.1;

    public Laser(double x, double y, double rotationAngle, Color color) {
        this.shape = new Line(0, 0, 8, 0);
        this.shape.setStroke(color);
        this.shape.setStrokeWidth(2);
        this.shape.setTranslateX(x);
        this.shape.setTranslateY(y);
        this.shape.setRotate(rotationAngle);

        double radians = Math.toRadians(rotationAngle);
        double speed = 650;
        this.velocityX = Math.cos(radians) * speed;
        this.velocityY = Math.sin(radians) * speed;
    }
}