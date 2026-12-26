package smartfill.core;

import java.util.Arrays;
import smartfill.core.FloodSearch.TilePredicate;

/** Visible brush footprint before filtering, with a blank border for neighbor lookups. */
public final class PreviewMask {
    public static final byte NONE=0, GHOST=1, INVALID=2;
    private static final byte HIDDEN=3;
    private byte[] cells=new byte[0];
    private int left,top,right,bottom,stride;

    public void capture(int x1,int y1,int x2,int y2,TilePredicate contains) {
        left=x1; top=y1; right=x2; bottom=y2;
        stride=right-left+2;
        int length=stride*(bottom-top+2);
        if(cells.length<length) cells=new byte[length];
        else Arrays.fill(cells,0,length,NONE);
        for(int y=top;y<bottom;y++) for(int x=left;x<right;x++)
            if(contains.test(x,y)) cells[index(x,y)]=GHOST;
    }

    /** Keep the original footprint for joins, including tiles drawn by the game. */
    public void subtract(TilePredicate selected,TilePredicate existing,TilePredicate canPlace) {
        for(int y=top;y<bottom;y++) for(int x=left;x<right;x++) {
            int i=index(x,y);
            if(cells[i]==NONE) continue;
            boolean interior=cells[i-1]!=NONE && cells[i+1]!=NONE &&
                cells[i-stride]!=NONE && cells[i+stride]!=NONE;
            if(interior || selected.test(x,y) || existing.test(x,y)) cells[i]=HIDDEN;
            else if(!canPlace.test(x,y)) cells[i]=INVALID;
        }
    }

    private int index(int x,int y) { return (y-top+1)*stride+x-left+1; }
    public boolean contains(int x,int y) { return cells[index(x,y)]!=NONE; }
    public byte at(int x,int y) {
        byte cell=cells[index(x,y)];
        return cell==HIDDEN?NONE:cell;
    }
}
