package smartfill.game;

import script.SCRIPT;
import snake2d.util.file.FileGetter;
import snake2d.util.file.FilePutter;
import snake2d.util.datatypes.COORDINATE;

public final class SmartFillScript implements SCRIPT {
    @Override public CharSequence name() { return "Smart Fill"; }
    @Override public CharSequence desc() { return "Terrain-aware bounded room planning."; }
    @Override public boolean isSelectable() { return false; }
    @Override public boolean forceInit() { return true; }
    @Override public void initBeforeGameCreated() {
        try { BrushRegistration.install(); }
        catch(Exception e) { System.err.println("Smart Fill: incompatible brush registry: "+e); }
    }
    @Override public SCRIPT_INSTANCE createInstance() {
        SmartFillRuntime.loadProfiles();
        var ui=new BrushUiController(SmartFillRuntime.profiles());
        return new SCRIPT_INSTANCE() {
            @Override public void update(double ds) { ui.flush(false); }
            @Override public void hover(COORDINATE position,boolean moved) { ui.hover(); }
            @Override public void save(FilePutter file) { ui.flush(true); }
            @Override public void load(FileGetter file) {}
        };
    }
}

