package physics;

import model.Spacecraft;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class OrbitalSimulation {
    private static final double MU = KeplerOrbit.MU_EARTH_KM3_S2;
    private static final double G0 = 9.80665;
    private static final double MAX_STEP_SECONDS = 1.0;

    private final Spacecraft spacecraft;
    private double xKm, yKm, vxKmS, vyKmS;
    private double elapsedSeconds;
    private boolean engineEnabled;
    private boolean prograde = true;
    private double thrustFraction = 1.0;
    private final List<Point2D.Double> trail = new ArrayList<>();

    public OrbitalSimulation(Spacecraft spacecraft, KeplerOrbit initialOrbit) {
        this.spacecraft = spacecraft;
        double rp = initialOrbit.getPerigeeRadiusKm();
        double a = initialOrbit.getSemiMajorAxisKm();
        xKm = rp;
        yKm = 0.0;
        vxKmS = 0.0;
        vyKmS = Math.sqrt(MU * (2.0 / rp - 1.0 / a));
        trail.add(new Point2D.Double(xKm, yKm));
    }

    public void update(double elapsedSimulationSeconds) {
        if (!(elapsedSimulationSeconds > 0) || !Double.isFinite(elapsedSimulationSeconds)) return;
        int steps = Math.max(1, (int)Math.ceil(elapsedSimulationSeconds / MAX_STEP_SECONDS));
        double dt = elapsedSimulationSeconds / steps;
        for (int i = 0; i < steps; i++) step(dt);
        elapsedSeconds += elapsedSimulationSeconds;
    }

    private void step(double dt) {
        boolean burning = engineEnabled && spacecraft.getFuelMassKg() > 0.0
                && thrustFraction > 0.0 && spacecraft.getThrustN() > 0.0;
        double thrust = burning ? spacecraft.getThrustN() * thrustFraction : 0.0;
        double mdot = burning ? thrust / (spacecraft.getSpecificImpulseSeconds() * G0) : 0.0;
        double fuelBefore = spacecraft.getFuelMassKg();
        if (mdot > 0.0) dt = Math.min(dt, fuelBefore / mdot);
        if (dt <= 0.0) return;

        double[] s = {xKm, yKm, vxKmS, vyKmS, spacecraft.getTotalMassKg()};
        double[] k1 = derivative(s, thrust, mdot);
        double[] k2 = derivative(add(s, k1, dt * 0.5), thrust, mdot);
        double[] k3 = derivative(add(s, k2, dt * 0.5), thrust, mdot);
        double[] k4 = derivative(add(s, k3, dt), thrust, mdot);
        for (int j = 0; j < s.length; j++) {
            s[j] += dt * (k1[j] + 2*k2[j] + 2*k3[j] + k4[j]) / 6.0;
        }
        xKm = s[0]; yKm = s[1]; vxKmS = s[2]; vyKmS = s[3];
        if (mdot > 0.0) spacecraft.consumeFuel(mdot * dt);
        if (trail.isEmpty() || trail.get(trail.size()-1).distance(xKm, yKm) > 5.0) {
            trail.add(new Point2D.Double(xKm, yKm));
            if (trail.size() > 12000) trail.remove(0);
        }
    }

    private double[] derivative(double[] s, double thrustN, double mdot) {
        double r2 = s[0]*s[0] + s[1]*s[1];
        double r = Math.sqrt(r2);
        double gravityFactor = -MU / (r2 * r);
        double ax = gravityFactor * s[0];
        double ay = gravityFactor * s[1];
        if (thrustN > 0.0 && s[4] > 0.0) {
            double speed = Math.hypot(s[2], s[3]);
            if (speed > 0.0) {
                double direction = prograde ? 1.0 : -1.0;
                double accelKmS2 = thrustN / s[4] / 1000.0;
                ax += direction * accelKmS2 * s[2] / speed;
                ay += direction * accelKmS2 * s[3] / speed;
            }
        }
        return new double[]{s[2], s[3], ax, ay, -mdot};
    }

    private double[] add(double[] a, double[] b, double factor) {
        double[] result = new double[a.length];
        for (int i=0;i<a.length;i++) result[i] = a[i] + b[i]*factor;
        return result;
    }

    public List<Point2D.Double> getTrail() { return Collections.unmodifiableList(trail); }
    public Point2D.Double getPosition() { return new Point2D.Double(xKm, yKm); }
    public double getXKm() { return xKm; }
    public double getYKm() { return yKm; }
    public double getVxKmS() { return vxKmS; }
    public double getVyKmS() { return vyKmS; }
    public double getSpeedKmS() { return Math.hypot(vxKmS, vyKmS); }
    public double getElapsedSeconds() { return elapsedSeconds; }
    public double getRemainingFuelKg() { return spacecraft.getFuelMassKg(); }
    public double getCurrentMassKg() { return spacecraft.getTotalMassKg(); }
    public boolean isEngineEnabled() { return engineEnabled; }
    public void setEngineEnabled(boolean enabled) { engineEnabled = enabled && spacecraft.getFuelMassKg() > 0.0; }
    public boolean isPrograde() { return prograde; }
    public void setPrograde(boolean prograde) { this.prograde = prograde; }
    public double getThrustFraction() { return thrustFraction; }
    public void setThrustFraction(double fraction) { thrustFraction = Math.max(0.0, Math.min(1.0, fraction)); }
    public double getActualThrustN() { return engineEnabled ? spacecraft.getThrustN()*thrustFraction : 0.0; }
    public double getSpecificImpulseSeconds() { return spacecraft.getSpecificImpulseSeconds(); }
    public double getInitialThrustN() { return spacecraft.getThrustN(); }
    public double getDryMassKg() { return spacecraft.getDryMassKg(); }
    public String getSpacecraftName() { return spacecraft.getName(); }
}
