package smartfill.game;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.util.Arrays;
import view.tool.PLACER_TYPE;

/** Registers before game UI construction. Does not replace or modify native Fill. */
public final class BrushRegistration {
    private static PLACER_TYPE brush;
    private BrushRegistration() {}
    public static PLACER_TYPE installed() { return brush; }
    public static synchronized PLACER_TYPE install() throws Exception {
        if(brush!=null) return brush;
        byte[] code;
        try(var in=BrushRegistration.class.getResourceAsStream("/smartfill/SmartFillType.bin")) {
            if(in==null) throw new IllegalStateException("Smart Fill brush template missing");
            code=in.readAllBytes();
        }
        var lookup=MethodHandles.privateLookupIn(PLACER_TYPE.class,MethodHandles.lookup());
        var hidden=lookup.defineHiddenClass(code,true,MethodHandles.Lookup.ClassOption.NESTMATE);
        PLACER_TYPE created;
        try {
            created=(PLACER_TYPE)hidden.findConstructor(hidden.lookupClass(),MethodType.methodType(void.class)).invoke();
        } catch(Throwable e) { throw new IllegalStateException("Cannot construct Smart Fill brush",e); }
        if(!(PLACER_TYPE.all instanceof snake2d.util.sets.ArrayList<?>))
            throw new IllegalStateException("Unsupported brush registry implementation");
        @SuppressWarnings("unchecked")
        var registry=(snake2d.util.sets.ArrayList<PLACER_TYPE>)PLACER_TYPE.all;
        var array=field(registry.getClass(),"es");
        var capacity=field(registry.getClass(),"size");
        var count=field(registry.getClass(),"last");
        Object[] previous=(Object[])array.get(registry);
        int oldCapacity=capacity.getInt(registry), oldCount=count.getInt(registry);
        try {
            if(registry.size()==oldCapacity) {
                array.set(registry,Arrays.copyOf(previous,oldCapacity+1));
                capacity.setInt(registry,oldCapacity+1);
            }
            if(registry.add(created)<0 || registry.get(oldCount)!=created)
                throw new IllegalStateException("Cannot append Smart Fill brush");
        } catch(Exception e) {
            array.set(registry,previous);
            capacity.setInt(registry,oldCapacity);
            count.setInt(registry,oldCount);
            throw e;
        }
        brush=created;
        return brush;
    }
    private static Field field(Class<?> owner,String name) throws ReflectiveOperationException {
        Field f=owner.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }
}

