package com.jyoti.sdm.patterns.template;

import java.util.ArrayList;
import java.util.List;

/** The template method fixes the skeleton; subclasses fill in specific steps. */
abstract class DataImporter {
    /** Template method: final so the order of steps can never be broken. */
    public final int importFile(String raw) {
        List<String[]> rows = parse(raw);                 // varies
        int valid = 0;
        for (String[] r : rows) {
            if (validate(r)) { save(r); valid++; }        // validate varies, save is shared
            else System.out.println("  skipped invalid row " + String.join("|", r));
        }
        afterImport(valid);                               // optional hook
        return valid;
    }
    protected abstract List<String[]> parse(String raw);
    protected boolean validate(String[] row) { return row.length == 2 && !row[0].isBlank(); }  // default, overridable
    private void save(String[] row) { System.out.println("  saved " + row[0] + " = " + row[1]); }
    protected void afterImport(int count) { }             // hook: empty by default
}

class CsvImporter extends DataImporter {
    protected List<String[]> parse(String raw) {
        List<String[]> out = new ArrayList<>();
        for (String line : raw.split("\n")) out.add(line.split(","));
        return out;
    }
}
class PipeImporter extends DataImporter {
    protected List<String[]> parse(String raw) {
        List<String[]> out = new ArrayList<>();
        for (String line : raw.split(";")) out.add(line.split("\\|"));
        return out;
    }
    @Override protected boolean validate(String[] row) { return super.validate(row) && row[1].matches("\\d+"); }
    @Override protected void afterImport(int count) { System.out.println("  pipe import finished, notifying ops: " + count + " rows"); }
}

public class Demo {
    public static void main(String[] args) {
        System.out.println("CSV:");
        System.out.println("  rows imported = " + new CsvImporter().importFile("apple,10\n,5\nmango,7"));
        System.out.println("PIPE:");
        System.out.println("  rows imported = " + new PipeImporter().importFile("pen|3;book|x;ink|9"));
    }
}
