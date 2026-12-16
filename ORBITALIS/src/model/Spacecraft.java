package model;

public class Spacecraft {
    private final String name;
    private final double dryMassKg;
    private final double initialFuelMassKg;
    private final double thrustN;
    private final double specificImpulseSeconds;
    private double fuelMassKg;

    public Spacecraft(String name, double dryMassKg, double fuelMassKg,
                      double thrustN, double specificImpulseSeconds) {
        if (name == null || name.trim().isEmpty())
            throw new IllegalArgumentException("Название КА не должно быть пустым.");
        if (!Double.isFinite(dryMassKg) || dryMassKg <= 0)
            throw new IllegalArgumentException("Сухая масса должна быть больше нуля.");
        if (!Double.isFinite(fuelMassKg) || fuelMassKg < 0)
            throw new IllegalArgumentException("Масса топлива не может быть отрицательной.");
        if (!Double.isFinite(thrustN) || thrustN < 0)
            throw new IllegalArgumentException("Тяга не может быть отрицательной.");
        if (!Double.isFinite(specificImpulseSeconds) || specificImpulseSeconds <= 0)
            throw new IllegalArgumentException("Удельный импульс должен быть больше нуля.");
        this.name = name.trim();
        this.dryMassKg = dryMassKg;
        this.initialFuelMassKg = fuelMassKg;
        this.fuelMassKg = fuelMassKg;
        this.thrustN = thrustN;
        this.specificImpulseSeconds = specificImpulseSeconds;
    }

    public String getName() { return name; }
    public double getDryMassKg() { return dryMassKg; }
    public double getInitialFuelMassKg() { return initialFuelMassKg; }
    public double getFuelMassKg() { return fuelMassKg; }
    public double getThrustN() { return thrustN; }
    public double getSpecificImpulseSeconds() { return specificImpulseSeconds; }
    public double getTotalMassKg() { return dryMassKg + fuelMassKg; }

    public void consumeFuel(double amountKg) {
        fuelMassKg = Math.max(0.0, fuelMassKg - Math.max(0.0, amountKg));
    }
}
