package smartfill.game;

import view.tool.PLACER_TYPE;

public final class BrushRegistrationTest {
    public static void main(String[] args) throws Exception {
        int count=PLACER_TYPE.all.size();
        var original=PLACER_TYPE.FILL;
        var before=new PLACER_TYPE[count];
        for(int i=0;i<count;i++) before[i]=PLACER_TYPE.all.get(i);
        var brush=BrushRegistration.install();
        if(brush==original || !brush.getClass().isHidden() ||
            !brush.getClass().isNestmateOf(PLACER_TYPE.class)) throw new AssertionError("not a distinct hidden brush");
        if(PLACER_TYPE.all.size()!=count+1 || PLACER_TYPE.all.get(count)!=brush)
            throw new AssertionError("brush not appended");
        for(int i=0;i<count;i++) if(PLACER_TYPE.all.get(i)!=before[i])
            throw new AssertionError("vanilla brush changed");
        if(BrushRegistration.install()!=brush || PLACER_TYPE.all.size()!=count+1)
            throw new AssertionError("duplicate registration");
        new NativeBrushAccess();
        System.out.println("Game ABI registration: PASS ("+count+" vanilla brushes preserved, 1 new brush)");
    }
}

