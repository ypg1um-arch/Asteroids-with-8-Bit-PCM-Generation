# Asteroids - Classic Arcade 🚀☄️

A faithful, retro vector-style recreation of the classic 1979 arcade game **Asteroids**, built entirely in Java using **JavaFX** and procedural **Java Sound (`javax.sound.sampled`)** audio synthesis.

---

## 📸 Screenshots

> **Note:** Place your screenshot files (`image_74ba81.png`, `image_74bb22.png`, and `image_74bb5c.png`) in the root directory of your repository (or update the paths below) so GitHub renders them automatically.

### 1. Classic Vector Gameplay & Starfield
![Start Screen](image_74ba81.png)
*Clean retro vector ship, procedurally generated polygon asteroids, 80-star background, and persistent high score HUD.*

### 2. Thruster Physics & Hostile Flying Saucers
![Gameplay Action](image_74bb22.png)
*Dynamic orange thruster exhaust particles and an incoming red enemy saucer firing aimed lasers.*

### 3. Game Over & Instant Restart
![Game Over](image_74bb5c.png)
*Retro arcade Game Over screen with instant restart functionality (`R`).*

---

## ✨ Features

* **Classic Vector Graphics:** Crisp, minimalist black-and-white polygon graphics with a dynamically generated 80-star twinkling background.
* **Inertia & Screen-Wrapping Physics:** Realistic space momentum, rotational thrust, drag/friction, and seamless screen-edge wrapping for both the player and asteroids.
* **Multi-Stage Asteroids:** Procedurally generated jagged polygons that split into smaller, faster fragments when shot:
  * **Large Asteroid:** `20 pts` (splits into 2 Medium)
  * **Medium Asteroid:** `50 pts` (splits into 2 Small)
  * **Small Asteroid:** `100 pts`
* **Hostile Flying Saucers:** Red enemy UFOs periodically warp onto the screen, firing aimed red lasers at your ship (`200 pts` when destroyed).
* **Hyperspace Jump:** Emergency teleportation mechanic (`E` key) that warps your ship to a random location with brief invulnerability.
* **Particle Effects:** Dynamic orange thruster exhaust trails and white explosion debris bursts.
* **Procedural Retro Audio:** 100% code-generated 8-bit PCM sound effects (lasers, explosions, hull hits, and game over jingles) synthesized in real-time with **zero external audio files required**.
* **Persistent High Score & Extra Lives:** Automatically saves your all-time high score locally via `java.util.prefs.Preferences` and awards an extra life every `10,000` points.

---

## 🎮 Controls

| Key | Action |
| :--- | :--- |
| **`W`** or **`UP Arrow`** | Fire Main Thrusters |
| **`A`** or **`LEFT Arrow`** | Rotate Ship Counter-Clockwise |
| **`D`** or **`RIGHT Arrow`** | Rotate Ship Clockwise |
| **`SPACE`** | Fire Laser Cannon |
| **`E`** | Hyperspace Jump (Random Teleport) |
| **`R`** | Restart Game (on Game Over screen) |

---

## 🛠️ Prerequisites & Installation

### Requirements
* **Java Development Kit (JDK):** Java 11 or higher (tested with Java 17/21).
* **JavaFX SDK:** Required since JavaFX is decoupled from the standard JDK in modern Java versions.

### Project Structure
```text
project-root/
├── Asteroids/
│   └── Main.java
├── image_74ba81.png
├── image_74bb22.png
├── image_74bb5c.png
└── README.md
```

### Running the Game

1. **Compile the code** (replace `/path/to/javafx-sdk/lib` with your local JavaFX SDK `lib` directory):
   ```bash
   javac --module-path /path/to/javafx-sdk/lib --add-modules javafx.controls Asteroids/Main.java
   ```

2. **Run the application:**
   ```bash
   java --module-path /path/to/javafx-sdk/lib --add-modules javafx.controls Asteroids.Main
   ```

---

## 🧩 Code Architecture

Everything is cleanly self-contained within `Main.java` for easy compilation and portability:
* **`Main`:** Manages the JavaFX `AnimationTimer` game loop, HUD (`SCORE`, `HIGH`, `LIVES`), collision detection (`Shape.intersect`), input handling, and procedural PCM audio generation.
* **`Asteroid` & `AsteroidSize`:** Handles randomized polygon vertex generation, velocity scaling, and point values.
* **`Saucer`:** Controls enemy UFO spawning, movement trajectories, and player-targeted firing logic.
* **`Laser` & `Particle`:** Lightweight entities managing projectile lifespans, thruster exhaust, and explosion debris.