# ⚡ Signal Hack

**Signal Hack** is a lightweight, turn-based tactical deduction web game inspired by *Into the Breach* and *Minesweeper*. Navigate a reactive 6x6 security grid, deduce hidden firewalls using proximity signals, and outmaneuver telegraphed AI Sentries to breach the Core.

## 🎮 Core Mechanics

* **Turn-Based Infiltration:** Move orthogonally across a 6x6 network grid from the entry node to the Core using keyboard (`WASD` / `Arrow Keys`) or mouse/touch controls.
* **Telegraphed AI Sentries:** Enemy Sentries broadcast their next movement or laser scan vector a full turn in advance—allowing you to plan ahead and bait attacks.
* **Proximity Deduction:** Safe tiles reveal numeric clues indicating how many hidden Firewalls are orthogonally adjacent, blending spatial deduction with tactical positioning.
* **Overclock Abilities:**
  * **EMP Freeze:** Stun a target Sentry for one turn to cancel its telegraphed strike.
  * **Phase Shift:** Leap 2 tiles orthogonally, bypassing walls, Firewalls, and active threat zones.
* **Procedural Progression:** Every breached Core advances the security level with denser grids, smarter hazards, and guaranteed solvable path generation.
* **Zero-Dependency Audio:** Synthesized sci-fi sound effects powered natively by the Web Audio API.

## 🛠️ Tech Stack

* **Frontend:** React + TypeScript
* **Styling:** Tailwind CSS
* **Audio:** Native Web Audio API
* **Prototyping:** Built with Google AI Studio

## 🚀 Getting Started

1. **Clone the repository:**
   ```bash
   git clone https://github.com
   cd signal-hack
   ```

2. **Install dependencies:**
   ```bash
   npm install
   ```

3. **Run the development server:**
   ```bash
   npm run dev
   ```

## 📄 License

MIT License — feel free to fork, modify, and build upon it.
