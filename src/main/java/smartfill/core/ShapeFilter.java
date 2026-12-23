package smartfill.core;

import java.util.ArrayList;
import java.util.List;
import static smartfill.core.FloodSearch.*;

/** Intersect the native mask with suitable ground in the game's placement order. */
public final class ShapeFilter {
    private ShapeFilter() {}

    public static List<Point> select(Bounds shape, TilePredicate contains, Tiles tiles,
            int existingCount, Bounds existingBounds, int maxCount, int maxDimension) {
        int remaining=maxCount-existingCount;
        if(remaining<=0) return List.of();
        var result=new ArrayList<Point>();
        Bounds bounds=existingBounds;
        // Once a tile is accepted, the feasible range can only shrink.
        for(int y=shape.minY();y<=shape.maxY();y++) {
            int left=shape.minX(), right=shape.maxX();
            if(bounds!=null) {
                if(y-bounds.minY()>=maxDimension) break;
                if(bounds.maxY()-y>=maxDimension) continue;
                left=Math.max(left,bounds.maxX()-maxDimension+1);
                right=Math.min(right,bounds.minX()+maxDimension-1);
            }
            for(int x=left;x<=right;x++) {
                if(!contains.test(x,y) || tiles.at(x,y)!=Tile.ELIGIBLE) continue;
                bounds=bounds==null?new Bounds(x,y,x,y):bounds.include(x,y);
                right=Math.min(right,bounds.minX()+maxDimension-1);
                result.add(new Point(x,y));
                if(result.size()==remaining) return result;
            }
        }
        return result;
    }
}
