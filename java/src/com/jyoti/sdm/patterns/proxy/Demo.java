package com.jyoti.sdm.patterns.proxy;

import java.lang.reflect.Proxy;
import java.util.Set;

interface Image { String render(); }

/** Real subject: expensive to create. */
class HighResImage implements Image {
    private final String file;
    HighResImage(String file) { this.file = file; System.out.println("  (loading 50MB from disk: " + file + ")"); }
    public String render() { return "rendered " + file; }
}

/** 1. VIRTUAL proxy: delays creating the expensive object until it is actually needed. */
class LazyImage implements Image {
    private final String file; private HighResImage real;
    LazyImage(String file) { this.file = file; }
    public String render() {
        if (real == null) real = new HighResImage(file);
        return real.render();
    }
}

interface DocumentService { String read(String docId); void delete(String docId); }
class RealDocumentService implements DocumentService {
    public String read(String id) { return "content of " + id; }
    public void delete(String id) { System.out.println("  deleted " + id); }
}

/** 2. PROTECTION proxy: checks permissions before delegating. Same interface, so callers can't tell. */
class SecuredDocumentService implements DocumentService {
    private final DocumentService real; private final Set<String> roles;
    SecuredDocumentService(DocumentService real, Set<String> roles) { this.real = real; this.roles = roles; }
    public String read(String id) { return real.read(id); }
    public void delete(String id) {
        if (!roles.contains("ADMIN")) throw new SecurityException("only ADMIN can delete");
        real.delete(id);
    }
}

public class Demo {
    public static void main(String[] args) {
        Image img = new LazyImage("banner.png");
        System.out.println("proxy created, nothing loaded yet");
        System.out.println(img.render());
        System.out.println(img.render() + " (second call, no reload)");

        DocumentService userView = new SecuredDocumentService(new RealDocumentService(), Set.of("USER"));
        System.out.println(userView.read("D1"));
        try { userView.delete("D1"); } catch (SecurityException e) { System.out.println("  blocked: " + e.getMessage()); }

        // 3. DYNAMIC proxy: generated at runtime, this is how Spring AOP adds @Transactional, @Cacheable, logging.
        DocumentService real = new RealDocumentService();
        DocumentService timed = (DocumentService) Proxy.newProxyInstance(
            DocumentService.class.getClassLoader(), new Class<?>[]{DocumentService.class},
            (proxy, method, a) -> {
                long t = System.nanoTime();
                try { return method.invoke(real, a); }
                finally { System.out.println("  [dynamic proxy] " + method.getName() + " took " + (System.nanoTime() - t) / 1000 + " us"); }
            });
        timed.read("D2");
    }
}
