package smartfill.game;

import java.io.IOException;
import init.constant.C;
import settlement.main.SETT;
import smartfill.core.BrushProfiles;
import smartfill.core.Production;
import view.main.VIEW;
import view.tool.PlacableMulti;
import view.tool.ToolManager;

/** Owns the contextual panel and synchronizes the native size step with the selected profile. */
final class BrushUiController {
    private final BrushProfiles profiles;
    private NativeBrushAccess access;
    private Production activeKind;
    private ToolManager activeManager;
    private Object activeTool;
    private PlacableMulti activePlacable;
    private FilterPanel panel;
    private int vanillaSize,vanillaPreviousSize;
    private boolean disabled;
    private long nextSaveRetry;

    BrushUiController(BrushProfiles profiles) { this.profiles=profiles; }

    void hover() {
        if(disabled || BrushRegistration.installed()==null) return;
        try {
            if(access==null) access=new NativeBrushAccess();
            var view=VIEW.current();
            if(view==VIEW.s()) sync(VIEW.s().tools,true);
            else if(view==VIEW.world()) sync(VIEW.world().tools,false);
            else leave(null,null);
        } catch(Exception | LinkageError e) {
            // Fail closed rather than let an incompatible game update break construction.
            disabled=true;
            System.err.println("Smart Fill: UI adapter disabled: "+e);
            try { leave(null,null); } catch(Exception ignored) {}
        }
        flush(false);
    }

    private void sync(ToolManager manager,boolean settlement) throws ReflectiveOperationException {
        var tool=access.multi(manager);
        var current=manager.placer.getCurrent();
        boolean currentMulti=current instanceof PlacableMulti && manager.is(current);
        Production kind=null;
        if(settlement && currentMulti) {
            var room=SETT.ROOMS().placement.placer;
            if(current==room.area()) kind=SmartFillRuntime.kind(room.blueprint());
        }
        access.available(tool,kind!=null);
        boolean smart=currentMulti && access.type(tool)==BrushRegistration.installed();
        if(!smart || kind==null) {
            leave(manager,currentMulti?(PlacableMulti)current:null);
            if(smart) access.fallback(tool,(PlacableMulti)current);
            return;
        }
        var placable=(PlacableMulti)current;
        if(activeKind!=kind || activeManager!=manager || activePlacable!=placable) {
            boolean same=activeManager==manager && activePlacable==placable;
            if(!same) {
                leave(manager,placable);
                vanillaSize=access.size(tool);
                vanillaPreviousSize=access.previousSize(placable);
            }
            activeKind=kind;
            activeManager=manager;
            activeTool=tool;
            activePlacable=placable;
            access.size(tool,placable,profiles.select(kind));
            panel=new FilterPanel(kind,profiles,this::resetRadius);
        } else {
            profiles.observeStep(access.size(tool));
        }
        var renders=access.renders(manager);
        if(renders.size()==0 || renders.contains(panel) || !renders.hasRoom()) return;
        var anchor=renders.get(0).body();
        int gap=14*C.SG;
        int x=Math.clamp(anchor.cX()-panel.body().width()/2,gap,Math.max(gap,C.WIDTH()-panel.body().width()-gap));
        int y=anchor.y2()+gap;
        if(y+panel.body().height()>C.HEIGHT()-gap) y=anchor.y1()-gap-panel.body().height();
        y=Math.clamp(y,gap,Math.max(gap,C.HEIGHT()-panel.body().height()-gap));
        panel.body().moveX1Y1(x,y);
        renders.add(panel);
    }

    private void leave(ToolManager manager,PlacableMulti current) throws ReflectiveOperationException {
        if(activeKind==null) return;
        if(activeManager==manager && activePlacable==current) {
            access.size(activeTool,activePlacable,vanillaSize);
        }
        access.previousSize(activePlacable,vanillaPreviousSize);
        activeKind=null;
        activeManager=null;
        activeTool=null;
        activePlacable=null;
        panel=null;
        flush(true);
    }

    private void resetRadius() {
        try {
            if(activeKind!=null) access.size(activeTool,activePlacable,profiles.reset());
        } catch(ReflectiveOperationException e) {
            System.err.println("Smart Fill: reset failed: "+e);
        }
    }

    void flush(boolean force) {
        if(!force && nextSaveRetry!=0 && System.nanoTime()-nextSaveRetry<0) return;
        try {
            if(force) profiles.flush(); else profiles.flushIfDue();
        } catch(IOException e) {
            nextSaveRetry=System.nanoTime()+5_000_000_000L;
            System.err.println("Smart Fill: cannot save settings: "+e);
        }
    }
}

