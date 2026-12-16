package smartfill.core;

import java.io.IOException;
import smartfill.core.Production.Profile;

/** The tool's sixteen native size steps, plus per-production settings and batched saving. */
public final class BrushProfiles {
    private static final int[] RADII={1,2,3,4,5,6,8,10,12,15,18,22,27,35,45,55};
    private final ProfileStore store;
    private Production selected;
    private boolean dirty;
    private long changedAt;
    public BrushProfiles(ProfileStore store) { this.store=store; }
    public static int radius(int step) { return RADII[Math.clamp(step,0,RADII.length-1)]; }
    public static int step(int radius) {
        int best=0;
        for(int i=1;i<RADII.length;i++)
            if(Math.abs(RADII[i]-radius)<Math.abs(RADII[best]-radius)) best=i;
        return best;
    }
    public int select(Production production) {
        selected=production;
        return step(profile().radius());
    }
    public Profile profile() { return store.get(selected); }
    public Profile profile(Production production) { return store.get(production); }
    public void observeStep(int step) {
        var p=profile();
        change(new Profile(p.quality(),p.moisture(),radius(step),p.mountainOnly()));
    }
    public void quality(int value) {
        var p=profile();
        change(new Profile(Math.clamp(value,0,selected.maxQuality()),p.moisture(),p.radius(),p.mountainOnly()));
    }
    public void moisture(int value) {
        var p=profile();
        change(new Profile(p.quality(),Math.clamp(value,0,300),p.radius(),p.mountainOnly()));
    }
    public void mountainOnly(boolean value) {
        var p=profile();
        change(new Profile(p.quality(),p.moisture(),p.radius(),value));
    }
    public int reset() {
        change(selected.defaults());
        return step(profile().radius());
    }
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
