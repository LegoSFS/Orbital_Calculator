package physics;

import java.awt.geom.Point2D;

public class KeplerOrbit {

    public static final double EARTH_RADIUS_KM = 6378.137;
    public static final double MU_EARTH_KM3_S2 = 398600.4418;

    private final double periapsisRadiusKm;
    private final double apoapsisRadiusKm;

    private final double semiMajorAxisKm;
    private final double semiMinorAxisKm;
    private final double eccentricity;

    private final double meanMotionRadPerSecond;
    private final double periodSeconds;

    public KeplerOrbit(double periapsisAltitudeKm, double apoapsisAltitudeKm) {

        if (!Double.isFinite(periapsisAltitudeKm)
                || !Double.isFinite(apoapsisAltitudeKm)
                || periapsisAltitudeKm < 0.0
                || apoapsisAltitudeKm < periapsisAltitudeKm) {
            throw new IllegalArgumentException(
                    "Высоты должны быть конечными и неотрицательными; "
                            + "апоцентр не может быть ниже перицентра."
            );
        }

        periapsisRadiusKm = EARTH_RADIUS_KM + periapsisAltitudeKm;
        apoapsisRadiusKm = EARTH_RADIUS_KM + apoapsisAltitudeKm;

        semiMajorAxisKm = (periapsisRadiusKm + apoapsisRadiusKm) / 2.0;

        eccentricity = (apoapsisRadiusKm - periapsisRadiusKm)
                / (apoapsisRadiusKm + periapsisRadiusKm);

        semiMinorAxisKm = semiMajorAxisKm
                * Math.sqrt(1.0 - eccentricity * eccentricity);

        meanMotionRadPerSecond = Math.sqrt(
                MU_EARTH_KM3_S2 / Math.pow(semiMajorAxisKm, 3.0)
        );

        periodSeconds = 2.0 * Math.PI / meanMotionRadPerSecond;
    }

    public Point2D.Double getPositionAtTime(double timeSeconds) {

        if (!Double.isFinite(timeSeconds)) {
            throw new IllegalArgumentException("Время должно быть конечным числом.");
        }

        double meanAnomaly = meanMotionRadPerSecond * timeSeconds;
        meanAnomaly = normalizeAngle(meanAnomaly);

        double eccentricAnomaly = solveKeplerEquation(meanAnomaly);

        double x = semiMajorAxisKm
                * (Math.cos(eccentricAnomaly) - eccentricity);

        double y = semiMinorAxisKm * Math.sin(eccentricAnomaly);

        return new Point2D.Double(x, y);
    }

    private double solveKeplerEquation(double meanAnomaly) {

        double eccentricAnomaly = (eccentricity < 0.8)
                ? meanAnomaly
                : Math.PI;

        for (int i = 0; i < 50; i++) {

            double function = eccentricAnomaly
                    - eccentricity * Math.sin(eccentricAnomaly)
                    - meanAnomaly;

            double derivative = 1.0
                    - eccentricity * Math.cos(eccentricAnomaly);

            double correction = function / derivative;
            eccentricAnomaly -= correction;

            if (Math.abs(correction) < 1e-12) {
                break;
            }
        }

        return eccentricAnomaly;
    }

    private double normalizeAngle(double angle) {
        double twoPi = 2.0 * Math.PI;
        angle %= twoPi;

        if (angle < 0.0) {
            angle += twoPi;
        }

        return angle;
    }

    public double getPerigeeAltitudeKm() {
        return periapsisRadiusKm - EARTH_RADIUS_KM;
    }

    public double getApogeeAltitudeKm() {
        return apoapsisRadiusKm - EARTH_RADIUS_KM;
    }

    public double getPerigeeRadiusKm() {
        return periapsisRadiusKm;
    }

    public double getApogeeRadiusKm() {
        return apoapsisRadiusKm;
    }

    public double getSemiMajorAxisKm() {
        return semiMajorAxisKm;
    }

    public double getSemiMinorAxisKm() {
        return semiMinorAxisKm;
    }

    public double getEccentricity() {
        return eccentricity;
    }

    public double getOrbitalPeriodSeconds() {
        return periodSeconds;
    }
}
