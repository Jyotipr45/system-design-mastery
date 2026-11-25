package com.jyoti.sdm.lld.elevator;

public class Demo {
    public static void main(String[] args) {
        ElevatorController ctl = new ElevatorController(2, 15, DispatchStrategy.nearestCar());
        Elevator a = ctl.hallCall(7, Direction.UP);
        ctl.carCall(a, 12);
        for (int i = 0; i < 4; i++) ctl.tick().forEach(s -> System.out.println("  " + s));
        Elevator b = ctl.hallCall(3, Direction.DOWN);       // the second car should take this one
        Elevator c = ctl.hallCall(9, Direction.UP);         // car A is going up past 9: on the way
        int ticks = 0;
        while (ctl.busy() && ticks++ < 50) {
            for (String s : ctl.tick()) {
                System.out.println("  " + s);
                if (s.equals("E" + b.id() + " stops at 3 (going up)")) {
                    System.out.println("  passenger boards E" + b.id() + " and presses 0");
                    ctl.carCall(b, 0);                       // car buttons are pressed AFTER boarding
                }
            }
        }
        for (Elevator e : ctl.cars()) System.out.println("E" + e.id() + " idle at floor " + e.floor());
        if (c != a) throw new AssertionError("expected the up-moving car to take floor 9");
    }
}
