package smartfill.game;

import java.lang.reflect.Modifier;
import snake2d.util.datatypes.AREA;
import snake2d.util.map.MAP_SETTER;
import settlement.room.main.placement.RoomPlacer;
import view.tool.PLACER_TYPE;
import view.tool.PlacableMulti;

final class NativeFilterProbe {
    static void verifyAbi() throws Exception {
        var tool=Class.forName("view.tool.PlacableMultiTool",false,NativeFilterProbe.class.getClassLoader());
        var area=tool.getDeclaredField("a").getType();
        assert tool.getDeclaredField("placable").getType()==PlacableMulti.class;
        assert tool.getDeclaredField("type").getType()==PLACER_TYPE.class;
        assert area.getDeclaredField("set").getType()==MAP_SETTER.class;
        area.getDeclaredMethod("clear");
        var room=RoomPlacer.class.getDeclaredField("placerArea").getType();
        assert !Modifier.isFinal(room.getModifiers());
        room.getDeclaredMethod("isPlacable",int.class,int.class,AREA.class,PLACER_TYPE.class);
        room.getDeclaredMethod("finishChecking",AREA.class);
        assert !Modifier.isFinal(room.getDeclaredMethod("isPlacable",AREA.class,PLACER_TYPE.class).getModifiers());
        assert NativeFilterHook.constructor().type().returnType().getSuperclass()==room;
        for(int i=0;i<9;i++) {
            var type=PLACER_TYPE.all.get(i);
            assert NativeFilterHook.vanilla(type);
            compareShape(type);
        }
        assert !NativeFilterHook.vanilla(BrushRegistration.installed());
        assert !NativeFilterHook.vanilla(null);
        var empty=NativeFilterHook.selectionProblem(0);
        assert empty!=null && empty.length()>0:"Empty preview needs an area error before the renderer reads a tile error";
        assert NativeFilterHook.selectionProblem(1)==null:"Keep nonempty selections placeable";
        System.out.println("Native filter ABI: PASS (9 brush identities)");
    }

    private static void compareShape(PLACER_TYPE type) throws Exception {
        // Ellipse reads live keyboard modifiers. Exercise it and specialFill in the game.
        if(type==PLACER_TYPE.FILL || type==PLACER_TYPE.OVAL || type==PLACER_TYPE.OVAL_HOLLOW) return;
        var paint=PLACER_TYPE.class.getDeclaredMethod("paint",int.class,int.class,int.class,int.class,int.class,MAP_SETTER.class);
        paint.setAccessible(true);
        var shape=new java.util.HashSet<smartfill.core.FloodSearch.Point>();
        MAP_SETTER set=new MAP_SETTER() {
            public MAP_SETTER set(int i) { throw new AssertionError("index"); }
            public MAP_SETTER set(int x,int y) { shape.add(new smartfill.core.FloodSearch.Point(x,y)); return this; }
        };
        paint.invoke(type,10,10,28,21,5,set);
        assert !shape.isEmpty();
        var result=smartfill.core.ShapeFilter.select(new smartfill.core.FloodSearch.Bounds(0,0,45,45),
            (x,y)->shape.contains(new smartfill.core.FloodSearch.Point(x,y)),
            (x,y)->x%2==0?smartfill.core.FloodSearch.Tile.ELIGIBLE:smartfill.core.FloodSearch.Tile.BLOCKED,0,null,2047,55);
        shape.removeIf(p->p.x()%2!=0);
        assert new java.util.HashSet<>(result).equals(shape):type;
    }
}
