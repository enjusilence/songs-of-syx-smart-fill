package settlement.room.main.placement;

import java.util.function.BiFunction;
import snake2d.util.datatypes.AREA;
import view.tool.PLACER_TYPE;

/** The native tool asks this question after painting, both for preview and for place.
 * Keep the tile overload unchanged: vanilla Fill calls it while still growing. */
final class FilteredRoomArea extends PlacerArea {
    private final BiFunction<AREA,PLACER_TYPE,CharSequence> filter;

    FilteredRoomArea(RoomPlacer placer, BiFunction<AREA,PLACER_TYPE,CharSequence> filter) {
        super(placer);
        this.filter=filter;
    }

    @Override public CharSequence isPlacable(AREA area, PLACER_TYPE type) {
        CharSequence problem=filter.apply(area,type);
        return problem!=null?problem:super.isPlacable(area,type);
    }
}
