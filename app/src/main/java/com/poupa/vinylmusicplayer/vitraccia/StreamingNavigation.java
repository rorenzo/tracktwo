// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

// SPEC-VIT-01: Back restores the actual parent, including query, cached rows and scroll anchor.
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

public final class StreamingNavigation {
    public enum Kind {ARTISTS, ALBUMS, ARTIST, ALBUM, SEARCH}
    public static final class Page {
        public Kind kind;
        public String id = "", title = "", query = "";
        public int position, top;
        public transient JsonObject data;
        public Page(Kind kind, String id, String title) {this.kind = kind; this.id = id; this.title = title;}
    }
    private List<Page> stack = new ArrayList<>();
    private transient EnumMap<Kind, Page> roots = new EnumMap<>(Kind.class);
    public StreamingNavigation() {root(Kind.ARTISTS, "");}
    public Page current() {return stack.get(stack.size() - 1);}
    public void root(Kind kind, String title) {
        if (kind != Kind.ARTISTS && kind != Kind.ALBUMS) {throw new IllegalArgumentException("Not a root category");}
        Page page = roots.computeIfAbsent(kind, key -> new Page(key, "", title)); page.title = title;
        stack.clear(); stack.add(page);
    }
    public void push(Page page) {stack.add(page);}
    public boolean back() {if (stack.size() <= 1) {return false;} stack.remove(stack.size() - 1); return true;}
    public Kind rootKind() {return stack.get(0).kind;}
    public String breadcrumb() {return String.join(" › ", stack.stream().map(p -> p.title).filter(s -> !s.isEmpty()).collect(java.util.stream.Collectors.toList()));}
    public void scroll(int position, int top) {current().position = Math.max(0, position); current().top = top;}
    /** Process-state bundle contains path/query/anchors only. Rich cached results remain in the ViewModel. */
    public String save() {return new Gson().toJson(stack);}
    public static StreamingNavigation restore(String saved) {
        StreamingNavigation navigation = new StreamingNavigation();
        if (saved == null) {return navigation;}
        try {
            Page[] pages = new Gson().fromJson(saved, Page[].class);
            if (pages.length == 0 || pages[0].kind != Kind.ARTISTS && pages[0].kind != Kind.ALBUMS) {return navigation;}
            for (Page page : pages) {if (page.kind == null || page.id == null || page.title == null || page.query == null) {return navigation;}}
            navigation.stack = new ArrayList<>(List.of(pages)); navigation.roots.put(pages[0].kind, pages[0]);
        } catch (RuntimeException invalid) { /* Corrupted view state must not prevent opening the library. */ }
        return navigation;
    }
}
