package smartfill.game;

/** Release and development builds use independent local settings files. */
final class BuildFlavor {
    private BuildFlavor() {}

    static String settingsFileName() {
        return isDev()?"SmartFillDev.json":"SmartFill.json";
    }

    static boolean isDev() {
        try(var marker=BuildFlavor.class.getResourceAsStream("/smartfill/dev-build")) {
            return marker!=null;
        } catch(java.io.IOException e) {
            throw new java.io.UncheckedIOException("Cannot read Smart Fill build marker",e);
        }
    }
}
