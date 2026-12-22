package smartfill.core;

/** Drag snaps to five-point intervals; incremental controls keep the typed offset. */
public final class FilterValues {
    public static final int STEP=5;
    private FilterValues() {}
    public static boolean allowsFoundation(double foundation,int minimum) {
        return Math.round(foundation*100)>=minimum;
    }
    public static int snap(int value,int max) {
        return Math.clamp(((Math.clamp(value,0,max)+STEP/2)/STEP)*STEP,0,max);
    }
    public static int increment(int value,int delta,int max) {
        return (int)Math.clamp((long)value+(long)delta*STEP,0,max);
    }
}
