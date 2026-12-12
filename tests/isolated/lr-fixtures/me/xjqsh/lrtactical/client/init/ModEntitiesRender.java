package me.xjqsh.lrtactical.client.init;
import me.xjqsh.lrtactical.client.resource.LrClientAssetsManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import java.lang.reflect.InvocationTargetException;
import java.util.function.BiConsumer;
/** Reflects either pre-fix or post-fix signature so the same fixture demonstrates the regression. */
public final class ModEntitiesRender {
 public static void onAddClientReloadListeners(AddClientReloadListenersEvent event) {
  try {
   try { LrClientAssetsManager.class.getMethod("reloadAndRegister",AddClientReloadListenersEvent.class).invoke(LrClientAssetsManager.INSTANCE,event); }
   catch(NoSuchMethodException old) {
    BiConsumer<Identifier,PreparableReloadListener> callback=event::addListener;
    LrClientAssetsManager.class.getMethod("reloadAndRegister",BiConsumer.class).invoke(LrClientAssetsManager.INSTANCE,callback);
   }
  } catch(InvocationTargetException e) {
   if(e.getCause() instanceof RuntimeException re) throw re;
   throw new AssertionError(e.getCause());
  } catch(ReflectiveOperationException e) { throw new AssertionError(e); }
 }
}
