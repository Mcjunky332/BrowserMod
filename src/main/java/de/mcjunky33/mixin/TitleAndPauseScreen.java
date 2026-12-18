package de.mcjunky33.mixin;

import de.mcjunky33.BrowserScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
        value = {Screen.class},
        priority = 2000
)
public abstract class TitleAndPauseScreen {
   @Shadow
   public int width;
   @Shadow
   public int height;
   @Unique
   private Button cachedBrowserButton;

   @Inject(
           method = {"init"},
           at = {@At("TAIL")}
   )
   private void onInit(CallbackInfo ci) {
      this.cachedBrowserButton = null;
      this.updateBrowserButton();
   }

   @Inject(
           method = {"repositionElements"},
           at = {@At("TAIL")}
   )
   private void onReposition(CallbackInfo ci) {
      this.updateBrowserButton();
   }

   @Unique
   private void updateBrowserButton() {
      if ((Object)this instanceof PauseScreen || (Object)this instanceof TitleScreen) {
         ScreenAccessor accessor = (ScreenAccessor)(Object)this;
         AbstractWidget optionsButton = null;
         String optionsText = Component.translatable("menu.options").getString();

         for (Object child : accessor.getChildren()) {
            if (child instanceof AbstractWidget widget && widget.getMessage().getString().equals(optionsText)) {
               optionsButton = widget;
               break;
            }
         }

         if (optionsButton != null) {
            int buttonWidth = 20;
            int gap = 4;
            int startX = optionsButton.getX() - buttonWidth - gap;
            int y = optionsButton.getY();
            if (this.cachedBrowserButton != null && accessor.getRenderables().contains(this.cachedBrowserButton)) {
               if (this.cachedBrowserButton.getX() == startX && this.cachedBrowserButton.getY() == y) {
                  return;
               }

               accessor.getRenderables().remove(this.cachedBrowserButton);
               accessor.getChildren().remove(this.cachedBrowserButton);
            }

            this.cachedBrowserButton = Button.builder(Component.literal("\ud83c\udf10"), b -> Minecraft.getInstance().setScreenAndShow(new BrowserScreen()))
                    .bounds(startX, y, buttonWidth, 20)
                    .build();
            accessor.invokeAddRenderableWidget(this.cachedBrowserButton);
         }
      }
   }
}
