package smartfill.core;

import java.nio.file.Files;
import java.util.HashSet;
import static smartfill.core.FloodSearch.*;
import static smartfill.core.FloodSearch.Tile.*;

public final class CoreTest {
    private static int cases;
    static void check(boolean b,String description) {
        if(!b) throw new AssertionError(description);
        cases++;
    }
    private static Request req(int x,int y,int radius) { return new Request(15,15,x,y,radius,0,null,2047,55); }
    public static void main(String[] args) throws Exception {
        check(Production.INDOOR_PASTURE.defaults().moisture()==20,"indoor pasture starts at 20% moisture");
        check(Production.INDOOR_FARM.defaults().moisture()==20,"indoor farm starts at 20% moisture");
        indoorTerrain();
        var all=search(req(7,7,3),(x,y)->ELIGIBLE);
        check(all.size()==29,"radius 3 circle");
        check(new HashSet<>(all).size()==all.size(),"no duplicates");
        check(search(req(0,0,3),(x,y)->ELIGIBLE).size()==11,"map corner");
        check(search(req(7,7,3),(x,y)->x==7?BLOCKED:ELIGIBLE).isEmpty(),"bad start");
        var wall=search(req(5,7,5),(x,y)->x==7?BLOCKED:ELIGIBLE);
        check(wall.stream().noneMatch(p->p.x()>=7),"never cross unsuitable wall");
        var hole=search(req(7,7,3),(x,y)->x==8&&y==7?BLOCKED:ELIGIBLE);
        check(hole.size()==28 && hole.contains(new Point(9,7)),"go around unsuitable cell");
        var diagonal=search(req(7,7,3),(x,y)->x==y?ELIGIBLE:BLOCKED);
        check(diagonal.size()==1,"diagonal is not connected");
        check(search(new Request(15,15,7,7,6,0,null,5,55),(x,y)->ELIGIBLE).size()==5,"size limit");
        var existing=search(new Request(15,15,7,7,3,3,new Bounds(6,7,8,7),7,55),
            (x,y)->y==7&&x>=6&&x<=8?EXISTING:ELIGIBLE);
        check(existing.size()==4 && existing.stream().noneMatch(p->p.y()==7&&p.x()>=6&&p.x()<=8),"existing room count");
        // A selected cell can be an anchor/bridge even if it is now below the filters.
        var existingStrip=roomTiles((x,y)->y==7&&x>=7&&x<=9,
            (x,y)->y==7&&x==10,(x,y)->y==7&&x==10);
        var extended=search(new Request(15,15,7,7,3,3,new Bounds(7,7,9,7),10,55),existingStrip);
        check(extended.equals(java.util.List.of(new Point(10,7))),"filled seed crosses existing cells with stricter filters");
        // New unsuitable tiles are still barriers, and native placement restrictions still apply.
        var blocked=roomTiles((x,y)->x==7&&y==7,(x,y)->y==7&&x>=9,(x,y)->true);
        check(search(new Request(15,15,7,7,4,1,new Bounds(7,7,7,7),10,55),blocked).isEmpty(),
            "cannot jump an unselected unsuitable cell");
        var occupied=roomTiles((x,y)->x==7&&y==7,(x,y)->y==7&&x==8,(x,y)->false);
        check(search(new Request(15,15,7,7,4,1,new Bounds(7,7,7,7),10,55),occupied).isEmpty(),
            "cannot add cells blocked by vanilla placement");
        var dimension=search(new Request(15,15,7,7,5,1,new Bounds(7,7,7,7),100,3),
            (x,y)->x==7&&y==7?EXISTING:ELIGIBLE);
        var bounds=new Bounds(7,7,7,7);
        for(var p:dimension) bounds=bounds.include(p.x(),p.y());
        check(bounds.width()<=3&&bounds.height()<=3,"dimension cap");
        check(search(new Request(15,15,-1,7,3,0,null,5,55),(x,y)->ELIGIBLE).isEmpty(),"outside map");
        check(all.equals(search(req(7,7,3),(x,y)->ELIGIBLE)),"deterministic");
        check(FilterValues.snap(77,125)==75 && FilterValues.snap(78,125)==80,"snap percentages to nearest five");
        check(FilterValues.increment(75,1,125)==80 && FilterValues.increment(75,-1,125)==70,"five-point increment");
        check(FilterValues.increment(77,1,125)==82 && FilterValues.increment(77,-1,125)==72,"steps preserve custom offset");
        check(FilterValues.increment(125,1,125)==125 && FilterValues.increment(0,-1,300)==0,"step clamps at limits");
        check(FilterValues.snap(302,300)==300 && FilterValues.snap(-5,300)==0,"drag clamps");
        check(SoilLevels.increment(0,1)==40 && SoilLevels.increment(40,1)==50 && SoilLevels.increment(50,1)==75 &&
            SoilLevels.increment(75,1)==90 && SoilLevels.increment(90,1)==110,"soil follows exact game levels");
        check(SoilLevels.increment(77,1)==90 && SoilLevels.increment(77,-1)==75,"typed soil moves to adjacent game level");
        check(SoilLevels.increment(77,2)==110 && SoilLevels.increment(77,-2)==50,"multi-step soil controls");
        check(SoilLevels.increment(110,1)==110 && SoilLevels.increment(0,-1)==0,"soil steps clamp");
        check(SoilLevels.snap(72)==75 && SoilLevels.snap(86)==90 && SoilLevels.snap(100)==110,"soil drag snaps to levels");
        check(SoilLevels.snap(-5)==0 && SoilLevels.snap(125)==110,"soil drag clamps");
        check(Production.FARM.maxQuality()==110 && Production.PASTURE.maxQuality()==110,"soil cap matches game");
        check(MineMode.ANY.allows(true,0.2,0) && MineMode.ANY.allows(true,0.2,1),"any accepts both ore qualities");
        check(MineMode.MAX.allows(true,0.01,1) && !MineMode.MAX.allows(true,1,0),"max means richness, not mineral amount");
        check(!MineMode.ANY.allows(false,1,1) && !MineMode.MAX.allows(true,0,1),"wrong and absent ore excluded");
        check(MineMode.fromQuality(1)==MineMode.ANY && MineMode.fromQuality(100)==MineMode.MAX,"legacy mine profile migration");
        var temp=Files.createTempDirectory("smartfill-core-test");
        var path=temp.resolve("profiles.json");
        try {
            var store=new ProfileStore(path);
            store.load();
            check(store.get(Production.FARM).equals(Production.FARM.defaults()),"default");
            var p=new Production.Profile(90,120,35,false);
            store.put(Production.FARM,p);
            store.save();
            var restored=new ProfileStore(path);
            restored.load();
            check(restored.get(Production.FARM).equals(p),"persist profile");
            check(restored.get(Production.MINE).equals(Production.MINE.defaults()),"independent profiles");
            var settings=new BrushProfiles(restored);
            check(settings.select(Production.FARM)==13,"restore radius 35 using native size step");
            settings.observeStep(9);
            settings.quality(80);
            settings.moisture(65);
            check(settings.select(Production.MINE)==8,"mine starts at its own radius 12");
            settings.observeStep(2);
            check(settings.select(Production.FARM)==9,"return to farm radius 15");
            check(settings.profile().equals(new Production.Profile(80,65,15,false)),"farm settings remain independent");
            settings.flush();
            restored.load();
            check(restored.get(Production.MINE).radius()==3 && restored.get(Production.FARM).radius()==15,
                "UI changes survive reload");
            check(settings.select(Production.INDOOR_FARM)==8,"indoor farm has independent radius");
            settings.mountainOnly(false);
            settings.observeStep(15);
            check(settings.profile().radius()==55 && !settings.profile().mountainOnly(),"mountain toggle and maximum radius");
            check(settings.reset()==8 && settings.profile().equals(Production.INDOOR_FARM.defaults()),"reset restores only current profile");
            check(settings.select(Production.FARM)==9,"reset leaves other profiles untouched");
            settings.quality(77);
            settings.moisture(123);
            check(settings.profile().quality()==77 && settings.profile().moisture()==123,"typed filters keep exact value");
            settings.select(Production.MINE);
            check(settings.profile().quality()==0,"any is default");
            settings.quality(MineMode.MAX.quality());
            settings.flush();
            restored.load();
            check(restored.get(Production.MINE).quality()==100,"max mode persists");
            check(restored.get(Production.FARM).quality()==77 && restored.get(Production.FARM).moisture()==123,"typed values survive reload");
            settings.reset();
            check(settings.profile().quality()==0,"mine reset returns to any");
            restored.put(Production.FARM,new Production.Profile(77,123,12,true));
            check(restored.get(Production.FARM).quality()==77 && restored.get(Production.FARM).moisture()==123,"legacy percentages preserved");
            restored.put(Production.FISHERY,new Production.Profile(66,0,22,true));
            check(restored.get(Production.FISHERY).quality()==0 && restored.get(Production.FISHERY).radius()==22,
                "removed fish threshold does not affect stored radius");
            restored.put(Production.FARM,new Production.Profile(125,123,12,true));
            check(restored.get(Production.FARM).quality()==110,"old impossible soil threshold clamps");
            Files.writeString(path,"""
                {"version":1,
                 "INDOOR_PASTURE":{"quality":0,"moisture":0,"radius":35,"mountainOnly":false},
                 "INDOOR_FARM":{"quality":0,"moisture":0,"radius":8,"mountainOnly":true},
                 "FARM":{"quality":75,"moisture":0,"radius":22,"mountainOnly":true}}
                """);
            restored.load();
            check(restored.get(Production.INDOOR_PASTURE).equals(new Production.Profile(0,20,35,false)),
                "legacy indoor pasture gets new default without changing radius or toggle");
            check(restored.get(Production.INDOOR_FARM).equals(new Production.Profile(0,20,8,true)),
                "legacy indoor farm gets new default without changing radius or toggle");
            check(restored.get(Production.FARM).moisture()==0,"legacy outdoor zero moisture is preserved");
            restored.put(Production.INDOOR_PASTURE,new Production.Profile(0,0,35,false));
            restored.save();
            restored.load();
            check(restored.get(Production.INDOOR_PASTURE).moisture()==0,"explicit zero in new settings survives reload");
            Files.writeString(path,"broken");
            restored.load();
            check(restored.get(Production.FARM).equals(Production.FARM.defaults()),"recover malformed config");
        } finally { Files.deleteIfExists(path); Files.deleteIfExists(temp); }
        System.out.println("Core tests passed: "+cases);
    }

    private static void indoorTerrain() {
        var pasture=Production.INDOOR_PASTURE;
        var farm=Production.INDOOR_FARM;
        var profile=pasture.defaults();
        TilePredicate mountain=(x,y)->x==7&&y==7;
        check(IndoorTerrain.suitable(pasture,profile,7,7,15,15,mountain,20),"mountain at exact moisture threshold");
        check(IndoorTerrain.suitable(pasture,profile,8,7,15,15,mountain,20),"orthogonal outer perimeter");
        check(IndoorTerrain.suitable(pasture,profile,8,8,15,15,mountain,20),"diagonal outer perimeter");
        check(!IndoorTerrain.suitable(pasture,profile,9,7,15,15,mountain,100),"never extend more than one tile from mountain");
        check(!IndoorTerrain.suitable(pasture,profile,7,7,15,15,mountain,19),"dry mountain rejected");
        check(!IndoorTerrain.suitable(pasture,profile,8,7,15,15,mountain,19),"dry outer perimeter rejected");
        check(!IndoorTerrain.suitable(farm,farm.defaults(),8,7,15,15,mountain,100),"mushroom farm remains mountain only");
        check(!IndoorTerrain.suitable(farm,farm.defaults(),7,7,15,15,mountain,19),"mushroom farm checks moisture");
        var any=new Production.Profile(0,20,12,false);
        check(IndoorTerrain.suitable(pasture,any,9,7,15,15,mountain,20),"toggle off permits ordinary indoor terrain");
        check(!IndoorTerrain.suitable(pasture,any,9,7,15,15,mountain,19),"toggle off still checks moisture");
        check(IndoorTerrain.suitable(farm,any,9,7,15,15,mountain,20),"mushroom toggle off permits ordinary indoor terrain");
        check(!IndoorTerrain.suitable(farm,any,9,7,15,15,mountain,19),"mushroom toggle off still checks moisture");
        TilePredicate corner=(x,y)->{
            if(x<0||y<0||x>=15||y>=15) throw new AssertionError("outside map terrain query");
            return x==1&&y==1;
        };
        check(IndoorTerrain.suitable(pasture,profile,0,0,15,15,corner,20),"diagonal mountain neighbor at map corner");
        check(!IndoorTerrain.suitable(pasture,profile,14,14,15,15,corner,20),"opposite map corner does not wrap");
        check(!IndoorTerrain.suitable(pasture,profile,-1,0,15,15,corner,20),"outside candidate rejected without terrain query");
        var eligible=roomTiles((x,y)->false,
            (x,y)->IndoorTerrain.suitable(pasture,profile,x,y,15,15,mountain,20),(x,y)->true);
        var result=search(req(7,7,4),eligible);
        check(result.size()==9 && result.contains(new Point(6,6)) && result.contains(new Point(8,8)),"single mountain has a full 3x3 footprint");
        check(search(req(7,7,1),eligible).size()==5,"radius bounds total footprint including diagonal perimeter");
        check(search(new Request(15,15,7,7,4,0,null,4,55),eligible).size()==4,"room count cap still applies");
        var blocked=roomTiles((x,y)->false,
            (x,y)->IndoorTerrain.suitable(pasture,profile,x,y,15,15,mountain,20),(x,y)->x!=8);
        check(search(req(7,7,4),blocked).size()==6,"native blockers override mountain adjacency");
        var existing=roomTiles((x,y)->x==7&&y==7,
            (x,y)->IndoorTerrain.suitable(pasture,profile,x,y,15,15,mountain,x==7&&y==7?0:20),(x,y)->true);
        check(search(new Request(15,15,7,7,4,1,new Bounds(7,7,7,7),20,55),existing).size()==8,
            "existing dry seed still expands into qualifying perimeter");
        TilePredicate twoNear=(x,y)->y==7&&(x==4||x==7);
        var near=roomTiles((x,y)->false,
            (x,y)->IndoorTerrain.suitable(pasture,profile,x,y,15,15,twoNear,20),(x,y)->true);
        check(search(req(4,7,6),near).size()==18,"one-tile perimeters can connect nearby mountains");
        TilePredicate twoFar=(x,y)->y==7&&(x==4||x==8);
        var far=roomTiles((x,y)->false,
            (x,y)->IndoorTerrain.suitable(pasture,profile,x,y,15,15,twoFar,20),(x,y)->true);
        check(search(req(4,7,6),far).size()==9,"cannot cross a gap beyond the mountain perimeter");
        TilePredicate notch=(x,y)->x>=5&&x<=9&&y>=5&&y<=9&&!(x==7&&y<=6);
        var concave=roomTiles((x,y)->false,
            (x,y)->IndoorTerrain.suitable(pasture,profile,x,y,15,15,notch,20),(x,y)->true);
        var filled=search(req(7,7,6),concave);
        check(filled.size()==49 && filled.contains(new Point(7,5)),"concave mountain notch can naturally be filled");
        check(filled.equals(search(req(7,7,6),concave)),"mountain preview is deterministic");
    }
}



