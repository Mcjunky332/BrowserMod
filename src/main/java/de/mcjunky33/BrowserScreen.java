package de.mcjunky33;

import de.keksuccino.rinku.Rinku;
import de.keksuccino.rinku.RinkuBrowser;
import java.awt.Desktop;
import java.net.URI;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.cef.browser.CefBrowser;
import org.cef.browser.CefFrame;
import org.cef.handler.CefDisplayHandler;
import org.cef.handler.CefDisplayHandlerAdapter;

public class BrowserScreen extends Screen {
   private static final int UI_HEIGHT = 45;
   private static TabManager tabManager;
   private EditBox urlBar;
   private boolean isFullscreen = false;
   private int fullscreenMsgTimer = 0;
   private int tabScrollOffset = 0;
   public static boolean pipActive = false;
   public static boolean pipInteracting = false;
   public static boolean leftMouseDown = false;
   public static int pipX = 10;
   public static int pipY = 10;
   public static int pipW = 320;
   public static int pipH = 180;
   public static boolean isDragging = false;
   public static boolean isResizing = false;
   public static double dragStartX;
   public static double dragStartY;
   private static final int LOADING_BAR_HEIGHT = 2;
   private static final int LOADING_BAR_COLOR = -12867329;
   private CefDisplayHandler addressHandler;
   public static BrowserScreen currentInstance;

   public BrowserScreen() {
      super(Component.literal("Browser"));
      currentInstance = this;
      if (tabManager == null) {
         tabManager = new TabManager();
         tabManager.load();
      }
   }

   public static TabManager getTabManager() {
      if (tabManager == null) {
         tabManager = new TabManager();
         tabManager.load();
      }

      return tabManager;
   }

   protected void init() {
      super.init();
      pipActive = false;
      this.validateIndices();
      this.registerAddressHandler();
      TabManager.BrowserTab currentTab = tabManager.getCurrent();

      for (TabManager.BrowserTab tab : tabManager.tabs) {
         tab.updateTitle();
      }

      if (currentTab != null && currentTab.browser != null) {
         String screenFixJS = "window.mcef_fs_func = function() {  var style = document.getElementById('mcef-fullscreen-style');  if (!style) {    style = document.createElement('style');    style.id = 'mcef-fullscreen-style';    style.innerHTML = `       .forced-fs { position: fixed !important; top: 0 !important; left: 0 !important; width: 100vw !important; height: 100vh !important; z-index: 2147483647 !important; background: black !important; }       .forced-fs ~ * { display: none !important; }       body.has-forced-fs { overflow: hidden !important; } `;    document.head.appendChild(style);  }  Element.prototype.requestFullscreen = function() {     this.classList.add('forced-fs');     document.body.classList.add('has-forced-fs');     return Promise.resolve();   };  document.exitFullscreen = function() {     var e = document.querySelector('.forced-fs');     if(e) e.classList.remove('forced-fs');     document.body.classList.remove('has-forced-fs');     return Promise.resolve();   };}; window.mcef_fs_func();";
         currentTab.browser.executeJavaScript(screenFixJS, currentTab.browser.getURL(), 0);
      }

      if (!this.isFullscreen) {
         this.addRenderableWidget(
                 Button.builder(Component.literal("✕"), b -> this.onClose())
                         .bounds(this.width - 25, 2, 20, 18)
                         .tooltip(Tooltip.create(Component.literal("Close browser")))
                         .build()
         );
         int urlBarWidth = this.width - 108 - 75;
         this.urlBar = new EditBox(this.font, 88, 22, urlBarWidth, 20, Component.literal("URL"));
         this.urlBar.setMaxLength(10000);
         if (currentTab != null && currentTab.browser != null) {
            this.urlBar.setValue(currentTab.browser.getURL());
            this.urlBar.setCursorPosition(0);
            this.urlBar.setHighlightPos(0);
         }

         this.addWidget(this.urlBar);
         if (!this.isFullscreen) {
            this.addRenderableWidget(Button.builder(Component.literal("?"), b -> {
               getTabManager().prepareAndLoadWelcomePage();
               this.refreshGui();
            }).bounds(this.width - 25, this.height - 22, 20, 20).tooltip(Tooltip.create(Component.literal("Help & Credits"))).build());
         }

         this.addRenderableWidget(Button.builder(Component.literal("⟳"), b -> {
            if (currentTab != null) {
               currentTab.browser.reload();
            }
         }).bounds(5, 2, 20, 18).tooltip(Tooltip.create(Component.literal("Reload Website"))).build());
         this.addRenderableWidget(Button.builder(Component.literal("+"), b -> {
            tabManager.addTab("https://www.google.com");
            this.refreshGui();
            this.setFocused(null);
         }).bounds(27, 2, 20, 18).tooltip(Tooltip.create(Component.literal("Open new Tab"))).build());
         this.addRenderableWidget(Button.builder(Component.literal("<<"), b -> {
            if (this.tabScrollOffset > 0) {
               this.tabScrollOffset--;
               this.refreshGui();
            }
         }).bounds(52, 2, 25, 18).tooltip(Tooltip.create(Component.literal("scroll Tabs to left"))).build());
         this.addRenderableWidget(Button.builder(Component.literal(">>"), b -> {
            if (this.tabScrollOffset < tabManager.tabs.size() - 1) {
               this.tabScrollOffset++;
               this.refreshGui();
            }
         }).bounds(79, 2, 25, 18).tooltip(Tooltip.create(Component.literal("scroll Tabs to right"))).build());
         this.addRenderableWidget(Button.builder(Component.literal("\ud83d\udcfa"), b -> {
            pipActive = true;
            this.onClose();
         }).bounds(this.width - 65, 22, 20, 20).tooltip(Tooltip.create(Component.literal("Picture-in-Picture Mode"))).build());
         this.addRenderableWidget(Button.builder(Component.literal("<"), b -> {
            if (currentTab != null) {
               currentTab.browser.goBack();
            }
         }).bounds(5, 22, 20, 20).tooltip(Tooltip.create(Component.literal("back"))).build());
         this.addRenderableWidget(Button.builder(Component.literal(">"), b -> {
            if (currentTab != null) {
               currentTab.browser.goForward();
            }
         }).bounds(30, 22, 20, 20).tooltip(Tooltip.create(Component.literal("before"))).build());
         this.addRenderableWidget(Button.builder(Component.literal("⌂"), b -> {
            if (currentTab != null) {
               currentTab.browser.loadURL("https://www.google.com");
            }
         }).bounds(52, 22, 20, 20).tooltip(Tooltip.create(Component.literal("Home (Google.com)"))).build());
         this.addRenderableWidget(Button.builder(Component.literal("\ud83c\udf10"), b -> {
            if (currentTab != null && currentTab.browser.getURL() != null) {
               try {
                  Desktop.getDesktop().browse(new URI(currentTab.browser.getURL()));
               } catch (Exception var3x) {
                  var3x.printStackTrace();
               }
            }
         }).bounds(this.width - 45, 22, 20, 20).tooltip(Tooltip.create(Component.literal("Open URL in extern Browser"))).build());
         this.addRenderableWidget(
                 Button.builder(Component.literal("⛶"), b -> this.toggleFullscreen())
                         .bounds(this.width - 25, 22, 20, 20)
                         .tooltip(Tooltip.create(Component.literal("Open Fullscreen (Press F12 to exit Fullscreen)")))
                         .build()
         );
         this.renderTabWidgets();
      }

      this.resizeAllBrowsers();
   }

   public boolean keyPressed(KeyEvent event) {
      if (event.key() == 41) {
         if (this.isFullscreen) {
            this.toggleFullscreen();
            return true;
         } else if (this.urlBar != null && this.urlBar.isFocused()) {
            this.urlBar.setFocused(false);
            return true;
         } else {
            this.onClose();
            return true;
         }
      } else if (event.key() == 69) {
         this.toggleFullscreen();
         return true;
      } else if (!this.isFullscreen && this.urlBar != null && this.urlBar.isFocused()) {
         if (event.key() != 40 && event.key() != 88) {
            return this.urlBar.keyPressed(event);
         } else {
            this.handleUrlInput(this.urlBar.getValue());
            return true;
         }
      } else {
         this.validateIndices();
         if (!tabManager.tabs.isEmpty() && tabManager.getCurrent().browser != null) {
            tabManager.getCurrent().browser.sendKeyPress(event.key(), event.keycode(), event.modifiers());
            return true;
         } else {
            return super.keyPressed(event);
         }
      }
   }

   public boolean keyReleased(KeyEvent event) {
      if (pipActive && pipInteracting) {
         this.validateIndices();
         if (!tabManager.tabs.isEmpty() && tabManager.getCurrent().browser != null) {
            tabManager.getCurrent().browser.sendKeyRelease(event.key(), event.keycode(), event.modifiers());
         }

         return true;
      } else {
         this.validateIndices();
         if (!tabManager.tabs.isEmpty() && tabManager.getCurrent().browser != null) {
            tabManager.getCurrent().browser.sendKeyRelease(event.key(), event.keycode(), event.modifiers());
         }

         return super.keyReleased(event);
      }
   }

   public void tick() {
      super.tick();
      boolean needsRefresh = false;
      boolean needsSave = false;
      TabManager.BrowserTab currentTab = tabManager.getCurrent();
      if (currentTab != null && currentTab.browser != null) {
         currentTab.browser
                 .executeJavaScript(
                         "(function() {  var v = document.querySelector('video');  var forced = document.querySelector('.forced-fs');  if(forced && v) {    v.style.position = 'fixed';    v.style.top = '0'; v.style.left = '0';    v.style.width = '100vw'; v.style.height = '100vh';    v.style.zIndex = '999999';  }})();",
                         currentTab.browser.getURL(),
                         0
                 );
      }

      for (TabManager.BrowserTab tab : tabManager.tabs) {
         String oldTitle = tab.title;
         String oldUrl = tab.url;
         tab.updateTitle();
         if (tab.url != null && !tab.url.equals(oldUrl)) {
            needsSave = true;
         }

         if (tab.title != null && !tab.title.equals(oldTitle)) {
            needsRefresh = true;
         }
      }

      if (needsSave) {
         tabManager.save();
      }

      if (needsRefresh) {
         this.refreshGui();
      }
   }

   public void extractRenderState(GuiGraphicsExtractor guiGraphics) {
      this.validateIndices();
      TabManager.BrowserTab currentTab = tabManager.getCurrent();
      if (currentTab != null && currentTab.browser != null) {
         RinkuBrowser currentBrowser = currentTab.browser;
         if (this.isFullscreen) {
            guiGraphics.fill(0, 0, this.width, this.height, -16777216);
         } else {
            try {
               this.extractBackground(guiGraphics);
            } catch (Exception var10) {
               guiGraphics.fillGradient(0, 0, this.width, this.height, -1072689136, -804253680);
            }
         }

         if (currentBrowser.isTextureReady()) {
            Identifier tex = currentBrowser.getTextureIdentifier();
            if (this.isFullscreen) {
               guiGraphics.blit(GuiPipeline.TEXTURED, tex, 0, 0, 0.0F, 0.0F, this.width, this.height, this.width, this.height);
            } else {
               guiGraphics.blit(
                       GuiPipeline.TEXTURED, tex, 20, 55, 0.0F, 0.0F, this.width - 40, this.height - 45 - 35, this.width - 40, this.height - 45 - 35
               );
            }
         }

         if (this.isFullscreen && this.fullscreenMsgTimer > 0) {
            MutableComponent fsHint = Component.literal("Press ")
                    .append(Component.literal("F12").withStyle(ChatFormatting.YELLOW))
                    .append(" to exit Fullscreen");
            int textWidth = this.font.width(fsHint);
            int xPos = this.width / 2 - textWidth / 2;
            guiGraphics.textWithBackdrop(this.font, fsHint, xPos, 20, textWidth, -1);
            this.fullscreenMsgTimer--;
         }

         if (!this.isFullscreen) {
            this.renderLoadingBar(guiGraphics, currentBrowser);
            if (this.urlBar != null) {
               if (!this.urlBar.isFocused() && !this.urlBar.getValue().equals(currentBrowser.getURL())) {
                  this.urlBar.setValue(currentBrowser.getURL());
                  this.urlBar.setCursorPosition(0);
               }

               this.urlBar.extractRenderState(guiGraphics);
            }

            super.extractRenderState(guiGraphics);
         }
      } else {
         super.extractRenderState(guiGraphics);
      }
   }

   private void handleUrlInput(String input) {
      String finalUrl = input.trim();
      if (!finalUrl.isEmpty()) {
         TabManager.BrowserTab currentTab = tabManager.getCurrent();
         if (!finalUrl.contains(".") || finalUrl.contains(" ")) {
            String query = finalUrl.replace(" ", "+");
            finalUrl = "https://www.google.com/search?q=" + query;
         } else if (!finalUrl.startsWith("http://") && !finalUrl.startsWith("https://")) {
            finalUrl = "https://" + finalUrl;
         }

         if (currentTab != null && currentTab.browser != null) {
            currentTab.browser.loadURL(finalUrl);
            this.urlBar.setFocused(false);
         }
      }
   }

   private void syncBrowserSizeToPip() {
      if (tabManager.getCurrent() != null && tabManager.getCurrent().browser != null) {
         tabManager.getCurrent().browser.resize(pipW, pipH);
      }
   }

   private void sendScaledInputToBrowser(double mx, double my, int btn, boolean press) {
      if (tabManager.getCurrent() != null && tabManager.getCurrent().browser != null) {
         double relX = (mx - pipX) / pipW;
         double relY = (my - pipY) / pipH;
         int scale = this.minecraft.getWindow().getGuiScale();
         int bx = (int)(relX * pipW * scale);
         int by = (int)(relY * pipH * scale);
         if (press) {
            tabManager.getCurrent().browser.sendMousePress(bx, by, btn);
         } else {
            tabManager.getCurrent().browser.sendMouseRelease(bx, by, btn);
         }
      }
   }

   private void renderTabWidgets() {
      int startX = 108;

      for (int i = this.tabScrollOffset; i < tabManager.tabs.size() && startX + 85 <= this.width - 50; i++) {
         int index = i;
         TabManager.BrowserTab tab = tabManager.tabs.get(index);
         Component titleComp = index == tabManager.activeIndex ? Component.literal("• " + tab.title) : Component.literal(tab.title);
         this.addRenderableWidget(Button.builder(titleComp, b -> {
            tabManager.activeIndex = index;
            this.refreshGui();
         }).bounds(startX, 2, 70, 18).build());
         this.addRenderableWidget(Button.builder(Component.literal("x"), b -> {
            tabManager.removeTab(index);
            this.validateIndices();
            this.refreshGui();
            this.setFocused(null);
         }).bounds(startX + 70, 2, 15, 18).build());
         startX += 90;
      }
   }

   private void renderLoadingBar(GuiGraphicsExtractor guiGraphics, RinkuBrowser browser) {
      if (browser.isLoading() && this.urlBar != null) {
         int x = this.urlBar.getX();
         int y = this.urlBar.getY() - 2;
         int w = this.urlBar.getWidth();
         guiGraphics.fill(x, y, x + w, y + 2, 1426063360);
         int segmentWidth = Math.max(20, w / 4);
         int travelRange = w + segmentWidth;
         int animatedOffset = (int)(Util.getMillis() / 6L % travelRange) - segmentWidth;
         int segmentStart = Math.max(x, x + animatedOffset);
         int segmentEnd = Math.min(x + w, x + animatedOffset + segmentWidth);
         if (segmentEnd > segmentStart) {
            guiGraphics.fill(segmentStart, y, segmentEnd, y + 2, -12867329);
         }
      }
   }

   public boolean charTyped(CharacterEvent event) {
      if (super.charTyped(event)) {
         return true;
      } else if (this.urlBar != null && this.urlBar.isFocused()) {
         return this.urlBar.charTyped(event);
      } else if (event.codepoint() == 0) {
         return false;
      } else {
         this.validateIndices();
         if (tabManager.tabs.isEmpty() || (!pipActive || !pipInteracting) && this.isFullscreen) {
            return false;
         } else {
            tabManager.getCurrent().browser.sendKeyTyped((char)event.codepoint(), 0);
            tabManager.getCurrent().browser.setFocus(true);
            return true;
         }
      }
   }

   private void validateIndices() {
      if (tabManager.tabs.isEmpty()) {
         tabManager.addTab("https://www.google.com");
      }

      if (tabManager.activeIndex >= tabManager.tabs.size()) {
         tabManager.activeIndex = Math.max(0, tabManager.tabs.size() - 1);
      }

      if (this.tabScrollOffset >= tabManager.tabs.size()) {
         this.tabScrollOffset = Math.max(0, tabManager.tabs.size() - 1);
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean primary) {
      this.validateIndices();
      if (tabManager.tabs.isEmpty()) {
         return super.mouseClicked(event, primary);
      } else {
         double mx = event.x();
         double my = event.y();
         int btn = event.button();
         if (pipActive) {
            if (mx >= pipX && mx <= pipX + pipW && my >= pipY && my <= pipY + pipH) {
               tabManager.getCurrent().browser.setFocus(true);
               if (btn == 0) {
                  if (mx >= pipX + pipW - 20 && my >= pipY + pipH - 20) {
                     isResizing = true;
                     return true;
                  }

                  if (!pipInteracting || my <= pipY + 15) {
                     isDragging = true;
                     dragStartX = mx - pipX;
                     dragStartY = my - pipY;
                     return true;
                  }
               }

               if (pipInteracting) {
                  this.sendScaledInputToBrowser(mx, my, btn, true);
                  return true;
               }

               pipInteracting = true;
               return true;
            }

            pipInteracting = false;
         }

         tabManager.getCurrent().browser.setFocus(true);
         tabManager.getCurrent().browser.sendMousePress(this.getBX(mx), this.getBY(my), btn);
         return super.mouseClicked(event, primary);
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
      if (isResizing) {
         pipW = (int)Math.max(100.0, event.x() - pipX);
         pipH = (int)Math.max(60.0, event.y() - pipY);
         this.syncBrowserSizeToPip();
         return true;
      } else if (isDragging) {
         pipX = (int)(event.x() - dragStartX);
         pipY = (int)(event.y() - dragStartY);
         return true;
      } else {
         return super.mouseDragged(event, dx, dy);
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      double mx = event.x();
      double my = event.y();
      int btn = event.button();
      isDragging = false;
      isResizing = false;
      if (pipActive && mx >= pipX && mx <= pipX + pipW && my >= pipY && my <= pipY + pipH && pipInteracting) {
         this.sendScaledInputToBrowser(mx, my, btn, false);
         return true;
      } else {
         this.validateIndices();
         if (!tabManager.tabs.isEmpty() && tabManager.getCurrent().browser != null) {
            tabManager.getCurrent().browser.sendMouseRelease(this.getBX(mx), this.getBY(my), btn);
         }

         return super.mouseReleased(event);
      }
   }

   public void mouseMoved(double mx, double my) {
      this.validateIndices();
      if (tabManager.tabs.isEmpty()) {
         super.mouseMoved(mx, my);
      } else {
         if (pipActive && pipInteracting) {
            double relX = (mx - pipX) / pipW;
            double relY = (my - pipY) / pipH;
            int scale = this.minecraft.getWindow().getGuiScale();
            int var10001 = (int)(relX * pipW * scale);
            double var10002 = relY * pipH;
            tabManager.getCurrent().browser.sendMouseMove(var10001, (int)(var10002 * scale));
         } else {
            tabManager.getCurrent().browser.sendMouseMove(this.getBX(mx), this.getBY(my));
         }

         super.mouseMoved(mx, my);
      }
   }

   public boolean mouseScrolled(double mx, double my, double h, double v) {
      this.validateIndices();
      if (tabManager.tabs.isEmpty()) {
         return super.mouseScrolled(mx, my, h, v);
      } else if (pipActive && mx >= pipX && mx <= pipX + pipW && my >= pipY && my <= pipY + pipH && pipInteracting) {
         double relX = (mx - pipX) / pipW;
         double relY = (my - pipY) / pipH;
         int scale = this.minecraft.getWindow().getGuiScale();
         int var10001 = (int)(relX * pipW * scale);
         tabManager.getCurrent().browser.sendMouseWheel(var10001, (int)(relY * pipH * scale), v, 0);
         return true;
      } else {
         tabManager.getCurrent().browser.sendMouseWheel(this.getBX(mx), this.getBY(my), v, 0);
         return super.mouseScrolled(mx, my, h, v);
      }
   }

   private int getBX(double x) {
      return (int)((this.isFullscreen ? x : x - 20.0) * this.minecraft.getWindow().getGuiScale());
   }

   private int getBY(double y) {
      return (int)((this.isFullscreen ? y : y - 55.0) * this.minecraft.getWindow().getGuiScale());
   }

   private void toggleFullscreen() {
      this.isFullscreen = !this.isFullscreen;
      this.fullscreenMsgTimer = 80;
      if (pipActive) {
         this.syncBrowserSizeToPip();
      } else {
         this.resizeAllBrowsers();
      }
   }

   private void resizeAllBrowsers() {
      int scale = this.minecraft.getWindow().getGuiScale();
      int bW = this.isFullscreen ? this.width : this.width - 40;
      int bH = this.isFullscreen ? this.height : this.height - 45 - 35;

      for (TabManager.BrowserTab t : tabManager.tabs) {
         if (t.browser != null) {
            t.browser.resize(bW * scale, bH * scale);
         }
      }
   }

   protected void refreshGui() {
      this.clearWidgets();
      this.init();
   }

   private void registerAddressHandler() {
      if (this.addressHandler == null) {
         this.addressHandler = new CefDisplayHandlerAdapter() {
            {
               Objects.requireNonNull(BrowserScreen.this);
            }

            public void onAddressChange(CefBrowser b, CefFrame frame, String url) {
               if (frame.isMain() && BrowserScreen.this.urlBar != null) {
                  BrowserScreen.this.minecraft.execute(() -> {
                     if (!BrowserScreen.this.urlBar.isFocused()) {
                        BrowserScreen.this.urlBar.setValue(url);
                     }
                  });
               }
            }
         };
         Rinku.getClient().addDisplayHandler(this.addressHandler);
      }
   }

   public void removed() {
      this.validateIndices();
      if (!tabManager.tabs.isEmpty()) {
         tabManager.getCurrent().browser.setFocus(false);
      }

      super.removed();
   }

   public void onClose() {
      if (this.addressHandler != null) {
         Rinku.getClient().removeDisplayHandler(this.addressHandler);
         this.addressHandler = null;
      }

      tabManager.save();
      super.onClose();
   }
}
