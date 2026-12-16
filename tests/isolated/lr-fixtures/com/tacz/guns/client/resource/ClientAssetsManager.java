package com.tacz.guns.client.resource;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
public enum ClientAssetsManager { INSTANCE;
 public void reloadAndRegister(AddClientReloadListenersEvent event) {
  for (String name : new String[]{"bedrockmodelloader","bedrockanimationloader","script_manager"})
   event.addListener(Identifier.fromNamespaceAndPath("tacz",name), new PreparableReloadListener() {});
 }
}
