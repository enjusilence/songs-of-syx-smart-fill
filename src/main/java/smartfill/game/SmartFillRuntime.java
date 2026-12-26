package smartfill.game;

import java.lang.reflect.Field;
import java.io.IOException;
import init.paths.PATHS;
import settlement.main.SETT;
import settlement.room.main.Room;
import settlement.room.main.RoomBlueprintImp;
import settlement.room.main.placement.PLACEMENT;
import settlement.room.main.placement.RoomPlacer;
import settlement.room.food.farm.ROOM_FARM;
import settlement.room.food.fish.ROOM_FISHERY;
import settlement.room.food.pasture.ROOM_PASTURE;
import settlement.room.industry.mine.ROOM_MINE;
import settlement.room.industry.woodcutter.ROOM_WOODCUTTER;
import snake2d.util.datatypes.AREA;
import snake2d.util.map.MAP_SETTER;
import smartfill.core.FilterValues;
import smartfill.core.FloodSearch;
import smartfill.core.ShapeFilter;
import smartfill.core.IndoorTerrain;
import smartfill.core.BrushProfiles;
import smartfill.core.Production;
import smartfill.core.MineMode;
import smartfill.core.ProfileStore;
import view.main.VIEW;


/** Adapter from game state to the pure search. Only contributes preview tiles. */
public final class SmartFillRuntime {

    private static BrushProfiles profiles;
    private static Field instanceField;
    private SmartFillRuntime() {}
    static void loadProfiles() {
        var store=new ProfileStore(PATHS.local().SETTINGS.get().resolve(BuildFlavor.settingsFileName()));
        profiles=new BrushProfiles(store);
        try { store.load(); }
        catch(IOException e) { System.err.println("Smart Fill: cannot load settings: "+e); }
    }

    static BrushProfiles profiles() { return profiles; }
    static Production kind(RoomBlueprintImp blue) {
        if(blue instanceof ROOM_FARM) return blue.constructor().mustBeIndoors()?Production.INDOOR_FARM:Production.FARM;
        if(blue instanceof ROOM_PASTURE) return blue.constructor().mustBeIndoors()?Production.INDOOR_PASTURE:Production.PASTURE;
        if(blue instanceof ROOM_WOODCUTTER) return Production.WOODCUTTER;
        if(blue instanceof ROOM_FISHERY) return Production.FISHERY;
        if(blue instanceof ROOM_MINE) return Production.MINE;
        if(blue!=null && blue.constructor()!=null && blue.constructor().usesArea()
            && blue.constructor().isHeavy()) return Production.BUILDING;
        return null;
    }
    private static boolean suitable(Production kind,Production.Profile p,RoomBlueprintImp blue,int x,int y) {
        var g=SETT.GROUND();
        return switch(kind) {
            case FARM,PASTURE -> g.MAP.get(x,y).farm*100>=p.quality() && g.MOISTURE_TOT.get(x,y)*100>=p.moisture();
            case WOODCUTTER -> (g.types.FOREST.is(x,y)?100:g.MAP.get(x,y).vegitation*25)>=p.quality()
                && g.MOISTURE_TOT.get(x,y)*100>=p.moisture();
            case INDOOR_FARM,INDOOR_PASTURE -> IndoorTerrain.suitable(kind,p,x,y,SETT.TWIDTH,SETT.THEIGHT,
                SETT.TERRAIN().MOUNTAIN::isMountain,g.MOISTURE_TOT.get(x,y)*100);
            case BUILDING -> FilterValues.allowsFoundation(SETT.ENV().foundation.get(x,y),p.quality());
            case FISHERY -> SETT.TERRAIN().WATER.SHALLOW.is(x,y);
            case MINE -> MineMode.fromQuality(p.quality()).allows(
                SETT.MINERALS().getter.get(x,y)==((ROOM_MINE)blue).minable,
                SETT.MINERALS().amountD.get(x,y),SETT.MINERALS().value.get(x,y));
        };
    }
    private static FloodSearch.Bounds existingBounds(RoomPlacer placer) throws ReflectiveOperationException {
        if(instanceField==null) {
            instanceField=RoomPlacer.class.getDeclaredField("instance");
            instanceField.setAccessible(true);
        }
        var rect=((AREA)instanceField.get(placer)).body();
        return new FloodSearch.Bounds(rect.x1(),rect.y1(),rect.x2()-1,rect.y2()-1);
    }
    static boolean canPlace(RoomPlacer placer,int x,int y) {
        var blue=placer.blueprint();
        return PLACEMENT.placable(x,y,blue,placer.buildOnWalls.is())==null &&
            blue.constructor().placable(x,y,null,null)==null;
    }
    private static FloodSearch.Tiles roomTiles(RoomPlacer placer,Production kind,Production.Profile profile) {
        var blue=placer.blueprint();
        return FloodSearch.roomTiles(SETT.ROOMS().placement.embryo::is,(x,y)->suitable(kind,profile,blue,x,y),
            (x,y)->canPlace(placer,x,y));
    }

    static java.util.List<FloodSearch.Point> select(RoomPlacer placer,Production kind,
            Production.Profile profile,AREA area) throws ReflectiveOperationException {
        int count=placer.size();
        var existing=count==0?null:existingBounds(placer);
        var r=area.body();
        var shape=new FloodSearch.Bounds(Math.max(0,r.x1()),Math.max(0,r.y1()),
            Math.min(SETT.TWIDTH,r.x2())-1,Math.min(SETT.THEIGHT,r.y2())-1);
        return ShapeFilter.select(shape,area::is,roomTiles(placer,kind,profile),count,existing,
            Room.MAX_SIZE-1,Room.MAX_DIM);
    }

    public static void paint(int x,int y,int size,MAP_SETTER area) {
        if(profiles==null || VIEW.current()!=VIEW.s()) return;
        var placement=SETT.ROOMS().placement;
        var placer=placement.placer;
        if(VIEW.s().tools.placer.getCurrent()!=placer.area()) return;
        var blue=placer.blueprint();
        var kind=kind(blue);
        if(kind==null) return;
        var profile=profiles.profile(kind);
        int diameter=Math.clamp(size,0,15)+1;
        int count=placer.size();
        FloodSearch.Bounds bounds;
        try { bounds=count==0?null:existingBounds(placer); }
        catch(ReflectiveOperationException e) { return; }
        var request=new FloodSearch.Request(SETT.TWIDTH,SETT.THEIGHT,x,y,diameter,count,bounds,Room.MAX_SIZE-1,Room.MAX_DIM);
        var tiles=roomTiles(placer,kind,profile);
        for(var point:FloodSearch.search(request,tiles)) area.set(point.x(),point.y());
    }
}
