package view.tool;

import init.sprite.SPRITES;
import init.sprite.UI.Icon;
import snake2d.util.color.COLOR;
import snake2d.util.map.MAP_SETTER;
import smartfill.game.SmartFillRuntime;

/** Defined at runtime as a hidden nestmate of the game's private constructor. */
final class SmartFillType extends PLACER_TYPE {
    SmartFillType() { super(false,true,"Smart Fill"); }
    @Override void paint(int x1,int y1,int x2,int y2,int size,MAP_SETTER area) {
        SmartFillRuntime.paint(x1,y1,size,area);
    }
    @Override Icon icon() { return SPRITES.icons().m.place_fill.createColored(COLOR.GREEN100); }
}
