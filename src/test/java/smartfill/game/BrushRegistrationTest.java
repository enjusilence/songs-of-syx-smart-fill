package smartfill.game;

import java.util.HashSet;
import smartfill.core.FloodSearch;
import smartfill.core.FloodSearch.Point;
import snake2d.util.map.MAP_SETTER;
import view.tool.PLACER_TYPE;

public final class BrushRegistrationTest {
    private static void compareNativeBrush() throws Exception {
        var paint=PLACER_TYPE.class.getDeclaredMethod("paint",int.class,int.class,int.class,int.class,int.class,MAP_SETTER.class);
        paint.setAccessible(true);
        var expected=new HashSet<Point>();
        var area=new MAP_SETTER() {
            public MAP_SETTER set(int i) { throw new AssertionError("unexpected index"); }
            public MAP_SETTER set(int x,int y) { expected.add(new Point(x,y)); return this; }
        };
        for(int step=0;step<16;step++) {
            int diameter=step+1, side=diameter+2, center=diameter/2+1;
            expected.clear();
            paint.invoke(PLACER_TYPE.BRUSH,center,center,center,center,step,area);
            var request=new FloodSearch.Request(side,side,center,center,diameter,0,null,side*side,side);
            var actual=FloodSearch.search(request,(x,y)->FloodSearch.Tile.ELIGIBLE);
            if(!expected.equals(new HashSet<>(actual))) throw new AssertionError("native brush mismatch at diameter "+diameter);
        }
        System.out.println("Native brush footprints: PASS (16 sizes)");
    }

    public static void main(String[] args) throws Exception {
        int count=PLACER_TYPE.all.size();
        var original=PLACER_TYPE.FILL;
        var before=new PLACER_TYPE[count];
        for(int i=0;i<count;i++) before[i]=PLACER_TYPE.all.get(i);
        var brush=BrushRegistration.install();
        if(brush==original || !brush.getClass().isHidden() ||
            !brush.getClass().isNestmateOf(PLACER_TYPE.class)) throw new AssertionError("not a distinct hidden brush");
        if(PLACER_TYPE.all.size()!=count+1 || PLACER_TYPE.all.get(count)!=brush)
            throw new AssertionError("brush not appended");
        for(int i=0;i<count;i++) if(PLACER_TYPE.all.get(i)!=before[i])
            throw new AssertionError("vanilla brush changed");
        if(BrushRegistration.install()!=brush || PLACER_TYPE.all.size()!=count+1)
            throw new AssertionError("duplicate registration");
        new NativeBrushAccess();
        compareNativeBrush();
        NativeFilterProbe.verifyAbi();
        var farm=smartfill.core.Production.FARM;
        var fish=smartfill.core.Production.FISHERY;
        assert BrushUiController.panelMode(farm,false,true,false)==BrushUiController.Mode.TOGGLE;
        assert BrushUiController.panelMode(farm,false,true,true)==BrushUiController.Mode.EXPANDED;
        assert BrushUiController.panelMode(farm,true,false,false)==BrushUiController.Mode.SMART;
        assert BrushUiController.panelMode(farm,true,false,true)==BrushUiController.Mode.SMART;
        assert BrushUiController.panelMode(fish,true,false,true)==BrushUiController.Mode.NONE;
        assert BrushUiController.panelMode(fish,false,true,true)==BrushUiController.Mode.TOGGLE;
        assert BrushUiController.panelMode(farm,false,false,true)==BrushUiController.Mode.NONE;
        assert BrushUiController.panelMode(null,false,true,true)==BrushUiController.Mode.NONE;
        System.out.println("Filter panel modes: PASS");
        System.out.println("Game ABI registration: PASS ("+count+" vanilla brushes preserved, 1 new brush)");
    }
}
