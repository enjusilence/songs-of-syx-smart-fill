package smartfill.game;

import init.constant.C;
import init.sprite.SPRITES;
import settlement.main.SETT;
import smartfill.core.BrushProfiles;
import smartfill.core.FloodSearch;
import smartfill.core.PreviewMask;
import snake2d.SPRITE_RENDERER;
import snake2d.util.gui.renderable.RENDEROBJ;
import snake2d.util.color.COLOR;
import snake2d.util.color.OPACITY;
import snake2d.util.datatypes.DIR;
import util.colors.GCOLOR;
import view.tool.ToolManager;
import view.tool.ToolPlacer;

/** A non-interactive layer in the native tool UI, immediately before the map preview. */
final class BrushPreview extends RENDEROBJ.RenderImp {
    private final BrushProfiles profiles;
    private final NativeFilterHook filter;
    private NativeBrushAccess access;
    private ToolManager tools;
    private final PreviewMask mask=new PreviewMask();
    private java.lang.reflect.Field size;
    private boolean disabled;

    BrushPreview(BrushProfiles profiles,NativeFilterHook filter) {
        this.profiles=profiles;
        this.filter=filter;
    }

    void attach(ToolManager tools,NativeBrushAccess access) throws ReflectiveOperationException {
        var renders=access.renders(tools);
        if(disabled || renders.size()==0 || renders.contains(this) || !renders.hasRoom()) return;
        this.tools=tools;
        this.access=access;
        renders.add(this);
    }

    @Override public void render(SPRITE_RENDERER r,float ds) {
        if(disabled || !tools.isHovered() || !SETT.exists()) return;
        try {
            var placer=SETT.ROOMS().placement.placer;
            if(tools.placer.getCurrent()!=placer.area() || !tools.is(placer.area())) return;
            var kind=SmartFillRuntime.kind(placer.blueprint());
            if(kind==null) return;
            var tool=access.multi(tools);
            var type=access.type(tool);
            boolean smart=type==BrushRegistration.installed();
            if(!smart && (!NativeFilterHook.vanilla(type) || !profiles.profile(kind).enabled()
                    || !filter.available(placer.area(),false))) return;
            var area=ToolPlacer.area();
            var win=tools.window();
            var tile=win.tile();
            int cx=tile.x(),cy=tile.y(),diameter=0;
            int x1=0,y1=0,x2=SETT.TWIDTH,y2=SETT.THEIGHT;
            if(smart) {
                if(size==null) {
                    size=tool.getClass().getDeclaredField("size");
                    size.setAccessible(true);
                }
                diameter=Math.clamp(size.getInt(tool),0,15)+1;
                x1=Math.max(x1,cx-diameter/2);
                y1=Math.max(y1,cy-diameter/2);
                x2=Math.min(x2,cx+(diameter+1)/2);
                y2=Math.min(y2,cy+(diameter+1)/2);
            } else {
                if(area.area()==0) return;
                var b=area.body();
                x1=Math.max(x1,b.x1()); y1=Math.max(y1,b.y1());
                x2=Math.min(x2,b.x2()); y2=Math.min(y2,b.y2());
            }
            var view=win.tiles();
            x1=Math.max(x1,view.x1()-1); y1=Math.max(y1,view.y1()-1);
            x2=Math.min(x2,view.x2()+1); y2=Math.min(y2,view.y2()+1);
            if(x2<=x1 || y2<=y1) return;
            int width=diameter;
            mask.capture(x1,y1,x2,y2,smart?(x,y)->FloodSearch.inBrush(x-cx,y-cy,width):area::is);
            // Filter before vanilla checks the count, so even a fully rejected
            // shape has an outline and never enters the empty tooltip path.
            if(!smart) filter.filter(area,type);
            mask.subtract(area::is,SETT.ROOMS().placement.embryo::is,(x,y)->SmartFillRuntime.canPlace(placer,x,y));
            int zoom=win.zoomout(),side=C.TILE_SIZE>>zoom;
            OPACITY.O75.bind();
            try {
                for(int y=y1;y<y2;y++) for(int x=x1;x<x2;x++) {
                    byte cell=mask.at(x,y);
                    if(cell==PreviewMask.NONE) continue;
                    int edges=0;
                    for(int k=0;k<4;k++) {
                        var d=DIR.ORTHO.get(k);
                        if(mask.contains(x+d.x(),y+d.y())) edges|=d.mask();
                    }
                    int px=((x-cx)*C.TILE_SIZE+tile.rel().x())>>zoom;
                    int py=((y-cy)*C.TILE_SIZE+tile.rel().y())>>zoom;
                    (cell==PreviewMask.INVALID?GCOLOR.MAP().BAD:COLOR.WHITE150).bind();
                    SPRITES.cons().BIG.dashed_hollow.get(edges).render(r,px,px+side,py,py+side);
                }
            } finally { COLOR.unbind(); OPACITY.unbind(); }
        } catch(Exception | LinkageError e) {
            disabled=true;
            System.err.println("Smart Fill: brush outline disabled: "+e);
        }
    }
}
