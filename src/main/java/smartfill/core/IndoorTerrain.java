package smartfill.core;

/** Terrain and moisture policy for indoor agriculture, independent of game state. */
public final class IndoorTerrain {
    private IndoorTerrain() {}

    public static boolean suitable(Production kind,Production.Profile profile,int x,int y,int width,int height,
                                   FloodSearch.TilePredicate mountain,double moisturePercent) {
        if(x<0||y<0||x>=width||y>=height||moisturePercent<profile.moisture()) return false;
        if(!profile.mountainOnly()||mountain.test(x,y)) return true;
        if(kind!=Production.INDOOR_PASTURE) return false;
        // The entire pasture footprint may extend one tile from mountain terrain.
        for(int ny=Math.max(0,y-1);ny<=Math.min(height-1,y+1);ny++) {
            for(int nx=Math.max(0,x-1);nx<=Math.min(width-1,x+1);nx++) {
                if((nx!=x||ny!=y)&&mountain.test(nx,ny)) return true;
            }
        }
        return false;
    }
}
