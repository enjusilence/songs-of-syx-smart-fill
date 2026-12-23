package smartfill.game;

import java.io.IOException;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.BiFunction;
import java.lang.reflect.Method;
import java.lang.reflect.Field;
import snake2d.util.map.MAP_SETTER;
import smartfill.core.BrushProfiles;
import settlement.main.SETT;
import view.main.VIEW;
import view.tool.ToolPlacer;
import settlement.room.main.placement.RoomPlacer;
import snake2d.util.datatypes.AREA;
import view.tool.PLACER_TYPE;
import view.tool.PlacableMulti;

final class NativeFilterHook {
    private final BrushProfiles profiles;
    private RoomPlacer owner;
    private PlacableMulti installed;
    private Method clear;
    private Field setter;
    private boolean failed;

    NativeFilterHook(BrushProfiles profiles) { this.profiles=profiles; }

    static boolean vanilla(PLACER_TYPE type) {
        return type==PLACER_TYPE.SQUARE || type==PLACER_TYPE.SQUARE_HOLLOW ||
            type==PLACER_TYPE.BRUSH || type==PLACER_TYPE.LINE ||
            type==PLACER_TYPE.OVAL || type==PLACER_TYPE.OVAL_HOLLOW ||
            type==PLACER_TYPE.HEXAGON || type==PLACER_TYPE.HEXAGON_HOLLOW ||
            type==PLACER_TYPE.FILL;
    }

    // Install once per settlement, before the game hands out the area tool.
    // Undo then reactivates this same object, including its native size and previous brush.
    void prepare() {
        if(failed || installed!=null || !SETT.exists()) return;
        try {
            owner=SETT.ROOMS().placement.placer;
            if(VIEW.s().tools.placer.getCurrent()==owner.area()) return;
            var area=ToolPlacer.area();
            clear=area.getClass().getDeclaredMethod("clear");
            clear.setAccessible(true);
            setter=area.getClass().getDeclaredField("set");
            setter.setAccessible(true);
            installed=install(owner,this::filter);
        } catch(Exception | LinkageError e) { fail(e); }
    }

    boolean available(Object current,boolean enabled) {
        // After a runtime failure the user can still explicitly turn the filter off.
        return installed!=null && current==installed && (!failed || enabled);
    }

    private void fail(Throwable e) {
        if(!failed) System.err.println("Smart Fill: vanilla filter disabled: "+e);
        failed=true;
    }

    void invalidate() {
        if(clear==null || installed==null || VIEW.s().tools.placer.getCurrent()!=installed) return;
        try { clear.invoke(ToolPlacer.area()); }
        catch(ReflectiveOperationException | RuntimeException e) { fail(e); }
    }

    static CharSequence selectionProblem(int remaining) {
        // PlacableMultiTool.render checks the count before filtering. If all tiles
        // disappear, a blank area error makes it read the nonexistent last tile error.
        return remaining==0?"No matching tiles.":null;
    }

    private CharSequence filter(AREA area,PLACER_TYPE type) {
        if(!vanilla(type) || area!=ToolPlacer.area() || VIEW.current()!=VIEW.s() ||
            VIEW.s().tools.placer.getCurrent()!=installed) return null;
        try {
            var kind=SmartFillRuntime.kind(owner.blueprint());
            if(kind==null || !profiles.profile(kind).enabled()) return null;
            if(failed) return "Smart Filter unavailable. Turn Smart Filter off to continue.";
            if(area.area()==0) return selectionProblem(0);
            var points=SmartFillRuntime.select(owner,kind,profiles.profile(kind),area);
            if(points.size()!=area.area()) {
                var out=(MAP_SETTER)setter.get(area);
                clear.invoke(area);
                for(var p:points) out.set(p.x(),p.y());
            }
            return selectionProblem(area.area());
        } catch(Exception | LinkageError e) {
            fail(e);
            invalidate();
            return "Smart Filter unavailable";
        }
    }

    static MethodHandle constructor() throws ReflectiveOperationException, IOException {
        var lookup=MethodHandles.privateLookupIn(RoomPlacer.class,MethodHandles.lookup());
        try(var in=NativeFilterHook.class.getResourceAsStream("/smartfill/FilteredRoomArea.bin")) {
            if(in==null) throw new IOException("Missing room filter template");
            var hidden=lookup.defineHiddenClass(in.readAllBytes(),false);
            return hidden.findConstructor(hidden.lookupClass(),
                MethodType.methodType(void.class,RoomPlacer.class,BiFunction.class));
        }
    }

    static PlacableMulti install(RoomPlacer placer, BiFunction<AREA,PLACER_TYPE,CharSequence> filter) throws Exception {
        var field=RoomPlacer.class.getDeclaredField("placerArea");
        field.setAccessible(true);
        var original=placer.area();
        if(original.getClass()!=field.getType()) throw new IllegalStateException("Room tool already replaced");
        PlacableMulti replacement;
        try { replacement=(PlacableMulti)constructor().invoke(placer,filter); }
        catch(Throwable e) { throw new IllegalStateException("Cannot create filtered area",e); }
        for(String name:new String[]{"previous","prevSize"}) {
            var state=PlacableMulti.class.getDeclaredField(name);
            state.setAccessible(true);
            state.set(replacement,state.get(original));
        }
        field.set(placer,replacement);
        if(placer.area()!=replacement) {
            field.set(placer,original);
            throw new IllegalStateException("Room tool did not accept filter");
        }
        return replacement;
    }
}
