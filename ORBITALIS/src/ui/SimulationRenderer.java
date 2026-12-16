package ui;

import physics.KeplerOrbit;
import physics.OrbitalSimulation;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.List;

public class SimulationRenderer {
    private static final double MU = KeplerOrbit.MU_EARTH_KM3_S2;
    private static final double SOI_RADIUS_KM = 924_000.0;
    private final KeplerOrbit initialOrbit;
    private final OrbitalSimulation simulation;
    private double zoom = 1.0;

    public SimulationRenderer(KeplerOrbit initialOrbit, OrbitalSimulation simulation) {
        this.initialOrbit = initialOrbit;
        this.simulation = simulation;
    }

    public void zoomByWheel(int wheelRotation) {
        zoom = Math.max(0.001, Math.min(30.0, zoom * Math.pow(1.15, -wheelRotation)));
    }

    public void draw(Graphics2D g, int width, int height) {
        int playWidth = Math.min(width - 300, 980);
        drawStars(g, playWidth, height);

        OrbitGeometry orbit = calculateCurrentOrbit();
        double maxRadius = orbit != null
                ? (orbit.hyperbolic ? SOI_RADIUS_KM : orbit.apoapsisRadiusKm * 1.08)
                : Math.max(initialOrbit.getApogeeRadiusKm(), Math.hypot(simulation.getXKm(), simulation.getYKm()));
        maxRadius = Math.max(maxRadius, KeplerOrbit.EARTH_RADIUS_KM * 1.15);
        double baseScale = Math.min((playWidth - 90.0) / (2.0 * maxRadius * 1.12),
                (height - 90.0) / (2.0 * maxRadius * 1.12));
        double scale = baseScale * zoom;
        double cx = playWidth * 0.50;
        double cy = height * 0.52;

        if (orbit != null && (!orbit.hyperbolic || orbit.maxTrueAnomaly > 0.0)) {
            Path2D orbitPath = new Path2D.Double();
            int samples = 900;
            double start = orbit.hyperbolic ? -orbit.maxTrueAnomaly : 0.0;
            double end = orbit.hyperbolic ? orbit.maxTrueAnomaly : 2.0 * Math.PI;
            for (int i = 0; i <= samples; i++) {
                double nu = start + (end - start) * i / samples;
                double denominator = 1.0 + orbit.eccentricity * Math.cos(nu);
                if (denominator <= 0.0) continue;
                double radius = orbit.parameterKm / denominator;
                double px = radius * Math.cos(nu);
                double py = radius * Math.sin(nu);
                double rx = px * Math.cos(orbit.argumentOfPeriapsis)
                        - py * Math.sin(orbit.argumentOfPeriapsis);
                double ry = px * Math.sin(orbit.argumentOfPeriapsis)
                        + py * Math.cos(orbit.argumentOfPeriapsis);
                double sx = cx + rx * scale;
                double sy = cy - ry * scale;
                if (i == 0) orbitPath.moveTo(sx, sy); else orbitPath.lineTo(sx, sy);
            }
            if (!orbit.hyperbolic) orbitPath.closePath();
            g.setColor(new Color(55, 115, 245));
            g.setStroke(new BasicStroke(2.0f));
            g.draw(orbitPath);
        }

        List<Point2D.Double> trail = simulation.getTrail();
        Path2D trailPath = new Path2D.Double();
        boolean trailStarted = false;
        for (Point2D.Double point : trail) {
            if (Math.hypot(point.x, point.y) <= SOI_RADIUS_KM) {
                double sx = cx + point.x * scale;
                double sy = cy - point.y * scale;
                if (!trailStarted) { trailPath.moveTo(sx, sy); trailStarted = true; }
                else trailPath.lineTo(sx, sy);
            } else trailStarted = false;
        }
        if (trail.size() > 1) {
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2.0f));
            g.draw(trailPath);
        }

        double soiR = SOI_RADIUS_KM * scale;
        g.setColor(new Color(165, 165, 175, 190));
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND,
                10.0f, new float[]{7.0f, 7.0f}, 0.0f));
        g.drawOval((int)(cx - soiR), (int)(cy - soiR), (int)(2 * soiR), (int)(2 * soiR));

        double earthR = KeplerOrbit.EARTH_RADIUS_KM * scale;
        g.setColor(new Color(45, 145, 220));
        g.fillOval((int)(cx - earthR), (int)(cy - earthR), (int)(2 * earthR), (int)(2 * earthR));

        if (orbit != null) {
            drawMarker(g, cx + orbit.periapsisRadiusKm * Math.cos(orbit.argumentOfPeriapsis) * scale,
                    cy - orbit.periapsisRadiusKm * Math.sin(orbit.argumentOfPeriapsis) * scale,
                    new Color(120, 120, 200), "Pe");
            if (!orbit.hyperbolic) {
                drawMarker(g, cx - orbit.apoapsisRadiusKm * Math.cos(orbit.argumentOfPeriapsis) * scale,
                        cy + orbit.apoapsisRadiusKm * Math.sin(orbit.argumentOfPeriapsis) * scale,
                        new Color(120, 120, 200), "Ap");
            }
        }

        double sx = cx + simulation.getXKm() * scale;
        double sy = cy - simulation.getYKm() * scale;
        g.setColor(new Color(255, 145, 35));
        g.fillOval((int)sx - 6, (int)sy - 6, 12, 12);

        drawInfo(g, simulation, orbit);
    }

    private void drawMarker(Graphics2D g, double x, double y, Color color, String label) {
        g.setColor(color);
        g.fillOval((int)x - 3, (int)y - 3, 6, 6);
        g.setColor(new Color(160, 170, 230));
        g.setFont(new Font("Arial", Font.BOLD, 11));
        g.drawString(label, (int)x + 3, (int)y - 6);
    }

    private OrbitGeometry calculateCurrentOrbit() {
        double x = simulation.getXKm(), y = simulation.getYKm();
        double vx = simulation.getVxKmS(), vy = simulation.getVyKmS();
        double r = Math.hypot(x, y), v2 = vx * vx + vy * vy;
        if (!(r > 0.0) || !Double.isFinite(r)) return null;

        double energy = 0.5 * v2 - MU / r;
        if (!Double.isFinite(energy)) return null;
        boolean hyperbolic = energy >= 0.0;

        double hx = x * vy - y * vx;
        double parameter = hx * hx / MU;
        double rv = x * vx + y * vy;
        double ex = ((v2 - MU / r) * x - rv * vx) / MU;
        double ey = ((v2 - MU / r) * y - rv * vy) / MU;
        double e = Math.hypot(ex, ey);
        if (!Double.isFinite(e) || !(parameter > 0.0)) return null;

        hyperbolic = hyperbolic || e >= 1.0;
        double a = Math.abs(-MU / (2.0 * energy));
        if (!Double.isFinite(a)) a = Double.POSITIVE_INFINITY;
        double rp = parameter / (1.0 + e);
        double ra = hyperbolic ? Double.POSITIVE_INFINITY : a * (1.0 + e);
        double omega = e > 1.0e-8 ? Math.atan2(ey, ex) : 0.0;

        double maxNu = Math.PI;
        if (hyperbolic) {
            double cosNu = (parameter / SOI_RADIUS_KM - 1.0) / Math.max(e, 1.0);
            cosNu = Math.max(-1.0, Math.min(1.0, cosNu));
            maxNu = Math.acos(cosNu);
            if (r > SOI_RADIUS_KM) return new OrbitGeometry(e, parameter, omega, rp, ra, true, 0.0);
        }
        return new OrbitGeometry(e, parameter, omega, rp, ra, hyperbolic, maxNu);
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
        int x = 22, y = 470;
        g.drawString("КА: " + sim.getSpacecraftName(), x, y); y += 21;
        g.drawString(String.format("Масса: %.1f кг", sim.getCurrentMassKg()), x, y); y += 21;
        g.drawString(String.format("Топливо: %.2f кг", sim.getRemainingFuelKg()), x, y); y += 21;
        g.drawString(String.format("Скорость: %.3f км/с", sim.getSpeedKmS()), x, y); y += 21;
        g.drawString(String.format("Время: %.1f с", sim.getElapsedSeconds()), x, y); y += 21;
        g.drawString(sim.isEngineEnabled() ? "Двигатель: ВКЛ" : "Двигатель: ВЫКЛ", x, y); y += 21;
        if (orbit == null) {
            g.drawString("Тип орбиты: не определён", x, y);
        } else {
            g.drawString("Тип: " + (orbit.hyperbolic ? "Гиперболическая" : "Эллиптическая"), x, y);
            y += 21;
            g.drawString(String.format("Эксцентриситет: %.4f", orbit.eccentricity), x, y);
            y += 21;
            g.drawString(String.format("Перицентр: %.0f км", orbit.periapsisRadiusKm), x, y);
            if (!orbit.hyperbolic)
                g.drawString(String.format("Апоцентр: %.0f км", orbit.apoapsisRadiusKm), x, y + 21);
        }
    }

    private static class OrbitGeometry {
        final double eccentricity, parameterKm, argumentOfPeriapsis;
        final double periapsisRadiusKm, apoapsisRadiusKm;
        final boolean hyperbolic;
        final double maxTrueAnomaly;

        OrbitGeometry(double e, double p, double omega, double rp, double ra,
                      boolean hyperbolic, double maxNu) {
            this.eccentricity = e;
            this.parameterKm = p;
            this.argumentOfPeriapsis = omega;
            this.periapsisRadiusKm = rp;
            this.apoapsisRadiusKm = ra;
            this.hyperbolic = hyperbolic;
            this.maxTrueAnomaly = maxNu;
        }
    }
}
