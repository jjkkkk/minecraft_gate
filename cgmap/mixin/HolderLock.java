package cgmap.mixin;

import java.util.concurrent.locks.ReentrantLock;
import journeymap.client.model.region.ImageHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ImageHolder.class, remap = false)
public interface HolderLock {
   @Accessor("writeLock")
   ReentrantLock characterMapLock();
}
