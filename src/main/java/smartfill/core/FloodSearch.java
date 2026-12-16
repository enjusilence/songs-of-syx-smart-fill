package smartfill.core;

import java.util.ArrayList;
import java.util.List;

/** Bounded, deterministic four-neighbor flood fill. No game state is mutated. */
public final class FloodSearch {
    private FloodSearch() {}
    public record Point(int x, int y) {}
    public record Bounds(int minX, int minY, int maxX, int maxY) {
        public Bounds include(int x, int y) {
            return new Bounds(Math.min(minX,x), Math.min(minY,y),
                Math.max(maxX,x), Math.max(maxY,y));
        }
        public int width() { return maxX-minX+1; }
        public int height() { return maxY-minY+1; }
    }
    public enum Tile { BLOCKED, ELIGIBLE, EXISTING }
    @FunctionalInterface public interface Tiles { Tile at(int x, int y); }
    @FunctionalInterface public interface TilePredicate { boolean test(int x, int y); }

    /** Room adapter: separates terrain filters, existing area, and native placement. */
    public static Tiles roomTiles(TilePredicate existing,TilePredicate suitable,TilePredicate canPlace) {
        return (x,y)-> {
            if(existing.test(x,y)) return Tile.EXISTING;
            if(!suitable.test(x,y)) return Tile.BLOCKED;
            return canPlace.test(x,y)?Tile.ELIGIBLE:Tile.BLOCKED;
        };
    }
    public record Request(int width, int height, int x, int y, int radius,
                          int existingCount, Bounds existingBounds, int maxCount, int maxDimension) {
        public Request {
            if (width <= 0 || height <= 0 || radius < 0 || radius > 256 ||
                existingCount < 0 || maxCount < 0 || maxDimension <= 0 ||
                (existingCount > 0) != (existingBounds != null))
                throw new IllegalArgumentException("Invalid flood request");
        }
    }

    public static List<Point> search(Request r, Tiles tiles) {
        if (r.x < 0 || r.x >= r.width || r.y < 0 || r.y >= r.height ||
            r.existingCount >= r.maxCount) return List.of();
        int left=Math.max(0,r.x-r.radius), right=Math.min(r.width-1,r.x+r.radius);
        int top=Math.max(0,r.y-r.radius), bottom=Math.min(r.height-1,r.y+r.radius);
        int w=right-left+1, h=bottom-top+1;
        boolean[] seen=new boolean[w*h];
        int[] queue=new int[w*h];
        int read=0, write=0;
        int start=(r.y-top)*w+r.x-left;
        seen[start]=true;
        queue[write++]=start;
        Bounds bounds=r.existingBounds;
        var added=new ArrayList<Point>();
        int[] dx={0,1,0,-1}, dy={-1,0,1,0};
        while (read<write && r.existingCount+added.size()<r.maxCount) {
            int idx=queue[read++], x=left+idx%w, y=top+idx/w;
            Tile tile=tiles.at(x,y);
            if (tile==Tile.BLOCKED) continue;
            if (tile==Tile.ELIGIBLE) {
                Bounds expanded=bounds==null?new Bounds(x,y,x,y):bounds.include(x,y);
                if (expanded.width()>r.maxDimension || expanded.height()>r.maxDimension) continue;
                bounds=expanded;
                added.add(new Point(x,y));
            }
            for(int i=0;i<4;i++) {
                int nx=x+dx[i], ny=y+dy[i];
                if(nx<left||nx>right||ny<top||ny>bottom) continue;
                int a=nx-r.x,b=ny-r.y;
                if(a*a+b*b>r.radius*r.radius) continue;
                int n=(ny-top)*w+nx-left;
                if(!seen[n]) { seen[n]=true; queue[write++]=n; }
            }
        }
        return List.copyOf(added);
    }
}


