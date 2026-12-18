package de.mcjunky33;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import de.keksuccino.rinku.Rinku;
import de.keksuccino.rinku.RinkuBrowser;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class TabManager {
   public static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public static final File BASE_DIR = new File(Minecraft.getInstance().gameDirectory, "config/mcef/browsermod");
   public static final File FILE = new File(BASE_DIR, "browsertabs.json");
   public static final File MISC_FILE = new File(BASE_DIR, "miscellaneous.json");
   public static final File WELCOME_HTML = new File(BASE_DIR, "HelloUser.html");
   public List<TabManager.BrowserTab> tabs = new ArrayList<>();
   public int activeIndex = 0;

   public void load() {
      if (!BASE_DIR.exists()) {
         BASE_DIR.mkdirs();
      }

      if (FILE.exists()) {
         try (Reader r = new FileReader(FILE)) {
            TabManager.SaveContainer data = (TabManager.SaveContainer)GSON.fromJson(r, TabManager.SaveContainer.class);
            if (data != null && data.tabs != null) {
               this.tabs = new ArrayList<>();

               for (TabManager.BrowserTab t : data.tabs) {
                  if (t.url != null && !t.url.isEmpty()) {
                     this.tabs.add(t);
                  }
               }

               this.activeIndex = data.activeIndex;
            }
         } catch (Exception var7) {
            var7.printStackTrace();
         }
      }

      if (this.checkIsNewUser()) {
         this.reloadWelcomePage();
         this.setNewUserFalse();
      } else if (this.tabs.isEmpty()) {
         this.tabs.add(new TabManager.BrowserTab("https://www.google.com"));
      }

      if (this.activeIndex >= this.tabs.size()) {
         this.activeIndex = 0;
      }

      for (TabManager.BrowserTab tab : this.tabs) {
         if (tab.browser == null) {
            tab.browser = Rinku.createBrowser(tab.url, false);
         }

         tab.updateTitle();
      }
   }

   public void reloadWelcomePage() {
      this.prepareAndLoadWelcomePage();
      this.save();
   }

   public void prepareAndLoadWelcomePage() {
      try {
         String browserKey = this.getMappingName("key.browsermodmcef.toggle_browser");
         String pipKey = this.getMappingName("key.browsermodmcef.toggle_pip");
         String upKey = this.getMappingName("key.browsermodmcef.scroll_up");
         String downKey = this.getMappingName("key.browsermodmcef.scroll_down");
         InputStream is = this.getClass().getResourceAsStream("/assets/browsermodmcef/HelloUser.html");
         if (is != null) {
            String content = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            content = content.replace("KEY_BROWSER", browserKey).replace("KEY_PIP", pipKey).replace("KEY_SCROLL_UP", upKey).replace("KEY_SCROLL_DOWN", downKey);
            if (!WELCOME_HTML.getParentFile().exists()) {
               WELCOME_HTML.getParentFile().mkdirs();
            }

            try (FileWriter fw = new FileWriter(WELCOME_HTML, false)) {
               fw.write(content);
               fw.flush();
            }

            String var14 = WELCOME_HTML.toURI().toString();
            int existingTabIndex = -1;

            for (int i = 0; i < this.tabs.size(); i++) {
               if (this.tabs.get(i).url.equals(var14)) {
                  existingTabIndex = i;
                  break;
               }
            }

            if (existingTabIndex != -1) {
               this.activeIndex = existingTabIndex;
               if (this.tabs.get(existingTabIndex).browser != null) {
                  this.tabs.get(existingTabIndex).browser.loadURL(var14);
               }
            } else {
               this.addTab(var14);
            }

            this.save();
         }
      } catch (Exception var12) {
         var12.printStackTrace();
      }
   }

   private String getMappingName(String key) {
      return Arrays.stream(Minecraft.getInstance().options.keyMappings)
         .filter(m -> m.getName().equals(key))
         .findFirst()
         .map(KeyMapping::getTranslatedKeyMessage)
         .<String>map(Component::getString)
         .orElse("NONE");
   }

   private boolean checkIsNewUser() {
      if (!MISC_FILE.exists()) {
         return true;
      } else {
         try {
            boolean var3;
            try (FileReader reader = new FileReader(MISC_FILE)) {
               JsonObject json = (JsonObject)GSON.fromJson(reader, JsonObject.class);
               var3 = json == null || !json.has("newUser") || json.get("newUser").getAsBoolean();
            }

            return var3;
         } catch (Exception var6) {
            return true;
         }
      }
   }

   private void setNewUserFalse() {
      try {
         JsonObject json = new JsonObject();
         json.addProperty("newUser", false);

         try (FileWriter writer = new FileWriter(MISC_FILE)) {
            GSON.toJson(json, writer);
         }
      } catch (Exception var7) {
         var7.printStackTrace();
      }
   }

   public void save() {
      for (TabManager.BrowserTab tab : this.tabs) {
         if (tab.browser != null) {
            String currentUrl = tab.browser.getURL();
            if (currentUrl != null && !currentUrl.isEmpty() && !currentUrl.equals("about:blank")) {
               tab.url = currentUrl;
            }
         }
      }

      this.tabs.removeIf(t -> t.url == null || t.url.isEmpty());

      try (Writer w = new FileWriter(FILE)) {
         TabManager.SaveContainer data = new TabManager.SaveContainer();
         data.activeIndex = this.activeIndex;
         data.tabs = this.tabs;
         GSON.toJson(data, w);
      } catch (IOException var6) {
         var6.printStackTrace();
      }
   }

   public void addTab(String url) {
      TabManager.BrowserTab newTab = new TabManager.BrowserTab(url);
      newTab.browser = Rinku.createBrowser(url, false);
      newTab.updateTitle();
      this.tabs.add(newTab);
      this.activeIndex = this.tabs.size() - 1;
      this.save();
   }

   public void removeTab(int index) {
      if (this.tabs.size() > 1) {
         if (this.tabs.get(index).browser != null) {
            this.tabs.get(index).browser.close();
         }

         this.tabs.remove(index);
         if (this.activeIndex >= this.tabs.size()) {
            this.activeIndex = this.tabs.size() - 1;
         }

         this.save();
      }
   }

   public TabManager.BrowserTab getCurrent() {
      if (this.activeIndex >= this.tabs.size() || this.activeIndex < 0) {
         this.activeIndex = 0;
      }

      return this.tabs.get(this.activeIndex);
   }

   public static class BrowserTab {
      public String url;
      public String title;
      public transient RinkuBrowser browser;

      public BrowserTab(String url) {
         this.url = url;
         this.title = this.extractDomain(url);
      }

      public void updateTitle() {
         if (this.browser != null && this.browser.getURL() != null && !this.browser.getURL().isEmpty() && !this.browser.getURL().equals("about:blank")) {
            this.url = this.browser.getURL();
         }

         this.title = this.extractDomain(this.url);
      }

      private String extractDomain(String rawUrl) {
         if (rawUrl == null || rawUrl.isEmpty() || rawUrl.equals("about:blank")) {
            return "Loading...";
         } else if (rawUrl.contains("HelloUser.html")) {
            return "Welcome";
         } else {
            String domain = rawUrl.replaceFirst("^(https?://)?(www\\.)?", "");
            int slashIndex = domain.indexOf(47);
            if (slashIndex > 0) {
               domain = domain.substring(0, slashIndex);
            }

            if (domain.isEmpty()) {
               return "New Tab";
            } else {
               return domain.length() > 15 ? domain.substring(0, 13) + ".." : domain;
            }
         }
      }
   }

   public static class SaveContainer {
      int activeIndex;
      List<TabManager.BrowserTab> tabs;
   }
}
