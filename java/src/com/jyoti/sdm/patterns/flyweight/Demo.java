package com.jyoti.sdm.patterns.flyweight;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Flyweight: INTRINSIC state, shared and immutable (same for thousands of objects). */
record TreeType(String species, String colour, String texture) {
    void draw(int x, int y) { /* would render the texture at x,y */ }
}

/** Factory caches flyweights so each unique combination exists once. */
class TreeTypeFactory {
    private static final Map<String, TreeType> cache = new HashMap<>();
    static TreeType get(String species, String colour, String texture) {
        return cache.computeIfAbsent(species + "|" + colour + "|" + texture, k -> new TreeType(species, colour, texture));
    }
    static int count() { return cache.size(); }
}

/** Context: EXTRINSIC state, unique per object, small. */
record Tree(int x, int y, TreeType type) {
    void draw() { type.draw(x, y); }
}

public class Demo {
    public static void main(String[] args) {
        List<Tree> forest = new ArrayList<>();
        String[] species = {"Oak", "Pine", "Neem"};
        for (int i = 0; i < 1_000_000; i++) {
            String s = species[i % 3];
            forest.add(new Tree(i % 1000, i / 1000, TreeTypeFactory.get(s, s.equals("Pine") ? "dark green" : "green", s.toLowerCase() + ".png")));
        }
        forest.forEach(Tree::draw);
        System.out.println("trees = " + forest.size() + ", distinct TreeType objects = " + TreeTypeFactory.count());
        System.out.println("without flyweight each tree would carry its own species/colour/texture (imagine a 2MB texture x 1,000,000)");

        // The JDK uses flyweights too: Integer.valueOf caches -128..127, String literals are interned.
        System.out.println("Integer.valueOf(100) == Integer.valueOf(100): " + (Integer.valueOf(100) == Integer.valueOf(100)));
        System.out.println("Integer.valueOf(1000) == Integer.valueOf(1000): " + (Integer.valueOf(1000) == Integer.valueOf(1000)));
    }
}
