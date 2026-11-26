package com.jyoti.sdm.patterns.composite;

import java.util.ArrayList;
import java.util.List;

/** Component: the common interface for leaves AND groups. */
interface FileSystemNode {
    String name();
    long size();
    void print(String indent);
}

/** Leaf */
record FileNode(String name, long size) implements FileSystemNode {
    public void print(String indent) { System.out.println(indent + "- " + name + " (" + size + " KB)"); }
}

/** Composite: holds children that are themselves components (files OR folders). */
class Folder implements FileSystemNode {
    private final String name;
    private final List<FileSystemNode> children = new ArrayList<>();
    Folder(String name) { this.name = name; }
    Folder add(FileSystemNode n) { children.add(n); return this; }
    public String name() { return name; }
    public long size() { return children.stream().mapToLong(FileSystemNode::size).sum(); }  // recursion, no type checks
    public void print(String indent) {
        System.out.println(indent + "+ " + name + "/ (" + size() + " KB)");
        children.forEach(c -> c.print(indent + "   "));
    }
}

/* Same pattern for an org chart or a menu: */
interface PriceItem { long price(); }
record Product(String name, long price) implements PriceItem {}
record Combo(String name, List<PriceItem> items, int discountPct) implements PriceItem {
    public long price() { return items.stream().mapToLong(PriceItem::price).sum() * (100 - discountPct) / 100; }
}

public class Demo {
    public static void main(String[] args) {
        Folder root = new Folder("project")
            .add(new FileNode("README.md", 4))
            .add(new Folder("src").add(new FileNode("Main.java", 12)).add(new Folder("util").add(new FileNode("Strings.java", 6))))
            .add(new Folder("docs").add(new FileNode("design.pdf", 900)));
        root.print("");
        System.out.println("total = " + root.size() + " KB");

        PriceItem meal = new Combo("Family meal", List.of(new Product("Burger", 199), new Product("Fries", 99),
            new Combo("Drinks pack", List.of(new Product("Cola", 60), new Product("Cola", 60)), 10)), 15);
        System.out.println("nested combo price = Rs. " + meal.price() + "  (Burger 199 + Fries 99 + Drinks 108, then 15% off)");
    }
}
