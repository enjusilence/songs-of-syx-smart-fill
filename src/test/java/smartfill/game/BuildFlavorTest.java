package smartfill.game;

/** Run once from unmarked classes and once from the packaged DEV JAR. */
public final class BuildFlavorTest {
    public static void main(String[] args) {
        String actual=BuildFlavor.settingsFileName();
        if(!args[0].equals(actual)) throw new AssertionError("Expected settings file "+args[0]+", got "+actual);
        System.out.println("Settings isolation: PASS ("+actual+")");
    }
}
