package smartfill.game;

import init.constant.C;
import init.sprite.UI.UI;
import snake2d.SPRITE_RENDERER;
import snake2d.util.gui.GuiSection;
import snake2d.util.gui.renderable.RENDEROBJ;
import util.data.INT.INTE;
import util.data.DOUBLE.DOUBLE_MUTABLE;
import util.gui.misc.GButt;
import util.gui.misc.GHeader;
import util.gui.misc.GText;
import util.gui.panel.GPanel;
import util.gui.slider.GSliderInt;
import smartfill.core.BrushProfiles;
import smartfill.core.FilterValues;
import smartfill.core.MineMode;
import smartfill.core.Production;
import smartfill.core.TerrainLevels;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** A native GuiSection: click/drag handling stays with the game's tool manager. */
final class FilterPanel extends GuiSection {
    FilterPanel(Production kind,BrushProfiles profiles,BrushUiController.Mode mode,Runnable onToggle) {
        var content=new GuiSection();
        if(mode!=BrushUiController.Mode.SMART) {
            var toggle=new GButt.ButtPanel("Smart Filter") {
                @Override protected void renAction() { selectedSet(profiles.profile(kind).enabled()); }
                @Override protected void clickA() { onToggle.run(); }
            };
            toggle.hoverInfoSet("Filter all vanilla brushes for this room category. Separate patches can be selected.");
            content.add(toggle,0,0);
        }
        if(mode==BrushUiController.Mode.EXPANDED) content.addDownC(6*C.SG,controls(kind,profiles));
        if(mode==BrushUiController.Mode.SMART) content=controls(kind,profiles);
        var background=new GPanel();
        if(mode!=BrushUiController.Mode.TOGGLE)
            background.setTitle(BuildFlavor.isDev()?"Smart Fill DEV":"Smart Fill");
        background.inner().set(content.body());
        add(background);
        add(content);
    }

    private static GuiSection controls(Production kind,BrushProfiles profiles) {
        var content=new GuiSection();
        if(kind==Production.INDOOR_FARM || kind==Production.INDOOR_PASTURE) {
            var mountain=new GButt.ButtPanel("Mountain only") {
                @Override protected void renAction() { selectedSet(profiles.profile().mountainOnly()); }
                @Override protected void clickA() { profiles.mountainOnly(!profiles.profile().mountainOnly()); }
            };
            mountain.hoverInfoSet(kind==Production.INDOOR_PASTURE?
                "Add mountain tiles and their immediate neighbors, including diagonals. Turn off to allow any placeable indoor room tile.":
                "Only add tiles inside mountains. Turn off to allow any placeable indoor room tile.");
            content.add(mountain,0,0);
            var moistureHeader=new GHeader("Min. moisture");
            content.addDown(4*C.SG,row(moistureHeader,moistureHeader.body().width()+8*C.SG,300,null,
                ()->profiles.profile().moisture(),profiles::moisture));
        } else if(kind==Production.BUILDING) {
            var header=new GHeader("Min. foundation");
            content.add(row(header,header.body().width()+8*C.SG,kind.maxQuality(),TerrainLevels.FOUNDATION,
                ()->profiles.profile().quality(),profiles::quality),0,0);
        } else if(kind==Production.MINE) {
            var mode=new GuiSection();
            var label=new GHeader("Deposit");
            var any=mineButton("Any",MineMode.ANY,profiles);
            var max=mineButton("Max",MineMode.MAX,profiles);
            any.hoverInfoSet("Include mineral-bearing tiles of either richness level.");
            max.hoverInfoSet("Include only high-richness mineral tiles.");
            int h=Math.max(label.body().height(),Math.max(any.body().height(),max.body().height()));
            addCentered(mode,label,0,h);
            addCentered(mode,any,label.body().width()+8*C.SG,h);
            addCentered(mode,max,any.body().x2()+4*C.SG,h);
            content.add(mode,0,0);
        } else if(kind!=Production.FISHERY) {
            var header=new GHeader(switch(kind) {
                case FARM,PASTURE -> "Min. soil";
                case WOODCUTTER -> "Min. forest";
                default -> throw new IllegalArgumentException(kind.name());
            });
            boolean soil=kind==Production.FARM||kind==Production.PASTURE;
            var moistureHeader=new GHeader("Min. moisture");
            int column=Math.max(header.body().width(),moistureHeader.body().width())+8*C.SG;
            content.add(row(header,column,kind.maxQuality(),soil?TerrainLevels.SOIL:null,()->profiles.profile().quality(),profiles::quality),0,0);
            content.addDown(4*C.SG,row(moistureHeader,column,300,null,()->profiles.profile().moisture(),profiles::moisture));
        }
        var defaults=new GButt.ButtPanel("Reset") {
            @Override protected void clickA() { profiles.reset(); }
        };
        defaults.hoverInfoSet("Restore the defaults for this room category.");
        content.add(defaults,content.body().x2()-defaults.body().width(),content.body().y2()+6*C.SG);
        return content;
    }

    private static GButt.ButtPanel mineButton(String label,MineMode mode,BrushProfiles profiles) {
        return new GButt.ButtPanel(label,60*C.SG) {
            @Override protected void renAction() { selectedSet(MineMode.fromQuality(profiles.profile().quality())==mode); }
            @Override protected void clickA() { profiles.quality(mode.quality()); }
        };
    }

    private static void addCentered(GuiSection row,RENDEROBJ item,int x,int height) {
        row.add(item,x,(height-item.body().height())/2);
    }

    private static GuiSection row(GHeader header,int column,int max,TerrainLevels levels,IntSupplier get,IntConsumer set) {
        var row=new GuiSection();
        var in=new INTE() {
            @Override public int get() { return get.getAsInt(); }
            @Override public int min() { return 0; }
            @Override public int max() { return max; }
            @Override public void set(int value) { set.accept(Math.clamp(value,0,max)); }
            @Override public void inc(int delta) { set.accept(levels!=null?levels.increment(get(),delta):FilterValues.increment(get(),delta,max)); }
            @Override public DOUBLE_MUTABLE setD(double fraction) {
                int value=(int)Math.round(fraction*max);
                set(levels!=null?levels.snap(value):FilterValues.snap(value,max));
                return this;
            }
        };
        var slider=new GSliderInt(in,145*C.SG,true,true);
        var value=new FixedText(new GText(UI.FONT().S,32),"300%",
            t->t.add(get.getAsInt()).add('%'));
        int h=Math.max(header.body().height(),Math.max(slider.body().height(),value.body().height()));
        addCentered(row,header,0,h);
        addCentered(row,slider,column,h);
        addCentered(row,value,slider.body().x2()+8*C.SG,h);
        return row;
    }

    /** Stable geometry even when the displayed number changes digit count. */
    private static final class FixedText extends RENDEROBJ.RenderImp {
        private final GText text;
        private final Consumer<GText> update;
        FixedText(GText text,String widest,Consumer<GText> update) {
            this.text=text.normalify();
            this.update=update;
            text.clear().add(widest);
            text.adjustWidth();
            body().setDim(text.width(),text.height());
        }
        @Override public void render(SPRITE_RENDERER r,float ds) {
            text.clear();
            update.accept(text);
            text.adjustWidth();
            int x=body().x2()-text.width();
            text.render(r,x,body().cY()-text.height()/2);
        }
    }
}
