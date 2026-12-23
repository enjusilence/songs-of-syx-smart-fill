package smartfill.core;

public enum Production {
    FARM(75,70,true), INDOOR_FARM(0,20,true),
    PASTURE(75,50,true), INDOOR_PASTURE(0,20,true),
    WOODCUTTER(100,50,true), FISHERY(0,0,true), MINE(0,0,true),
    BUILDING(67,0,false);

    private final Profile defaults;
    Production(int quality,int moisture,boolean mountainOnly) {
        defaults=new Profile(quality,moisture,mountainOnly);
    }
    public Profile defaults() { return defaults; }
    public int maxQuality() {
        return switch(this) {
            case FARM,PASTURE -> TerrainLevels.SOIL.max();
            case BUILDING -> TerrainLevels.FOUNDATION.max();
            case WOODCUTTER,MINE -> 100;
            case INDOOR_FARM,INDOOR_PASTURE,FISHERY -> 0;
        };
    }
    public Profile normalize(Profile p) {
        int quality=switch(this) {
            case MINE -> MineMode.fromQuality(p.quality()).quality();
            case BUILDING -> TerrainLevels.FOUNDATION.ceiling(p.quality());
            default -> Math.clamp(p.quality(),0,maxQuality());
        };
        return new Profile(quality,p.moisture(),p.mountainOnly(),p.enabled());
    }
    /** Primary quality is production-specific; moisture is a percentage. */
    public record Profile(int quality,int moisture,boolean mountainOnly,boolean enabled) {
        public Profile(int quality,int moisture,boolean mountainOnly) {
            this(quality,moisture,mountainOnly,false);
        }
        public Profile withEnabled(boolean enabled) {
            return new Profile(quality,moisture,mountainOnly,enabled);
        }
        public Profile {
            if(quality<0||quality>200||moisture<0||moisture>300)
                throw new IllegalArgumentException("Invalid Smart Fill profile");
        }
    }
}
