package de.mcjunky33.mixin;

import java.util.List;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({Screen.class})
public interface ScreenAccessor {
   @Invoker("addRenderableWidget")
   <T extends GuiEventListener & Renderable> T invokeAddRenderableWidget(T var1);

   @Accessor("renderables")
   List<Renderable> getRenderables();

   @Accessor("children")
   List<GuiEventListener> getChildren();
}
