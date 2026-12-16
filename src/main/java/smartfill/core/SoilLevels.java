package smartfill.core;

import java.util.Arrays;

/** Farm fertility values from GroundTypes in game v0.71.95, plus 0 (unrestricted). */
public final class SoilLevels {
    private static final int[] LEVELS={0,40,50,75,90,110};
    public static final int MAX=110;
    private SoilLevels() {}

    public static int snap(int value) {
        int v=Math.clamp(value,0,MAX);
        int i=Arrays.binarySearch(LEVELS,v);
        if(i>=0) return v;
        int upper=-i-1;
        int lower=upper-1;
        return v-LEVELS[lower]<LEVELS[upper]-v?LEVELS[lower]:LEVELS[upper];
    }

    /** Move to the next or previous real level even when the user typed a value between levels. */
    public static int increment(int value,int delta) {
        int v=Math.clamp(value,0,MAX);
        if(delta==0) return v;
        int found=Arrays.binarySearch(LEVELS,v);
        long target;
        if(found>=0) {
            target=(long)found+delta;
        } else {
            int upper=-found-1;
            target=(long)upper+delta-(delta>0?1:0);
        }
        return LEVELS[(int)Math.clamp(target,0,LEVELS.length-1)];
    }
}
