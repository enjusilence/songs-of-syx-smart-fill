package smartfill.core;

/** Game ore richness is binary; mineral amount is a separate value. */
public enum MineMode {
    ANY(0), MAX(100);
    private final int quality;
    MineMode(int quality) { this.quality=quality; }
    public int quality() { return quality; }
    // Preserve the saved schema; old numeric filters migrate to Any except 100%.
    public static MineMode fromQuality(int quality) { return quality==100?MAX:ANY; }
    public boolean allows(boolean matchingMineral,double amount,double richness) {
        return matchingMineral && amount>0 && (this==ANY || richness>=1);
    }
}
