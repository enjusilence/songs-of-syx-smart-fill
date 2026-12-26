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
    private static Request req(int x,int y,int radius) { return new Request(15,15,x,y,2*radius+1,0,null,2047,55); }
    public static void main(String[] args) throws Exception {
        check(Production.INDOOR_PASTURE.defaults().moisture()==20,"indoor pasture starts at 20% moisture");
        check(Production.INDOOR_FARM.defaults().moisture()==20,"indoor farm starts at 20% moisture");
        indoorTerrain();
        var mask=new PreviewMask();
        mask.capture(5,7,10,10,(x,y)->x!=6);
        mask.subtract((x,y)->x==5,(x,y)->x==7,(x,y)->x!=9);
        check(mask.at(5,8)==PreviewMask.NONE,"accepted tile remains native");
        check(mask.at(6,8)==PreviewMask.NONE,"preserve holes in native brush");
        check(mask.at(7,8)==PreviewMask.NONE,"existing tiles stay visible");
        check(mask.at(8,8)==PreviewMask.NONE,"no grid on filtered interior");
        check(mask.at(8,7)==PreviewMask.GHOST,"filtered perimeter");
        check(mask.contains(7,8) && mask.contains(8,8) && mask.contains(9,8),
            "existing, filtered and invalid neighbors share the brush outline");
        check(!mask.contains(6,8) && mask.contains(5,8),"preserve holes and accepted neighbors");
        check(mask.at(9,8)==PreviewMask.INVALID,"native restriction");
        mask.capture(0,0,1,1,(x,y)->true);
        mask.subtract((x,y)->false,(x,y)->false,(x,y)->true);
        check(mask.at(0,0)==PreviewMask.GHOST,"fully rejected single tile");
        check(mask.at(-1,0)==0 && mask.at(1,0)==0 && mask.at(0,1)==0 && mask.at(0,-1)==0,"clear border on resize");
        mask.capture(0,0,5,5,(x,y)->inBrush(x-2,y-2,5));
        var connected=search(new Request(5,5,2,2,5,0,null,25,5),(x,y)->x==3?BLOCKED:ELIGIBLE);
        mask.subtract((x,y)->connected.contains(new Point(x,y)),(x,y)->false,(x,y)->true);
        check(mask.at(2,2)==0 && mask.at(3,2)==0 && mask.at(4,2)==PreviewMask.GHOST,
            "disconnected brush shows only its perimeter");
        check(mask.at(3,0)==PreviewMask.GHOST && mask.contains(2,0),"join to accepted perimeter");
        check(mask.at(1,1)==PreviewMask.NONE,"no inner lines on accepted cells");
        check(mask.at(0,0)==0,"round brush corners remain clear");
        mask.capture(0,0,5,5,(x,y)->true);
        mask.subtract((x,y)->false,(x,y)->false,(x,y)->x<2);
        for(int y=0;y<5;y++) for(int x=0;x<5;x++) {
            boolean border=x==0 || x==4 || y==0 || y==4;
            check(mask.at(x,y)==(!border?PreviewMask.NONE:x<2?PreviewMask.GHOST:PreviewMask.INVALID),
                "no inner lines across red and gray");
        }
        check(FilterValues.allowsFoundation(1,100) && !FilterValues.allowsFoundation(2.0/3,100),"best foundation only");
        check(FilterValues.allowsFoundation(2.0/3,67) && !FilterValues.allowsFoundation(1.0/3,34),"whole percentages");
        check(FilterValues.allowsFoundation(0.5,50) && !FilterValues.allowsFoundation(0.5,51),"rock threshold inclusive");
        check(Production.BUILDING.defaults().quality()==67,"default foundation minimum");
        var foundation=TerrainLevels.FOUNDATION;
        int[] tiers={0,33,50,67,100};
        for(int i=0;i<tiers.length;i++) {
            int tier=tiers[i];
            check(foundation.increment(tier,1)==tiers[Math.min(i+1,4)],"next foundation tier");
            check(foundation.increment(tier,-1)==tiers[Math.max(i-1,0)],"previous foundation tier");
            check(foundation.snap(tier)==tier,"stable slider position");
        }
        check(foundation.snap(40)==33 && foundation.snap(66)==67 && foundation.snap(85)==100,"nearest tier on drag");
        for(int minimum=0;minimum<=100;minimum++) {
            var profile=Production.BUILDING.normalize(new Production.Profile(minimum,0,false));
            for(double tile:new double[]{0,1.0/3,0.5,2.0/3,1})
                check(FilterValues.allowsFoundation(tile,minimum)==FilterValues.allowsFoundation(tile,profile.quality()),
                    "unchanged eligible tiles after normalization");
        }
        check(search(new Request(15,15,0,0,2,0,null,2047,55),(x,y)->ELIGIBLE).size()==1,"even brush clipped at origin");
        check(search(new Request(15,15,14,14,2,0,null,2047,55),(x,y)->ELIGIBLE).size()==4,"even brush offset at far corner");
        var all=search(req(7,7,3),(x,y)->ELIGIBLE);
        check(all.size()==37,"radius 3 circle");
        check(new HashSet<>(all).size()==all.size(),"no duplicates");
        check(search(req(0,0,3),(x,y)->ELIGIBLE).size()==13,"map corner");
        check(search(req(7,7,3),(x,y)->x==7?BLOCKED:ELIGIBLE).isEmpty(),"bad start");
        var wall=search(req(5,7,5),(x,y)->x==7?BLOCKED:ELIGIBLE);
        check(wall.stream().noneMatch(p->p.x()>=7),"never cross unsuitable wall");
        var hole=search(req(7,7,3),(x,y)->x==8&&y==7?BLOCKED:ELIGIBLE);
        check(hole.size()==36 && hole.contains(new Point(9,7)),"go around unsuitable cell");
        var diagonal=search(req(7,7,3),(x,y)->x==y?ELIGIBLE:BLOCKED);
        check(diagonal.size()==1,"diagonal is not connected");
        check(search(new Request(15,15,7,7,13,0,null,5,55),(x,y)->ELIGIBLE).size()==5,"size limit");
        var existing=search(new Request(15,15,7,7,7,3,new Bounds(6,7,8,7),7,55),
            (x,y)->y==7&&x>=6&&x<=8?EXISTING:ELIGIBLE);
        check(existing.size()==4 && existing.stream().noneMatch(p->p.y()==7&&p.x()>=6&&p.x()<=8),"existing room count");
        // A selected cell can be an anchor/bridge even if it is now below the filters.
        var existingStrip=roomTiles((x,y)->y==7&&x>=7&&x<=9,
            (x,y)->y==7&&x==10,(x,y)->y==7&&x==10);
        var extended=search(new Request(15,15,7,7,7,3,new Bounds(7,7,9,7),10,55),existingStrip);
        check(extended.equals(java.util.List.of(new Point(10,7))),"filled seed crosses existing cells with stricter filters");
        // New unsuitable tiles are still barriers, and native placement restrictions still apply.
        var blocked=roomTiles((x,y)->x==7&&y==7,(x,y)->y==7&&x>=9,(x,y)->true);
        check(search(new Request(15,15,7,7,9,1,new Bounds(7,7,7,7),10,55),blocked).isEmpty(),
            "cannot jump an unselected unsuitable cell");
        var occupied=roomTiles((x,y)->x==7&&y==7,(x,y)->y==7&&x==8,(x,y)->false);
        check(search(new Request(15,15,7,7,9,1,new Bounds(7,7,7,7),10,55),occupied).isEmpty(),
            "cannot add cells blocked by vanilla placement");
        var dimension=search(new Request(15,15,7,7,11,1,new Bounds(7,7,7,7),100,3),
            (x,y)->x==7&&y==7?EXISTING:ELIGIBLE);
        var bounds=new Bounds(7,7,7,7);
        for(var p:dimension) bounds=bounds.include(p.x(),p.y());
        check(bounds.width()<=3&&bounds.height()<=3,"dimension cap");
        check(search(new Request(15,15,-1,7,7,0,null,5,55),(x,y)->ELIGIBLE).isEmpty(),"outside map");
        check(all.equals(search(req(7,7,3),(x,y)->ELIGIBLE)),"deterministic");
        check(FilterValues.snap(77,125)==75 && FilterValues.snap(78,125)==80,"snap percentages to nearest five");
        check(FilterValues.increment(75,1,125)==80 && FilterValues.increment(75,-1,125)==70,"five-point increment");
        check(FilterValues.increment(77,1,125)==82 && FilterValues.increment(77,-1,125)==72,"steps preserve custom offset");
        check(FilterValues.increment(125,1,125)==125 && FilterValues.increment(0,-1,300)==0,"step clamps at limits");
        check(FilterValues.snap(302,300)==300 && FilterValues.snap(-5,300)==0,"drag clamps");
        check(TerrainLevels.SOIL.increment(0,1)==40 && TerrainLevels.SOIL.increment(40,1)==50 && TerrainLevels.SOIL.increment(50,1)==75 &&
            TerrainLevels.SOIL.increment(75,1)==90 && TerrainLevels.SOIL.increment(90,1)==110,"soil follows exact game levels");
        check(TerrainLevels.SOIL.increment(77,1)==90 && TerrainLevels.SOIL.increment(77,-1)==75,"typed soil moves to adjacent game level");
        check(TerrainLevels.SOIL.increment(77,2)==110 && TerrainLevels.SOIL.increment(77,-2)==50,"multi-step soil controls");
        check(TerrainLevels.SOIL.increment(110,1)==110 && TerrainLevels.SOIL.increment(0,-1)==0,"soil steps clamp");
        check(TerrainLevels.SOIL.snap(72)==75 && TerrainLevels.SOIL.snap(86)==90 && TerrainLevels.SOIL.snap(100)==110,"soil drag snaps to levels");
        check(TerrainLevels.SOIL.snap(-5)==0 && TerrainLevels.SOIL.snap(125)==110,"soil drag clamps");
        check(Production.FARM.maxQuality()==110 && Production.PASTURE.maxQuality()==110,"soil cap matches game");
        check(MineMode.ANY.allows(true,0.2,0) && MineMode.ANY.allows(true,0.2,1),"any accepts both ore qualities");
        check(MineMode.MAX.allows(true,0.01,1) && !MineMode.MAX.allows(true,1,0),"max means richness, not mineral amount");
        check(!MineMode.ANY.allows(false,1,1) && !MineMode.MAX.allows(true,0,1),"wrong and absent ore excluded");
        check(MineMode.fromQuality(1)==MineMode.ANY && MineMode.fromQuality(100)==MineMode.MAX,"legacy mine profile migration");
        filterDisconnectedShape();
        shapeLimits();
        filterProfiles();
        var temp=Files.createTempDirectory("smartfill-core-test");
        var path=temp.resolve("profiles.json");
        try {
            var store=new ProfileStore(path);
            store.load();
            check(store.get(Production.FARM).equals(Production.FARM.defaults()),"default");
            var p=new Production.Profile(90,120,false);
            store.put(Production.FARM,p);
            store.save();
            var restored=new ProfileStore(path);
            restored.load();
            check(restored.get(Production.FARM).equals(p),"persist profile");
            check(restored.get(Production.MINE).equals(Production.MINE.defaults()),"independent profiles");
            var settings=new BrushProfiles(restored);
            settings.select(Production.FARM);
            settings.quality(80);
            settings.moisture(65);
            settings.select(Production.MINE);
            settings.select(Production.FARM);
            check(settings.profile().equals(new Production.Profile(80,65,false)),"farm settings remain independent");
            settings.select(Production.BUILDING);
            settings.quality(68);
            check(settings.profile().quality()==100,"typed minimum rounds up");
            settings.quality(0);
            check(settings.profile().quality()==0,"zero allows all ground");
            settings.quality(50);
            settings.flush();
            restored.load();
            check(settings.profile().quality()==50,"building minimum persists");
            settings.reset();
            check(settings.profile().quality()==67,"reset restores foundation minimum");
            check(restored.get(Production.FARM).quality()==80,"UI changes survive reload");
            check(!Files.readString(path).contains("radius"),"size is managed by the game");
            settings.select(Production.INDOOR_FARM);
            settings.mountainOnly(false);
            check(!settings.profile().mountainOnly(),"mountain toggle");
            settings.reset();
            check(settings.profile().equals(Production.INDOOR_FARM.defaults()),"reset restores only current profile");
            settings.select(Production.FARM);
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
            restored.put(Production.FARM,new Production.Profile(77,123,true));
            check(restored.get(Production.FARM).quality()==77 && restored.get(Production.FARM).moisture()==123,"legacy percentages preserved");
            restored.put(Production.FISHERY,new Production.Profile(66,0,true));
            check(restored.get(Production.FISHERY).quality()==0,"fishery ignores quality");
            restored.put(Production.FARM,new Production.Profile(125,123,true));
            check(restored.get(Production.FARM).quality()==110,"old impossible soil threshold clamps");
            Files.writeString(path,"""
                {"version":1,
                 "INDOOR_PASTURE":{"quality":0,"moisture":0,"radius":35,"mountainOnly":false},
                 "INDOOR_FARM":{"quality":0,"moisture":0,"radius":8,"mountainOnly":true},
                 "FARM":{"quality":75,"moisture":0,"radius":22,"mountainOnly":true}}
                """);
            restored.load();
            check(restored.get(Production.INDOOR_PASTURE).equals(new Production.Profile(0,20,false)),
                "legacy indoor pasture gets new default without changing toggle");
            check(restored.get(Production.INDOOR_FARM).equals(new Production.Profile(0,20,true)),
                "legacy indoor farm gets new default without changing toggle");
            check(restored.get(Production.FARM).moisture()==0,"legacy outdoor zero moisture is preserved");
            restored.put(Production.INDOOR_PASTURE,new Production.Profile(0,0,false));
            restored.save();
            restored.load();
            check(restored.get(Production.INDOOR_PASTURE).moisture()==0,"explicit zero in new settings survives reload");
            Files.writeString(path,"""
                {"version":2,
                 "BUILDING":{"quality":20,"moisture":0,"radius":12,"mountainOnly":false},
                 "FARM":{"quality":40,"moisture":30,"radius":1,"mountainOnly":true}}
                """);
            restored.load();
            check(restored.get(Production.BUILDING).quality()==67,"old maximum is not a minimum");
            check(restored.get(Production.FARM).equals(new Production.Profile(40,30,true)),"v2 filters survive");
            Files.writeString(path,"broken");
            restored.load();
            check(restored.get(Production.FARM).equals(Production.FARM.defaults()),"recover malformed config");
        } finally { Files.deleteIfExists(path); Files.deleteIfExists(temp); }
        System.out.println("Core tests passed: "+cases);
    }

    private static void filterDisconnectedShape() {
        var shape=new Bounds(0,0,4,1);
        Tiles tiles=(x,y)->x==0||x==3?BLOCKED:ELIGIBLE;
        var expected=java.util.List.of(new Point(1,0),new Point(2,0),new Point(4,0),
            new Point(1,1),new Point(2,1),new Point(4,1));
        check(ShapeFilter.select(shape,(x,y)->true,tiles,0,null,100,55).equals(expected),"disconnected 01101 rectangle");
        var reverse=new HashSet<Point>();
        for(int i=expected.size()-1;i>=0;i--) reverse.add(expected.get(i));
        reverse.add(new Point(1,0));
        check(ShapeFilter.select(shape,(x,y)->reverse.contains(new Point(x,y)),(x,y)->ELIGIBLE,0,null,100,55)
            .equals(expected),"reverse order and duplicates preserve mask");
        check(ShapeFilter.select(shape,(x,y)->true,tiles,0,null,2,55).equals(expected.subList(0,2)),
            "separate islands do not reset capacity");
        check(ShapeFilter.select(shape,(x,y)->false,(x,y)->{throw new AssertionError();},0,null,10,5).isEmpty(),
            "empty mask never queries terrain");
    }

    private static void shapeLimits() {
        var shape=new Bounds(0,0,99,1);
        var existing=new Bounds(0,0,0,0);
        check(ShapeFilter.select(shape,(x,y)->true,(x,y)->x==0&&y==0?EXISTING:ELIGIBLE,1,existing,2,55)
            .equals(java.util.List.of(new Point(1,0))),"existing not counted twice");
        check(ShapeFilter.select(shape,(x,y)->true,(x,y)->ELIGIBLE,1,existing,1,55).isEmpty(),"room full");
        check(ShapeFilter.select(shape,(x,y)->x==99&&y==0||x==1&&y==1,(x,y)->ELIGIBLE,1,existing,20,55)
            .equals(java.util.List.of(new Point(1,1))),"skip far tile and continue");
        check(ShapeFilter.select(shape,(x,y)->true,(x,y)->ELIGIBLE,0,null,2047,55).size()==110,"native dimension over 16");
        check(ShapeFilter.select(shape,(x,y)->x==99,(x,y)->ELIGIBLE,0,null,2047,55).size()==2,"first valid far from origin");
        check(ShapeFilter.select(new Bounds(0,0,0,1),(x,y)->true,(x,y)->ELIGIBLE,1,new Bounds(0,54,0,55),2047,55)
            .equals(java.util.List.of(new Point(0,1))),"inclusive existing height at map edge");
    }

    private static void filterProfiles() throws Exception {
        var path=Files.createTempFile("smart-filter",".json");
        try {
            var store=new ProfileStore(path);
            var ui=new BrushProfiles(store);
            for(var k:Production.values()) check(!store.get(k).enabled(),"off by default "+k);
            ui.select(Production.FARM);
            ui.enabled(true);
            ui.quality(50);
            ui.moisture(20);
            check(ui.profile().enabled(),"threshold edits keep toggle");
            ui.select(Production.PASTURE);
            check(!ui.profile().enabled(),"separate pasture state");
            ui.select(Production.FARM);
            ui.reset();
            check(ui.profile().enabled() && ui.profile().quality()==75,"reset keeps toggle");
            ui.select(Production.INDOOR_PASTURE);
            ui.enabled(true);
            ui.mountainOnly(false);
            ui.select(Production.MINE);
            ui.enabled(true);
            ui.quality(100);
            ui.flush();
            store.load();
            check(store.get(Production.FARM).enabled() && store.get(Production.MINE).enabled()
                && store.get(Production.INDOOR_PASTURE).enabled(),"flags persist after edits");
            check(!store.get(Production.PASTURE).enabled(),"independent after load");
            check(Files.readString(path).contains("\"version\": 4"),"v4");
            Files.writeString(path,"""
                {"version":3,
                 "FARM":{"quality":40,"moisture":30,"mountainOnly":true},
                 "MINE":{"quality":bad},
                 "BUILDING":{"quality":67,"moisture":0,"mountainOnly":false}}
                """);
            store.load();
            check(store.get(Production.FARM).equals(new Production.Profile(40,30,true,false)),"v3 defaults off");
            check(store.get(Production.BUILDING).equals(Production.BUILDING.defaults()),"v3 foundation");
            check(store.get(Production.MINE).equals(Production.MINE.defaults()),"bad entry isolated");
        } finally { Files.deleteIfExists(path); }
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
        var any=new Production.Profile(0,20,false);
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
        check(search(req(7,7,1),eligible).size()==9,"radius bounds total footprint including diagonal perimeter");
        check(search(new Request(15,15,7,7,9,0,null,4,55),eligible).size()==4,"room count cap still applies");
        var blocked=roomTiles((x,y)->false,
            (x,y)->IndoorTerrain.suitable(pasture,profile,x,y,15,15,mountain,20),(x,y)->x!=8);
        check(search(req(7,7,4),blocked).size()==6,"native blockers override mountain adjacency");
        var existing=roomTiles((x,y)->x==7&&y==7,
            (x,y)->IndoorTerrain.suitable(pasture,profile,x,y,15,15,mountain,x==7&&y==7?0:20),(x,y)->true);
        check(search(new Request(15,15,7,7,9,1,new Bounds(7,7,7,7),20,55),existing).size()==8,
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
