"""The three-source StarPlanetDust model and staggered leapfrog integrator."""

import json
from math import cos, isfinite, sin, sqrt, tau
from typing import cast

import numpy as np
from numpy.typing import NDArray

G = 1.177e-4
RADII = (0.0046, 0.0004758, 0.0004027)
FloatArray = NDArray[np.float64]
Mask = NDArray[np.bool_]


class JavaRandom:
    """java.util.Random's 48-bit generator for repeatable desktop samples."""

    def __init__(self, seed: int) -> None:
        self.state = seed ^ 0x5DEECE66D

    def _bits(self, count: int) -> int:
        self.state = (self.state * 0x5DEECE66D + 11) & ((1 << 48) - 1)
        return self.state >> (48 - count)

    def random(self) -> float:
        return ((self._bits(26) << 27) + self._bits(27)) / (1 << 53)


class Simulation:
    acceleration: FloatArray
    positions: FloatArray
    velocities: FloatArray

    def __init__(
        self,
        count: int,
        mass_ratio: float,
        velocity_ratio: float,
        dt: float,
        rotation: float,
    ) -> None:
        self.masses = (333000.0, 318 * mass_ratio, 95.2)
        self.positions = np.zeros((count, 3), dtype=np.float64)
        self.velocities = np.zeros_like(self.positions)
        self.hidden = np.zeros(count, dtype=np.bool_)
        self.dt = dt
        self.rotation = rotation
        self.elapsed = self.angle = 0.0
        self.steps = 0

        for i, radius, speed in ((1, 5.203, 2.76), (2, 9.539, 2.05)):
            angle = (i / count) * 2 * np.pi
            self.positions[i, :2] = radius * cos(angle), radius * sin(angle)
            self.velocities[i, :2] = -speed * sin(angle), speed * cos(angle)
        for axis in range(3):
            self.velocities[0, axis] = (
                -(
                    self.masses[1] * self.velocities[1, axis]
                    + self.masses[2] * self.velocities[2, axis]
                )
                / self.masses[0]
            )

        rng = JavaRandom(524)
        radius = 5.203 * (1 + (0 - 10) / 20)
        speed = 2.76 * (velocity_ratio / sqrt(radius / 5.203))
        for sample in range(count - 3):
            angle = tau * sample / count
            x, y = cos(angle), sin(angle)
            self.positions[sample + 3] = radius * x, radius * y, 0.0001 * rng.random()
            self.velocities[sample + 3, :2] = -speed * y, speed * x

        self.acceleration, collision = self._forces(self.positions)
        self.hidden |= collision
        self.velocities += self.acceleration * dt / 2

    def _forces(self, positions: FloatArray) -> tuple[FloatArray, Mask]:
        acceleration = np.zeros_like(positions)
        collision = np.zeros(len(positions), dtype=np.bool_)
        for index, (mass, radius) in enumerate(zip(self.masses, RADII, strict=True)):
            delta = positions - positions[index]
            x, y, z = delta.T
            distance = np.sqrt(x * x + y * y + z * z)
            distance[index] = np.inf
            collision |= distance < radius
            denominator = distance * distance * distance
            acceleration -= G * mass * delta / denominator[:, None]
        return acceleration, collision

    def advance(self, steps: int) -> None:
        if type(steps) is not int or not 1 <= steps <= 64:
            raise ValueError("Use 1 to 64 steps per rendered frame.")
        try:
            with np.errstate(divide="raise", invalid="raise", over="raise"):
                for _ in range(steps):
                    positions = self.positions + self.velocities * self.dt
                    acceleration, collision = self._forces(positions)
                    velocities = self.velocities + acceleration * self.dt
                    self.positions, self.velocities = positions, velocities
                    self.acceleration = acceleration
                    # Collision turns the body black. Its trajectory continues.
                    self.hidden |= collision
                    self.steps += 1
                    self.elapsed += self.dt
                    self.angle += self.dt * self.rotation
        except FloatingPointError as error:
            raise ValueError(
                "The orbit reached a singularity or exceeded the numerical range."
            ) from error

    def frame(self) -> tuple[int, float, float, int, bytes, bytes]:
        return (
            self.steps,
            self.elapsed,
            self.angle,
            len(self.hidden) - 3 - int(np.count_nonzero(self.hidden[3:])),
            self.positions[:, :2].astype("<f8", copy=False).tobytes(),
            self.hidden.tobytes(),
        )


def create(parameters: str) -> Simulation:
    values = json.loads(parameters, parse_int=float)
    if (
        not isinstance(values, list)
        or len(values) != 5
        or not all(type(value) is float and isfinite(value) for value in values)
    ):
        raise ValueError("Enter finite values for all parameters.")
    count, mass, velocity, dt, rotation = cast(list[float], values)
    if not count.is_integer() or not 3 <= count <= 20000:
        raise ValueError("Use 3 to 20,000 bodies.")
    if not 0 <= mass <= 1000 or not -100 <= velocity <= 100:
        raise ValueError(
            "Use a mass ratio from 0 to 1,000 and a speed ratio from −100 to 100."
        )
    if not 1e-7 <= dt <= 0.2 or not -1000 <= rotation <= 1000:
        raise ValueError(
            "Use a step of 0.0000001 to 0.2 years and a rotation rate within ±1,000."
        )
    return Simulation(int(count), mass, velocity, dt, rotation)
