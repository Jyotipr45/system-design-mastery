package com.jyoti.sdm.oop.inheritance;

/** Parent class: shared state and behaviour for every employee. */
abstract class Employee {
    private final String name;
    protected final long baseSalary;   // protected: visible to subclasses

    protected Employee(String name, long baseSalary) {
        System.out.println("  Employee constructor runs first for " + name);
        this.name = name;
        this.baseSalary = baseSalary;
    }

    public String name() { return name; }

    /** Template: subclasses customise bonus(), the total formula stays in one place. */
    public final long monthlyPay() { return baseSalary + bonus(); }

    protected abstract long bonus();

    public String describe() { return name + " earns Rs. " + String.format("%,d", monthlyPay()) + " per month"; }
}

/** IS-A: an Engineer IS an Employee. */
class Engineer extends Employee {
    private final int level;
    Engineer(String name, long base, int level) {
        super(name, base);                   // must be the first line: parent is built first
        System.out.println("  Engineer constructor runs second");
        this.level = level;
    }
    @Override protected long bonus() { return level * 5_000L; }
}

class Manager extends Employee {
    private final int reports;
    Manager(String name, long base, int reports) { super(name, base); this.reports = reports; }
    @Override protected long bonus() { return reports * 2_000L; }

    @Override public String describe() {
        return super.describe() + " and manages " + reports + " people";  // reuse parent logic
    }
}

/** Multi level: SeniorManager IS-A Manager IS-A Employee. */
class SeniorManager extends Manager {
    SeniorManager(String name, long base, int reports) { super(name, base, reports); }
    @Override protected long bonus() { return super.bonus() * 2; }
}

public class Demo {
    public static void main(String[] args) {
        // Salaries here are whole RUPEES per month (100_000 = Rs. 1,00,000; underscores are digit separators).
        System.out.println("Creating an engineer (watch the constructor order):");
        Employee e = new Engineer("Asha", 100_000, 3);
        System.out.println("Creating a manager and a senior manager:");
        Employee m = new Manager("Ravi", 120_000, 6);
        Employee s = new SeniorManager("Meera", 150_000, 6);
        System.out.println("Pay (base + bonus):");

        for (Employee x : new Employee[]{e, m, s}) System.out.println(x.describe());

        System.out.println("s instanceof Manager? " + (s instanceof Manager));
        System.out.println("e instanceof Manager? " + (e instanceof Manager));
    }
}
