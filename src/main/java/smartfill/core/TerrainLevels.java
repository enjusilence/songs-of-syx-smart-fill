package smartfill.core;

import java.util.Arrays;

/** Whole percentages for the game's discrete terrain values. */
public enum TerrainLevels {
    SOIL(0,40,50,75,90,110),
    FOUNDATION(0,33,50,67,100);

    private final int[] levels;
    TerrainLevels(int... levels) { this.levels=levels; }
    public int max() { return levels[levels.length-1]; }

    /** Preserve which tiles pass a typed or previously saved minimum. */
    public int ceiling(int value) {
        for(int level:levels) if(level>=value) return level;
        return max();
    }

    public int snap(int value) {
        int v=Math.clamp(value,0,max());
        int i=Arrays.binarySearch(levels,v);
        if(i>=0) return v;
        int upper=-i-1;
        int lower=upper-1;
        return v-levels[lower]<levels[upper]-v?levels[lower]:levels[upper];
    }

    /** Move to the next or previous real level even when the user typed a value between levels. */
    public int increment(int value,int delta) {
        int v=Math.clamp(value,0,max());
        if(delta==0) return v;
        int found=Arrays.binarySearch(levels,v);
        long target;
        if(found>=0) {
            target=(long)found+delta;
        } else {
            int upper=-found-1;
            target=(long)upper+delta-(delta>0?1:0);
        }
        return levels[(int)Math.clamp(target,0,levels.length-1)];
    }
}
