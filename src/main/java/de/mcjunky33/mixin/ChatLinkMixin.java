package de.mcjunky33.mixin;

import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.ClickEvent.OpenUrl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({ChatComponent.class})
public abstract class ChatLinkMixin {
   @Unique
   private static final Pattern URL_PATTERN = Pattern.compile(
      "((?:https?://|www\\.)[\\w#$-=@&~.!\\*\\(\\),?]{1,256}\\.[a-z]{2,6}\\b[\\w#$-=@&~.!\\*\\(\\),+/?]*)", 2
   );

   @ModifyVariable(
      method = {"addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V"},
      at = {@At("HEAD")},
      argsOnly = true
   )
   private Component onAddMessage(Component component) {
      return component == null ? null : this.transform(component);
   }

   @Unique
   private Component transform(Component component) {
      String text = component.getString();
      Matcher matcher = URL_PATTERN.matcher(text);
      if (!matcher.find()) {
         return component;
      } else {
         MutableComponent result = Component.empty();
         matcher.reset();

         int lastEnd;
         for (lastEnd = 0; matcher.find(); lastEnd = matcher.end()) {
            result.append(Component.literal(text.substring(lastEnd, matcher.start())).withStyle(component.getStyle()));
            String url = matcher.group();
            String destination = url.startsWith("http") ? url : "https://" + url;
            ClickEvent linkClickEvent = null;

            try {
               linkClickEvent = new OpenUrl(new URI(destination));
            } catch (Exception var10) {
            }

            ClickEvent finalEvent = linkClickEvent;
            result.append(Component.literal(url).withStyle(style -> {
               Style s = style.withColor(ChatFormatting.BLUE).withUnderlined(true);
               return finalEvent != null ? s.withClickEvent(finalEvent) : s;
            }));
         }

         result.append(Component.literal(text.substring(lastEnd)).withStyle(component.getStyle()));
         return result;
      }
   }
}
