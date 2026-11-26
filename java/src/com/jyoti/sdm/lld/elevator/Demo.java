package com.jyoti.sdm.lld.elevator;

public class Demo {
    public static void main(String[] args) {
        ElevatorController ctl = new ElevatorController(2, 15, DispatchStrategy.nearestCar());
        Elevator a = ctl.hallCall(7, Direction.UP);          // someone on floor 7 wants to go up
        for (int i = 0; i < 4; i++) step(ctl, a, null);      // E1 starts moving up from 0
        Elevator b = ctl.hallCall(3, Direction.DOWN);       // E1 is busy going up, so the idle E2 takes this one
        Elevator c = ctl.hallCall(9, Direction.UP);         // E1 is going up past 9: picks it up on the way
        int ticks = 0;
        while (ctl.busy() && ticks++ < 50) step(ctl, a, b);
        for (Elevator e : ctl.cars()) System.out.println("E" + e.id() + " idle at floor " + e.floor());
        if (c != a) throw new AssertionError("expected the up-moving car to take floor 9");
    }

    /** One tick. Car buttons are pressed only AFTER a passenger boards at the hall-call floor. */
    private static void step(ElevatorController ctl, Elevator a, Elevator b) {
        for (String s : ctl.tick()) {
            System.out.println("  " + s);
            if (s.equals("E" + a.id() + " stops at 7 (going up)")) {
                System.out.println("  passenger boards E" + a.id() + " at 7 and presses 12");
                ctl.carCall(a, 12);
            }
            if (b != null && s.equals("E" + b.id() + " stops at 3 (going up)")) {
                // E2 travelled UP from 0 to reach the DOWN caller on 3; now it reverses
                System.out.println("  passenger boards E" + b.id() + " at 3 and presses 0");
                ctl.carCall(b, 0);
            }
        }
    }
}
