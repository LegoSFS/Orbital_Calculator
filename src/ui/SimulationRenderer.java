package ui;

import physics.KeplerOrbit;
import physics.OrbitalSimulation;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.List;
import java.util.Locale;

public class SimulationRenderer {
    private static final double MU = KeplerOrbit.MU_EARTH_KM3_S2;
    private final KeplerOrbit initialOrbit;
    private final OrbitalSimulation simulation;

    public SimulationRenderer(KeplerOrbit initialOrbit, OrbitalSimulation simulation) {
        this.initialOrbit = initialOrbit;
        this.simulation = simulation;
    }

    public void draw(Graphics2D g, int width, int height) {
        int playWidth = Math.min(width - 300, 980);
        drawStars(g, playWidth, height);

        OrbitGeometry orbit = calculateCurrentOrbit();
        double maxRadius = orbit != null ? orbit.apoapsisRadiusKm : initialOrbit.getApogeeRadiusKm();
        maxRadius = Math.max(maxRadius, Math.hypot(simulation.getXKm(), simulation.getYKm()));
        for (Point2D.Double point : simulation.getTrail()) {
            maxRadius = Math.max(maxRadius, Math.hypot(point.x, point.y));
        }
        maxRadius = Math.max(maxRadius, KeplerOrbit.EARTH_RADIUS_KM * 1.15);
        double scale = Math.min((playWidth - 90.0) / (2.0 * maxRadius * 1.12),
                (height - 90.0) / (2.0 * maxRadius * 1.12));
        double cx = playWidth * 0.50;
        double cy = height * 0.52;

        if (orbit != null) {
            Path2D orbitPath = new Path2D.Double();
            for (int i = 0; i <= 600; i++) {
                double E = 2.0 * Math.PI * i / 600.0;
                double px = orbit.semiMajorAxisKm * (Math.cos(E) - orbit.eccentricity);
                double py = orbit.semiMinorAxisKm * Math.sin(E);
                double rx = px * Math.cos(orbit.argumentOfPeriapsis)
                        - py * Math.sin(orbit.argumentOfPeriapsis);
                double ry = px * Math.sin(orbit.argumentOfPeriapsis)
                        + py * Math.cos(orbit.argumentOfPeriapsis);
                double sx = cx + rx * scale;
                double sy = cy - ry * scale;
                if (i == 0) orbitPath.moveTo(sx, sy); else orbitPath.lineTo(sx, sy);
            }
            orbitPath.closePath();
            g.setColor(new Color(45, 115, 245));
            g.setStroke(new BasicStroke(2.0f));
            g.draw(orbitPath);
        }

        List<Point2D.Double> trail = simulation.getTrail();
        if (trail.size() > 1) {
            Path2D path = new Path2D.Double();
            for (int i = 0; i < trail.size(); i++) {
                Point2D.Double p = trail.get(i);
                double sx = cx + p.x * scale;
                double sy = cy - p.y * scale;
                if (i == 0) path.moveTo(sx, sy); else path.lineTo(sx, sy);
            }
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2.0f));
            g.draw(path);
        }

        double earthR = KeplerOrbit.EARTH_RADIUS_KM * scale;
        g.setColor(new Color(45, 145, 220));
        g.fillOval((int) (cx - earthR), (int) (cy - earthR), (int) (2 * earthR), (int) (2 * earthR));

        double sx = cx + simulation.getXKm() * scale;
        double sy = cy - simulation.getYKm() * scale;
        g.setColor(new Color(255, 145, 35));
        g.fillOval((int) sx - 6, (int) sy - 6, 12, 12);

        drawInfo(g, simulation, orbit);
    }
    private OrbitGeometry calculateCurrentOrbit() {
        double x = simulation.getXKm();
        double y = simulation.getYKm();
        double vx = simulation.getVxKmS();
        double vy = simulation.getVyKmS();
        double r = Math.hypot(x, y);
        double v2 = vx * vx + vy * vy;
        if (!(r > KeplerOrbit.EARTH_RADIUS_KM) || !Double.isFinite(r)) return null;

        double specificEnergy = 0.5 * v2 - MU / r;

        if (!(specificEnergy < 0.0) || !Double.isFinite(specificEnergy)) return null;

        double a = -MU / (2.0 * specificEnergy);
        double rv = x * vx + y * vy;
        double ex = ((v2 - MU / r) * x - rv * vx) / MU;
        double ey = ((v2 - MU / r) * y - rv * vy) / MU;
        double e = Math.hypot(ex, ey);
        if (!(a > 0.0) || !Double.isFinite(a) || e >= 1.0) return null;

        double b = a * Math.sqrt(Math.max(0.0, 1.0 - e * e));
        double omega = e > 1.0e-8 ? Math.atan2(ey, ex) : 0.0;
        return new OrbitGeometry(a, b, e, omega, a * (1.0 + e));
    }

    private void drawStars(Graphics2D g, int width, int height) {
        g.setColor(new Color(210, 220, 235));
        for (int i = 0; i < 100; i++) {
            int x = (i * 97 + 31) % Math.max(1, width);
            int y = (i * 193 + 17) % Math.max(1, height);
            g.fillRect(x, y, (i % 4 == 0) ? 2 : 1, (i % 4 == 0) ? 2 : 1);
        }
    }

    private void drawInfo(Graphics2D g, OrbitalSimulation sim, OrbitGeometry orbit) {
        g.setFont(new Font("Arial", Font.PLAIN, 14));
        g.setColor(Color.WHITE);
        int x = 22, y = 28;
        g.drawString("КА: " + sim.getSpacecraftName(), x, y); y += 21;
        g.drawString(String.format(Locale.US, "Масса: %.1f кг", sim.getCurrentMassKg()), x, y); y += 21;
        g.drawString(String.format(Locale.US, "Топливо: %.2f кг", sim.getRemainingFuelKg()), x, y); y += 21;
        g.drawString(String.format(Locale.US, "Скорость: %.3f км/с", sim.getSpeedKmS()), x, y); y += 21;
        g.drawString(String.format(Locale.US, "Время: %.1f с", sim.getElapsedSeconds()), x, y); y += 21;
        g.drawString(sim.isEngineEnabled() ? "Двигатель: ВКЛ" : "Двигатель: ВЫКЛ", x, y); y += 21;
        if (orbit == null) {
            g.drawString("гипербола!", x, y);
        } else {
            g.drawString(String.format(Locale.US, "Большая полуось: %.0f км", orbit.semiMajorAxisKm), x, y);
        }
    }

    private static class OrbitGeometry {
        final double semiMajorAxisKm;
        final double semiMinorAxisKm;
        final double eccentricity;
        final double argumentOfPeriapsis;
        final double apoapsisRadiusKm;

        OrbitGeometry(double a, double b, double e, double omega, double apoapsisRadiusKm) {
            this.semiMajorAxisKm = a;
            this.semiMinorAxisKm = b;
            this.eccentricity = e;
            this.argumentOfPeriapsis = omega;
            this.apoapsisRadiusKm = apoapsisRadiusKm;
        }
    }
}
