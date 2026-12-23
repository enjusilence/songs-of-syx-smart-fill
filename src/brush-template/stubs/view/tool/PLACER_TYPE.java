package view.tool;
import init.sprite.UI.Icon;
import snake2d.util.map.MAP_SETTER;
/** Compile-only ABI shim. Never shipped. Runtime supplies the real parent. */
public abstract class PLACER_TYPE {
    PLACER_TYPE(boolean drag,boolean usesSize,CharSequence name) {}
    abstract void paint(int x1,int y1,int x2,int y2,int size,MAP_SETTER area);
    abstract Icon icon();
}
