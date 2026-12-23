package smartfill.core;

import java.io.IOException;
import java.nio.file.*;
import java.util.EnumMap;
import java.util.regex.Pattern;
import smartfill.core.Production.Profile;

/** Independent of saves. Own versioned, fixed-schema JSON; ignore invalid individual profiles. */
public final class ProfileStore {
    private final Path path;
    private final EnumMap<Production,Profile> profiles=new EnumMap<>(Production.class);
    private static final Pattern VERSION=Pattern.compile("\\\"version\\\"\\s*:\\s*(\\d+)");
    private static final Pattern ENTRY=Pattern.compile(
        "\"([A-Z_]+)\"\\s*:\\s*\\{\\s*\"quality\"\\s*:\\s*(\\d+)\\s*,\\s*\"moisture\"\\s*:\\s*(\\d+)\\s*,\\s*(?:\"radius\"\\s*:\\s*\\d+\\s*,\\s*)?\"mountainOnly\"\\s*:\\s*(true|false)\\s*(?:,\\s*\"enabled\"\\s*:\\s*(true|false)\\s*)?\\}");
    public ProfileStore(Path path) { this.path=path; }
    public Profile get(Production kind) { return profiles.getOrDefault(kind,kind.defaults()); }
    public void put(Production kind,Profile p) { profiles.put(kind,kind.normalize(p)); }
    public void load() throws IOException {
        profiles.clear();
        if(!Files.exists(path)) return;
        String json=Files.readString(path);
        var version=VERSION.matcher(json);
        String schema=version.find()?version.group(1):"";
        var m=ENTRY.matcher(json);
        while(m.find()) {
            try {
                var kind=Production.valueOf(m.group(1));
                // The first DEV build stored an upper bound, which cannot serve as a minimum.
                if(kind==Production.BUILDING && schema.equals("2")) continue;
                int moisture=Integer.parseInt(m.group(3));
                // In 0.3.0 these indoor moisture values had no UI and defaulted to zero.
                if(schema.equals("1")&&moisture==0&&(kind==Production.INDOOR_FARM||kind==Production.INDOOR_PASTURE))
                    moisture=kind.defaults().moisture();
                put(kind,new Profile(Integer.parseInt(m.group(2)),moisture,
                    Boolean.parseBoolean(m.group(4)),schema.equals("4") && Boolean.parseBoolean(m.group(5))));
            } catch(IllegalArgumentException ignored) { /* default for corrupt/unknown profile */ }
        }
    }
    public void save() throws IOException {
        var absolute=path.toAbsolutePath();
        Files.createDirectories(absolute.getParent());
        var json=new StringBuilder("{\n  \"version\": 4");
        for(var kind:Production.values()) {
            var p=get(kind);
            json.append(",\n  \"").append(kind.name()).append("\": {\"quality\": ")
                .append(p.quality()).append(", \"moisture\": ").append(p.moisture())
                .append(", \"mountainOnly\": ")
                .append(p.mountainOnly()).append(", \"enabled\": ").append(p.enabled()).append('}');
        }
        json.append("\n}\n");
        Path tmp=Files.createTempFile(absolute.getParent(),"smartfill-",".tmp");
        try {
            Files.writeString(tmp,json);
            try { Files.move(tmp,absolute,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
            catch(AtomicMoveNotSupportedException e) { Files.move(tmp,absolute,StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(tmp); }
    }
}
