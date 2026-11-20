# Star System Simulator

[Run in your browser](https://pubino.github.io/starsystem-sim/).

The browser uses Pyodide and NumPy to run the original Sun–Jupiter–Saturn model with
massless dust. It preserves the initial half kick, then a drift and full kick per
step. Collisions hide particles while their trajectories continue. The browser
starts with 10,000 bodies and allows up to 20,000. Reset uses a fixed Java-compatible seed.


Part of [Prof. Robert Vanderbei's Java Applications](https://pubino.github.io/vanderbei-apps#starsystem-sim).

A Java-based N-body gravitational simulator by Prof. Robert Vanderbei (Princeton University) with the Sun, Jupiter, Saturn, and a dust ring. Features adjustable mass and velocity ratios, zoom controls, and trail visualization.

## Overview

This simulation models a star system with:
- A central star (Sun-like)
- Jupiter and Saturn as major gravitating bodies
- Thousands of dust particles in orbit
- Rainbow-colored particles based on orbital position
- Adjustable mass and velocity ratios for exploring dynamics

## Running the Application

### Prerequisites

- Java 11 or later (tested with Java 25)

### Quick Start

From the `starsystem-sim` directory:

```bash
# Build and run
make run

# Or build the macOS app and double-click it
make app
open dist/StarSystemSimulator.app
```

### Usage

1. Adjust parameters:
   - **n**: Number of dust particles (default: 10000)
   - **m/M**: Mass ratio for Jupiter
   - **v/V**: Velocity ratio for particles
   - **FrameRotationRate**: Rotate the reference frame
   - **dt**: Time step for numerical integration
   - **warp**: Speed multiplier (frames computed per display update)

2. Click **Start** to begin the animation
3. Use **Pause/Play** to control the simulation
4. Use **+/-** buttons to zoom in/out
5. Toggle **Show/Hide Trails** to see particle paths
6. Toggle **Show/Hide Dust** to focus on major bodies

### Numerical Integrators

- **Midpoint (Leapfrog)**: Symplectic integrator (default)
- **RungeKutta4**: Classic 4th-order Runge-Kutta

## Development

### Project Structure

```
starsystem-sim/
├── astro/galaxy/
│   ├── StarSystem.java       # Main application (JApplet-based GUI)
│   ├── StarSystemCanvas.java # Animation canvas and physics engine
│   ├── Body3d.java           # 3D celestial body class
│   └── Data3d.java           # Initial conditions for simulation
├── myutil/
│   ├── AppletFrame.java      # Frame wrapper for running applets standalone
│   ├── GL.java               # Graphics library for 2D drawing
│   ├── SL.java               # String/number parsing utilities
│   └── Format.java           # Number formatting utilities
├── scripts/
│   ├── build.sh              # Build JAR file
│   ├── create-app-bundle.sh  # Create macOS .app bundle
│   ├── setup-notarization.sh # Setup Apple credentials
│   └── sign-and-notarize.sh  # Sign and notarize for distribution
├── Makefile                  # Build automation
├── README.md
└── .gitignore
```

### Building with Make

```bash
make           # Build JAR file
make app       # Build macOS app bundle
make run       # Build and run
make clean     # Clean build artifacts
make distclean # Clean everything
```

## Scientific Background

The simulation uses:
- **Leapfrog integration**: A symplectic integrator that conserves energy well over long time periods
- **N-body gravitational dynamics**: Each particle feels the gravitational pull of the major bodies
- **Rainbow coloring**: Particles are colored based on their initial angular position to visualize mixing

## History

This simulator was originally written as a Java Applet for web browsers. It has been updated to run as a standalone desktop application.


## Browser development

Preview the app locally using Docker or Python 3.13 with uv.

```sh
docker-compose up --build preview
uv sync --locked
uv run python scripts/build_site.py
uv run python -m http.server 8000 --bind 127.0.0.1 --directory build/site
```

Run the same Java parity, Chromium, lint, and type checks used in CI.

```sh
docker-compose run --build --rm -T js-check
docker-compose run --build --rm -T test
```
