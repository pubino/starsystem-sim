package astro.galaxy;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.event.ActionEvent;
import java.lang.reflect.Field;
import java.util.Random;
import javax.swing.SwingUtilities;

/** Samples the original initialization, drift, force, kick, and collision mask. */
public final class StarSystemReference extends StarSystemCanvas {
    @Override public void paint(Graphics graphics) {}

    public static void main(String[] args) throws ReflectiveOperationException, InterruptedException {
        Field field = Class.forName("java.lang.Math$RandomNumberGeneratorHolder")
            .getDeclaredField("randomNumberGenerator");
        field.setAccessible(true);
        Random random = (Random) field.get(null);
        SwingUtilities.invokeAndWait(() -> runCases(random));
    }

    private static void runCases(Random random) {
        double[][] cases = {
            {17, 1, 1, 0.01, 0},
            {10000, 1, 1, 0.01, 0},
            {21, 0.5, -0.7, 0.002, 0.4},
            {8, 1, 1, 0.000001, 0},
        };
        for (int sample = 0; sample < cases.length; sample++) {
            double[] inputs = cases[sample];
            random.setSeed(524);
            StarSystem app = new StarSystem();
            app.init();
            StarSystemReference model = new StarSystemReference();
            app.ssc = model;
            app.N.setText("" + (int) inputs[0]);
            app.MASSRATIO.setText("" + inputs[1]);
            app.VELRATIO.setText("" + inputs[2]);
            app.DT.setText("" + inputs[3]);
            app.ROTRATE.setText("" + inputs[4]);
            app.actionPerformed(new ActionEvent(app.START, ActionEvent.ACTION_PERFORMED, "Start"));
            model.timer.stop();
            if (sample == 3) {
                Body3d dust = model.p[3];
                dust.x = 0.002;
                dust.y = dust.z = dust.vx = dust.vz = 0;
                dust.vy = 0.1;
            }
            int previous = 0;
            for (int step : new int[]{0, 1, 12, 80}) {
                if (step > previous) {
                    model.warp = step - previous;
                    model.actionPerformed(null);
                }
                for (int i = 0; i < model.n; i++) {
                    if (model.n > 100 && i > 3 && i != model.n / 3
                        && i != model.n / 2 && i != model.n - 1) continue;
                    Body3d body = model.p[i];
                    System.out.println("BODY," + sample + "," + step + "," + i + ","
                        + body.x + "," + body.y + "," + body.z + ","
                        + body.vx + "," + body.vy + "," + body.vz + ","
                        + body.ax + "," + body.ay + "," + body.az + ","
                        + model.t + "," + model.theta + "," + (body.col == Color.black));
                }
                previous = step;
            }
        }
    }
}
