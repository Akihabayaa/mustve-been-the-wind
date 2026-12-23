package com.example.dynamicwind;

import java.util.Set;

import static com.example.dynamicwind.StructureWind.*;
import static com.example.dynamicwind.WindRule.*;

final class StructureWindChecks {
    static void run() {
        Wind east = new Wind(1, 0, 0.02, 0.25);
        Profile clear = new Profile(0, 0, 0, 0, 0, 0, 0, 0);
        Profile wall = new Profile(0, 0, 2, 0, 0, 0, 0, 0);
        Profile alley = new Profile(0, 2, 0, 2, 0, 0, 0, 0);
        Profile courtyard = new Profile(4, 4, 4, 4, 4, 4, 4, 4);
        Profile portal = new Profile(4, 4, -4, 4, 0, 0, 0, 0);
        Profile tunnel = new Profile(-15, 2, -10, 2, 0, 0, 0, 0);

        check(outside(east, clear, 0, 0, 0, 0).equals(east), "clear air");
        Wind lee = outside(east, wall, 0, 0, 0, 0);
        check(lee.speed() < east.speed() && lee.lift() < east.lift(), "wind shadow");
        check(!lee.equals(outside(east, wall, 0, 0, 15, 0)), "moving wake");
        check(lee.equals(outside(east, wall, 0, 0, 0, 0)), "deterministic wake");
        check(outside(east, wall, 0, 0, 0, mask(Set.of(SHELTER, VORTICES))).equals(east), "wake off");
        check(outside(east, alley, 0, 0, 0, 0).speed() > east.speed(), "passage");
        check(outside(east, alley, 0, 0, 0, mask(Set.of(PASSAGES))).equals(east), "passage off");
        check(outside(east, courtyard, 0, 0, 0, 0).speed()
            < outside(east, courtyard, 0, 0, 0, mask(Set.of(COURTYARDS))).speed(), "courtyard");
        check(inside(east, courtyard, 0).equals(Wind.CALM), "sealed room");
        Wind draft = inside(east, portal, 0);
        check(draft.speed() > 0 && draft.speed() < east.speed() && draft.lift() == 0, "room draft");
        check(inside(east, portal, mask(Set.of(OPENINGS))).equals(Wind.CALM), "draft off");
        Wind cross = new Wind(1, 0.5, 0.02, 1);
        Wind channeled = inside(cross, tunnel, 0);
        check(channeled.x() > cross.x() && channeled.z() == 0 && channeled.highway() == 0, "tunnel");
        check(inside(cross, tunnel, mask(Set.of(TUNNELS))).speed() < cross.speed(), "tunnel off");
    }

    private static void check(boolean passed, String label) {
        if (!passed) throw new AssertionError(label);
    }
}
