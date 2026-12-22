package smartfill.game;

import java.io.IOException;
import init.constant.C;
import settlement.main.SETT;
import smartfill.core.BrushProfiles;
import smartfill.core.Production;
import view.main.VIEW;
import view.tool.PlacableMulti;
import view.tool.ToolManager;

/** Owns the contextual panel and selects the current filter profile. */
final class BrushUiController {
    private final BrushProfiles profiles;
    private NativeBrushAccess access;
    private Production activeKind;
    private ToolManager activeManager;
    private PlacableMulti activePlacable;
    private FilterPanel panel;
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
            else leave();
        } catch(Exception | LinkageError e) {
            // Fail closed rather than let an incompatible game update break construction.
            disabled=true;
            System.err.println("Smart Fill: UI adapter disabled: "+e);
            leave();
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
            leave();
            if(smart) access.fallback(tool,(PlacableMulti)current);
            return;
        }
        var placable=(PlacableMulti)current;
        if(activeKind!=kind || activeManager!=manager || activePlacable!=placable) {
            activeKind=kind;
            activeManager=manager;
            activePlacable=placable;
            profiles.select(kind);
            panel=kind==Production.FISHERY?null:new FilterPanel(kind,profiles);
        }
        if(panel==null) return;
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

    private void leave() {
        if(activeKind==null) return;
        activeKind=null;
        activeManager=null;
        activePlacable=null;
        panel=null;
        flush(true);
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
