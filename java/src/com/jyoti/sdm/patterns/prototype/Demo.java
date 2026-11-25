package com.jyoti.sdm.patterns.prototype;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Prototype via a copy method (preferred over Object.clone in modern Java). */
interface Prototype<T> { T copy(); }

class Address {
    String city;
    Address(String city) { this.city = city; }
    Address(Address other) { this.city = other.city; }          // copy constructor
}

class Document implements Prototype<Document> {
    String title;
    List<String> paragraphs;
    Address office;                                              // mutable nested object
    Document(String title, List<String> paragraphs, Address office) { this.title = title; this.paragraphs = paragraphs; this.office = office; }

    /** SHALLOW copy: nested objects are shared. Changing one affects the other. */
    Document shallowCopy() { return new Document(title, paragraphs, office); }

    /** DEEP copy: nested mutable objects are copied too. */
    @Override public Document copy() { return new Document(title, new ArrayList<>(paragraphs), new Address(office)); }
}

/** Prototype registry: pre-configured templates, cloned and tweaked on demand. */
class TemplateRegistry {
    private final Map<String, Document> templates = new HashMap<>();
    void register(String key, Document d) { templates.put(key, d); }
    Document create(String key) {
        Document t = templates.get(key);
        if (t == null) throw new IllegalArgumentException("unknown template " + key);
        return t.copy();
    }
}

public class Demo {
    public static void main(String[] args) {
        Document original = new Document("Offer Letter", new ArrayList<>(List.of("Dear candidate,", "We are pleased...")), new Address("Pune"));

        Document shallow = original.shallowCopy();
        shallow.paragraphs.add("SHALLOW EDIT");
        shallow.office.city = "Mumbai";
        System.out.println("after shallow edit, original paragraphs = " + original.paragraphs.size() + ", office = " + original.office.city + "  <- original changed!");

        original.office.city = "Pune";
        original.paragraphs.remove("SHALLOW EDIT");
        Document deep = original.copy();
        deep.paragraphs.add("DEEP EDIT");
        deep.office.city = "Bengaluru";
        System.out.println("after deep edit, original paragraphs = " + original.paragraphs.size() + ", office = " + original.office.city + "  <- untouched");

        TemplateRegistry reg = new TemplateRegistry();
        reg.register("offer", original);
        Document forAsha = reg.create("offer");
        forAsha.title = "Offer Letter - Asha";
        System.out.println("from registry: " + forAsha.title + ", template still: " + reg.create("offer").title);
    }
}
