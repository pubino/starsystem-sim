import json
import subprocess
import tempfile
import unittest
from pathlib import Path

import numpy as np

from web.simulation import create

ROOT = Path(__file__).resolve().parents[1]
CASES = [
    [17, 1, 1, 0.01, 0],
    [10000, 1, 1, 0.01, 0],
    [21, 0.5, -0.7, 0.002, 0.4],
    [8, 1, 1, 0.000001, 0],
]


class StarSystemTest(unittest.TestCase):
    def test_matches_java_states_and_hidden_particles(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            subprocess.run(
                [
                    "javac",
                    "--release",
                    "25",
                    "-d",
                    directory,
                    *sorted((ROOT / "astro/galaxy").glob("*.java")),
                    *sorted((ROOT / "myutil").glob("*.java")),
                    ROOT / "tests/StarSystemReference.java",
                ],
                check=True,
                timeout=30,
            )
            output = subprocess.check_output(
                [
                    "java",
                    "-Djava.awt.headless=true",
                    "--add-opens",
                    "java.base/java.lang=ALL-UNNAMED",
                    "-cp",
                    directory,
                    "astro.galaxy.StarSystemReference",
                ],
                text=True,
                timeout=30,
            )
        models = [create(json.dumps(case)) for case in CASES]
        models[3].positions[3] = (0.002, 0, 0)
        models[3].velocities[3] = (0, 0.1, 0)
        records = [line for line in output.splitlines() if line.startswith("BODY,")]
        self.assertEqual(len(records), 4 * (17 + 7 + 21 + 8))
        for line in records:
            _, case, step, body, *expected, masked = line.split(",")
            index, target = int(body), int(step)
            model = models[int(case)]
            with self.subTest(case=case, step=step, body=body):
                while model.steps < target:
                    model.advance(min(target - model.steps, 64))
                actual = (
                    *model.positions[index],
                    *model.velocities[index],
                    *model.acceleration[index],
                    model.elapsed,
                    model.angle,
                )
                np.testing.assert_allclose(
                    actual, [float(value) for value in expected], rtol=5e-10, atol=5e-10
                )
                self.assertEqual(bool(model.hidden[index]), masked == "true")
        self.assertTrue(models[3].hidden[3])

    def test_validates_settings_and_can_frame_default_body_count(self) -> None:
        for bad in ("[2,1,1,0.01,0]", "[3,-1,1,0.01,0]", "[3,1,NaN,0.01,0]"):
            with self.subTest(bad=bad), self.assertRaises(ValueError):
                create(bad)
        model = create("[10000,1,1,0.01,0]")
        step, time, angle, dust, positions, hidden = model.frame()
        self.assertEqual((step, time, angle, dust), (0, 0, 0, 9997))
        self.assertEqual((len(positions), len(hidden)), (160000, 10000))
