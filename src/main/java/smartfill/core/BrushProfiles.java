package smartfill.core;

import java.io.IOException;
import smartfill.core.Production.Profile;

/** Per-production filters with batched saving. The game owns brush size. */
public final class BrushProfiles {
    private final ProfileStore store;
    private Production selected;
    private boolean dirty;
    private long changedAt;
    public BrushProfiles(ProfileStore store) { this.store=store; }
    public void select(Production production) { selected=production; }
    public Profile profile() { return store.get(selected); }
    public Profile profile(Production production) { return store.get(production); }
    public void quality(int value) {
        var p=profile();
        change(new Profile(Math.clamp(value,0,selected.maxQuality()),p.moisture(),p.mountainOnly()));
    }
    public void moisture(int value) {
        var p=profile();
        change(new Profile(p.quality(),Math.clamp(value,0,300),p.mountainOnly()));
    }
    public void mountainOnly(boolean value) {
        var p=profile();
        change(new Profile(p.quality(),p.moisture(),value));
    }
    public void reset() { change(selected.defaults()); }
    private void change(Profile p) {
        p=selected.normalize(p);
        if(p.equals(profile())) return;
        store.put(selected,p);
        changedAt=System.nanoTime();
        dirty=true;
    }
    public void flushIfDue() throws IOException {
        if(dirty && System.nanoTime()-changedAt>=350_000_000L) flush();
    }
    public void flush() throws IOException {
        if(!dirty) return;
        store.save();
        dirty=false;
    }
}
