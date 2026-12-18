package de.mcjunky33;

import com.mojang.blaze3d.platform.InputConstants.Type;
import de.keksuccino.rinku.RinkuBrowser;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

public class BrowsermodMCEFClient implements ClientModInitializer {
   public static final String MOD_ID = "browsermodmcef";
   public static final Identifier PIP_ID = Identifier.fromNamespaceAndPath("browsermodmcef", "pip_overlay");
   public static KeyMapping keyToggleBrowser;
   public static KeyMapping keyTogglePiP;
   public static KeyMapping keyScrollUp;
   public static KeyMapping keyScrollDown;

   public void onInitializeClient() {
      LinkScreenListener.register();
      // Zustand der linken Maustaste selbst verfolgen (26.4 nutzt kein GLFW mehr)
      net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
         BrowserScreen.leftMouseDown = false;
         net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.beforeMouseClick(screen).register((s, event) -> {
            if (event.button() == 0) {
               BrowserScreen.leftMouseDown = true;
            }
         });
         net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.beforeMouseRelease(screen).register((s, event) -> {
            if (event.button() == 0) {
               BrowserScreen.leftMouseDown = false;
            }
         });
      });
      Category category = Category.register(Identifier.fromNamespaceAndPath("browsermod", "browsermod"));
      keyToggleBrowser = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.browsermodmcef.toggle_browser", Type.KEYBOARD, 5, category));
      keyTogglePiP = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.browsermodmcef.toggle_pip", Type.KEYBOARD, 19, category));
      keyScrollUp = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.browsermodmcef.scroll_up", Type.KEYBOARD, 82, category));
      keyScrollDown = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.browsermodmcef.scroll_down", Type.KEYBOARD, 81, category));
      HudElementRegistry.addLast(PIP_ID, (extractor) -> {
         if (BrowserScreen.pipActive && Minecraft.getInstance().gui.screen() == null) {
            renderPiP(extractor);
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         while (keyToggleBrowser.consumeClick()) {
            if (client.gui.screen() instanceof BrowserScreen) {
               client.setScreenAndShow(null);
            } else {
               BrowserScreen.pipActive = false;
               client.setScreenAndShow(new BrowserScreen());
            }
         }

         while (keyTogglePiP.consumeClick()) {
            BrowserScreen.pipActive = !BrowserScreen.pipActive;
            if (BrowserScreen.pipActive && client.gui.screen() instanceof BrowserScreen) {
               client.setScreenAndShow(null);
            }
         }

         if (BrowserScreen.pipActive) {
            while (keyScrollUp.consumeClick()) {
               this.sendScroll(1.0);
            }

            while (keyScrollDown.consumeClick()) {
               this.sendScroll(-1.0);
            }
         }
      });
   }

   private void sendScroll(double amount) {
      TabManager tm = BrowserScreen.getTabManager();
      if (tm != null && tm.getCurrent() != null && tm.getCurrent().browser != null) {
         tm.getCurrent().browser.sendMouseWheel(0, 0, 0.0, (int)amount);
      }
   }

   public static void renderPiP(GuiGraphicsExtractor graphics) {
      TabManager tm = BrowserScreen.getTabManager();
      if (tm != null && tm.getCurrent() != null && tm.getCurrent().browser != null) {
         RinkuBrowser browser = tm.getCurrent().browser;
         if (browser.isTextureReady()) {
            int color = BrowserScreen.pipInteracting ? -16711936 : -1;
            graphics.fill(
                    BrowserScreen.pipX - 1, BrowserScreen.pipY - 1, BrowserScreen.pipX + BrowserScreen.pipW + 1, BrowserScreen.pipY + BrowserScreen.pipH + 1, color
            );
            graphics.blit(
                    GuiPipeline.TEXTURED,
                    browser.getTextureIdentifier(),
                    BrowserScreen.pipX,
                    BrowserScreen.pipY,
                    0.0F,
                    0.0F,
                    BrowserScreen.pipW,
                    BrowserScreen.pipH,
                    BrowserScreen.pipW,
                    BrowserScreen.pipH
            );
         }
      }
   }
}
