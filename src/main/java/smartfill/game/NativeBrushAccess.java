package smartfill.game;

import java.lang.reflect.Field;
import snake2d.util.gui.renderable.RENDEROBJ;
import snake2d.util.sets.ArrayList;
import util.gui.misc.GButt;
import view.tool.PLACER_TYPE;
import view.tool.PlacableMulti;
import view.tool.ToolManager;
import view.tool.ToolPlacer;

/** Narrow version-specific access to the game's native tool UI. */
final class NativeBrushAccess {
    private final Field multi=field(ToolPlacer.class,"multi");
    private final Field type;
    private final Field size;
    private final Field buttons;
    private final Field previous=field(PlacableMulti.class,"previous");
    private final Field previousSize=field(PlacableMulti.class,"prevSize");
    private final Field renders=field(ToolManager.class,"rens");
    NativeBrushAccess() throws ReflectiveOperationException {
        Class<?> c=Class.forName("view.tool.PlacableMultiTool");
        type=field(c,"type");
        size=field(c,"size");
        buttons=field(c,"buttsTypes");
    }
    private static Field field(Class<?> owner,String name) throws ReflectiveOperationException {
        var f=owner.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }
    Object multi(ToolManager manager) throws ReflectiveOperationException { return multi.get(manager.placer); }
    PLACER_TYPE type(Object tool) throws ReflectiveOperationException { return (PLACER_TYPE)type.get(tool); }
    int size(Object tool) throws ReflectiveOperationException { return size.getInt(tool); }
    int previousSize(PlacableMulti p) throws ReflectiveOperationException { return previousSize.getInt(p); }
    void previousSize(PlacableMulti p,int step) throws ReflectiveOperationException { previousSize.setInt(p,step); }
    void size(Object tool,PlacableMulti p,int step) throws ReflectiveOperationException {
        size.setInt(tool,step);
        previousSize.setInt(p,step);
    }
    void available(Object tool,boolean enabled) throws ReflectiveOperationException {
        var b=(GButt.Panel[])buttons.get(tool);
        for(int i=0;i<b.length;i++) if(PLACER_TYPE.all.get(i)==BrushRegistration.installed()) {
            b[i].activeSet(enabled);
            b[i].hoverInfoSet(enabled?"Smart Fill":"Smart Fill is available when expanding farms, pastures, woodcutters, fisheries and mines.");
            break;
        }
    }
    void fallback(Object tool,PlacableMulti p) throws ReflectiveOperationException {
        PLACER_TYPE vanilla=PLACER_TYPE.SQUARE;
        if(!p.canBePlacedAs(vanilla)) {
            for(var candidate:PLACER_TYPE.all) {
                if(candidate!=BrushRegistration.installed() && p.canBePlacedAs(candidate)) {
                    vanilla=candidate;
                    break;
                }
            }
        }
        type.set(tool,vanilla);
        previous.set(p,vanilla);
    }
    @SuppressWarnings("unchecked")
    ArrayList<RENDEROBJ> renders(ToolManager m) throws ReflectiveOperationException {
        return (ArrayList<RENDEROBJ>)renders.get(m);
    }
}
