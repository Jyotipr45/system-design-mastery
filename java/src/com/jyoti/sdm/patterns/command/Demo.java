package com.jyoti.sdm.patterns.command;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Receiver: the object that actually does the work. */
class TextEditor {
    private final StringBuilder text = new StringBuilder();
    void insert(int pos, String s) { text.insert(pos, s); }
    String delete(int pos, int len) { String removed = text.substring(pos, pos + len); text.delete(pos, pos + len); return removed; }
    int length() { return text.length(); }
    @Override public String toString() { return "\"" + text + "\""; }
}

/** Command: a request turned into an object, with enough info to undo itself. */
interface Command { void execute(); void undo(); String label(); }

class InsertCommand implements Command {
    private final TextEditor ed; private final int pos; private final String s;
    InsertCommand(TextEditor ed, int pos, String s) { this.ed = ed; this.pos = pos; this.s = s; }
    public void execute() { ed.insert(pos, s); }
    public void undo() { ed.delete(pos, s.length()); }
    public String label() { return "insert '" + s + "'"; }
}
class DeleteCommand implements Command {
    private final TextEditor ed; private final int pos, len; private String removed;
    DeleteCommand(TextEditor ed, int pos, int len) { this.ed = ed; this.pos = pos; this.len = len; }
    public void execute() { removed = ed.delete(pos, len); }
    public void undo() { ed.insert(pos, removed); }
    public String label() { return "delete " + len + " chars"; }
}
/** Macro command: a composite of commands. */
class MacroCommand implements Command {
    private final List<Command> cmds;
    MacroCommand(List<Command> cmds) { this.cmds = cmds; }
    public void execute() { cmds.forEach(Command::execute); }
    public void undo() { for (int i = cmds.size() - 1; i >= 0; i--) cmds.get(i).undo(); }
    public String label() { return "macro(" + cmds.size() + ")"; }
}

/** Invoker: runs commands and keeps history for undo/redo. Knows nothing about editing. */
class CommandManager {
    private final Deque<Command> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    final List<String> auditLog = new ArrayList<>();
    void run(Command c) { c.execute(); undo.push(c); redo.clear(); auditLog.add(c.label()); }
    void undo() { if (!undo.isEmpty()) { Command c = undo.pop(); c.undo(); redo.push(c); } }
    void redo() { if (!redo.isEmpty()) { Command c = redo.pop(); c.execute(); undo.push(c); } }
}

public class Demo {
    public static void main(String[] args) {
        TextEditor ed = new TextEditor();
        CommandManager mgr = new CommandManager();
        mgr.run(new InsertCommand(ed, 0, "Hello"));
        mgr.run(new InsertCommand(ed, 5, " World"));
        mgr.run(new DeleteCommand(ed, 0, 5));
        System.out.println("after edits: " + ed);
        mgr.undo(); System.out.println("undo:        " + ed);
        mgr.undo(); System.out.println("undo:        " + ed);
        mgr.redo(); System.out.println("redo:        " + ed);
        mgr.run(new MacroCommand(List.of(new InsertCommand(ed, ed.length(), "!"), new InsertCommand(ed, 0, ">> "))));
        System.out.println("macro:       " + ed);
        mgr.undo(); System.out.println("undo macro:  " + ed);
        System.out.println("audit log: " + mgr.auditLog);
    }
}
