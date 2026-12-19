package smartfill.core;

public enum Production {
    FARM(75,70,12,true), INDOOR_FARM(0,20,12,true),
    PASTURE(75,50,12,true), INDOOR_PASTURE(0,20,12,true),
    WOODCUTTER(100,50,12,true), FISHERY(0,0,12,true), MINE(0,0,12,true);

    private final Profile defaults;
    Production(int quality,int moisture,int radius,boolean mountainOnly) {
        defaults=new Profile(quality,moisture,radius,mountainOnly);
    }
    public Profile defaults() { return defaults; }
    public int maxQuality() {
        return switch(this) {
            case FARM,PASTURE -> SoilLevels.MAX;
            case WOODCUTTER,MINE -> 100;
            case INDOOR_FARM,INDOOR_PASTURE,FISHERY -> 0;
        };
    }
    public Profile normalize(Profile p) {
        int quality=this==MINE?MineMode.fromQuality(p.quality()).quality():Math.clamp(p.quality(),0,maxQuality());
        return new Profile(quality,p.moisture(),p.radius(),p.mountainOnly());
    }
    /** Primary quality is production-specific; moisture is a percentage. */
    public record Profile(int quality,int moisture,int radius,boolean mountainOnly) {
        public Profile {
            if(quality<0||quality>200||moisture<0||moisture>300||radius<1||radius>55)
                throw new IllegalArgumentException("Invalid Smart Fill profile");
        }
    }
}
