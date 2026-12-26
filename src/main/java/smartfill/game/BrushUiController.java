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
    private final NativeFilterHook filter;
    private final BrushPreview preview;
    private NativeBrushAccess access;
    private Production activeKind;
    private ToolManager activeManager;
    private PlacableMulti activePlacable;
    private FilterPanel panel;
    enum Mode { NONE, SMART, TOGGLE, EXPANDED }
    private Mode activeMode=Mode.NONE;

    static Mode panelMode(Production kind,boolean smart,boolean vanilla,boolean enabled) {
        if(kind==null) return Mode.NONE;
        if(smart) return kind==Production.FISHERY?Mode.NONE:Mode.SMART;
        if(!vanilla) return Mode.NONE;
        return enabled && kind!=Production.FISHERY?Mode.EXPANDED:Mode.TOGGLE;
    }
    private boolean disabled;
    private long nextSaveRetry;

    BrushUiController(BrushProfiles profiles) {
        this.profiles=profiles;
        filter=new NativeFilterHook(profiles);
        preview=new BrushPreview(profiles,filter);
    }

    void update() {
        if(!disabled && BrushRegistration.installed()!=null && VIEW.existTemp() && VIEW.current()==VIEW.s()) filter.prepare();
        flush(false);
    }

    void hover() {
        if(disabled || BrushRegistration.installed()==null) return;
        try {
            if(access==null) access=new NativeBrushAccess();
            var view=VIEW.current();
            if(view==VIEW.s()) { filter.prepare(); sync(VIEW.s().tools,true); }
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
        var room=settlement && currentMulti?SETT.ROOMS().placement.placer:null;
        var kind=room!=null && current==room.area()?SmartFillRuntime.kind(room.blueprint()):null;
        access.available(tool,kind!=null);
        var type=currentMulti?access.type(tool):null;
        boolean smart=type==BrushRegistration.installed();
        boolean enabled=kind!=null && profiles.profile(kind).enabled();
        boolean vanilla=NativeFilterHook.vanilla(type) && filter.available(current,enabled);
        if(kind!=null && (smart || vanilla && enabled)) preview.attach(manager,access);
        Mode mode=panelMode(kind,smart,vanilla,enabled);
        if(mode==Mode.NONE) {
            leave();
            if(smart && kind==null) access.fallback(tool,(PlacableMulti)current);
            return;
        }
        var placable=(PlacableMulti)current;
        if(activeMode!=mode || activeKind!=kind || activeManager!=manager || activePlacable!=placable) {
            activeMode=mode;
            activeKind=kind;
            activeManager=manager;
            activePlacable=placable;
            profiles.select(kind);
            panel=new FilterPanel(kind,profiles,mode,()->{
                if(activeKind!=kind || activeMode!=mode || manager.placer.getCurrent()!=placable) return;
                profiles.enabled(!profiles.profile().enabled());
                filter.invalidate();
            });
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
        activeMode=Mode.NONE;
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
