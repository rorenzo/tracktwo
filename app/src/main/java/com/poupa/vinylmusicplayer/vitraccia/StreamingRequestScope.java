// TrackTwo - Copyright (C) 2026 rorenzo.
// Free software under the GNU GPL v3 or later: see LICENSE.txt.
package com.poupa.vinylmusicplayer.vitraccia;

// SPEC-VIT-01: cancel a superseded voice lookup without cancelling the player's unrelated audio requests.
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import okhttp3.Call;

public final class StreamingRequestScope implements AutoCloseable {
    public static final class Owner {
        private final Set<Call> calls = ConcurrentHashMap.newKeySet();
        private volatile boolean cancelled;
        void observe(Call call) {calls.add(call); if (cancelled) {call.cancel();}}
        public void cancel() {cancelled = true; for (Call call : calls) {call.cancel();}}
        public void finish() {calls.clear();}
    }
    private static final ThreadLocal<Owner> CURRENT = new ThreadLocal<>();
    private final Owner previous;
    public StreamingRequestScope(Owner owner) {previous = CURRENT.get(); CURRENT.set(owner);}
    public static Call observe(Call call) {Owner owner = CURRENT.get(); if (owner != null) {owner.observe(call);} return call;}
    @Override public void close() {if (previous == null) {CURRENT.remove();} else {CURRENT.set(previous);}}
}
