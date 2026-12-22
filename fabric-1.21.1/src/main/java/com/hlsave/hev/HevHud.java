package com.hlsave.hev;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class HevHud {
   private static final boolean LAMBDYNLIGHTS_LOADED = true;
   private static final String MODID = "hev_suit";
   private static final Map<ResourceLocation, int[]> TEX_SIZE = new HashMap<>();
   private static final Map<Character, ResourceLocation> DIGITS = new HashMap<Character, ResourceLocation>() {
      {
         this.put('0', HevHud.tex("digit_0"));
         this.put('1', HevHud.tex("digit_1"));
         this.put('2', HevHud.tex("digit_2"));
         this.put('3', HevHud.tex("digit_3"));
         this.put('4', HevHud.tex("digit_4"));
         this.put('5', HevHud.tex("digit_5"));
         this.put('6', HevHud.tex("digit_6"));
         this.put('7', HevHud.tex("digit_7"));
         this.put('8', HevHud.tex("digit_8"));
         this.put('9', HevHud.tex("digit_9"));
      }
   };
   private static final String[] ALL_HUD_ASSETS = new String[]{
      "armoron",
      "armorsmall",
      "biohazard",
      "biohazardsm",
      "cold",
      "coldsm",
      "eletrical",
      "eletricalsm",
      "fire",
      "firesm",
      "health",
      "flash_empty",
      "flash_full",
      "flash_beam",
      "nervegas",
      "nervegassm",
      "noarmor",
      "noarmorsmall",
      "oxygen",
      "oxygensm",
      "radiation",
      "radiationsm",
      "waste",
      "wastesm"
   };
   private static final ResourceLocation ICON_HEALTH = tex("health");
   private static final ResourceLocation ICON_ARMOR_ON = tex("armoron");
   private static final ResourceLocation ICON_NOARMOR = tex("noarmor");
   private static final ResourceLocation ICON_O2 = tex("oxygen");
   private static final ResourceLocation ICON_FIRE = tex("fire");
   private static final ResourceLocation ICON_COLD = tex("cold");
   private static final ResourceLocation ICON_ELECTRICAL = tex("eletrical");
   private static final ResourceLocation ICON_RADIATION = tex("radiation");
   private static final ResourceLocation ICON_BIOHAZARD = tex("biohazard");
   private static final ResourceLocation ICON_FLASH_EMPTY = tex("flash_empty");
   private static final ResourceLocation ICON_FLASH_FULL = tex("flash_full");
   private static final ResourceLocation ICON_FLASH_BEAM = tex("flash_beam");
   private static float HUD_OPACITY = 0.6F;
   private static final long ELECTRICAL_ALERT_DURATION_MS = 5000L;
   private static final float STATUS_ICON_SCALE = 0.65F;
   private static volatile boolean coldActive = false;
   private static volatile boolean radiationActive = false;
   private static volatile boolean biohazardActive = false;
   private static volatile long electricalAlertUntilMs = 0L;
   private static final int FLASH_BEAM_OFFSET_X = 28;
   private static final int FLASH_FULL_OFFSET_X = 1;
   private static final int DAMAGE_INDICATOR_COLOR = 2013200384;
   private static final int THREAT_INDICATOR_COLOR = 2013242624;
   private static final int INDICATOR_SIZE = 80;
   private static final int INDICATOR_MARGIN = 60;
   private static final int INDICATOR_LENGTH = 15;
   private static final float INDICATOR_DURATION = 20.0F;
   private static final int THREAT_INDICATOR_SIZE = 30;
   private static final int THREAT_INDICATOR_MARGIN = 20;
   private static final int THREAT_INDICATOR_LENGTH = 5;
   private static final float THREAT_SCAN_INTERVAL = 20.0F;
   private static final float THREAT_PULSE_DURATION = 40.0F;
   private static final float THREAT_HORIZONTAL_RADIUS = 15.0F;
   private static final float THREAT_Y_BUFFER = 3.0F;
   private static final List<HevHud.DamageIndicator> activeIndicators = new ArrayList<>();
   private static final Map<Integer, HevHud.ThreatIndicator> activeThreatIndicators = new HashMap<>();
   private static float threatScanTimer = 0.0F;
   private static float tickCounter = 0.0F;

   private static String keyOf(ResourceLocation id) {
      String p = id.getPath();
      int slash = p.lastIndexOf(47) + 1;
      String file = p.substring(slash);
      if (file.endsWith(".png")) {
         file = file.substring(0, file.length() - 4);
      }

      return file;
   }

   private static int iconOffX(ResourceLocation id) {
      return iconOffX(id, null, null);
   }

   private static int iconOffY(ResourceLocation id) {
      return iconOffY(id, null, null);
   }

   private static int iconOffX(ResourceLocation id, String ctx) {
      return iconOffX(id, ctx, null);
   }

   private static int iconOffY(ResourceLocation id, String ctx) {
      return iconOffY(id, ctx, null);
   }

   private static int iconOffX(ResourceLocation id, String ctx, String role) {
      HevHud.Vec2i v = resolveIconOffset(keyOf(id), ctx, role);
      return v == null ? 0 : v.x;
   }

   private static int iconOffY(ResourceLocation id, String ctx, String role) {
      HevHud.Vec2i v = resolveIconOffset(keyOf(id), ctx, role);
      return v == null ? 0 : v.y;
   }

   private static HevHud.Vec2i resolveIconOffset(String key, String ctx, String role) {
      if (ctx != null && !ctx.isEmpty() && role != null && !role.isEmpty()) {
         HevHud.Vec2i v = HevHud.HudTuning.iconOffsets.get(key + "@" + ctx + "#" + role);
         if (v != null) {
            return v;
         }
      }

      if (ctx != null && !ctx.isEmpty()) {
         HevHud.Vec2i v = HevHud.HudTuning.iconOffsets.get(key + "@" + ctx);
         if (v != null) {
            return v;
         }
      }

      return HevHud.HudTuning.iconOffsets.get(key);
   }

   private static int kernFor(char c) {
      Integer k = HevHud.HudTuning.digitKerning.get(Character.toString(c));
      return k == null ? 0 : k;
   }

   private static void sprDrawGeneric(Object g, ResourceLocation texId, int x, int y, int destW, int destH, HevHud.Rect prc, int color) {
      int fullW;
      int fullH;
      int u;
      int v;
      int rw;
      int rh;
      if (prc != null) {
         int[] tex = sizeOf(texId);
         if (tex[0] <= 0 || tex[1] <= 0) {
            return;
         }

         fullW = tex[0];
         fullH = tex[1];
         u = Math.max(0, Math.min(fullW, prc.left));
         v = Math.max(0, Math.min(fullH, prc.top));
         rw = Math.max(0, Math.min(fullW - u, prc.width()));
         rh = Math.max(0, Math.min(fullH - v, prc.height()));
         if (rw == 0 || rh == 0) {
            return;
         }
      } else {
         int[] texx = sizeOf(texId);
         if (texx[0] > 0 && texx[1] > 0) {
            fullW = texx[0];
            fullH = texx[1];
            u = 0;
            v = 0;
            rw = fullW;
            rh = fullH;
         } else {
            fullW = destW > 0 ? destW : 1;
            fullH = destH > 0 ? destH : 1;
            u = 0;
            v = 0;
            rw = fullW;
            rh = fullH;
         }
      }

      int outW = destW <= 0 ? rw : destW;
      int outH = destH <= 0 ? rh : destH;
      PoseStack m = ((GuiGraphics)g).pose();
      m.pushPose();
      float sx = (float)outW / rw;
      float sy = (float)outH / rh;
      m.translate(x, y, 0.0F);
      m.scale(sx, sy, 1.0F);
      int tinted = withOpacity(color, HUD_OPACITY);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor((tinted >> 16 & 0xFF) / 255.0F, (tinted >> 8 & 0xFF) / 255.0F, (tinted & 0xFF) / 255.0F, (tinted >> 24 & 0xFF) / 255.0F);
      ((GuiGraphics)g).blit(texId, 0, 0, u, v, rw, rh, fullW, fullH);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.disableBlend();
      m.popPose();
   }

   private static ResourceLocation tex(String name) {
      return ResourceLocation.tryBuild("hev_suit", "textures/gui/hud/" + name + ".png");
   }

   private static ResourceLocation ensureHlProcessed(ResourceLocation src) {
      return src;
   }

   private static int[] sizeOf(ResourceLocation id) {
      int[] cached = TEX_SIZE.get(id);
      if (cached != null && cached[0] > 0 && cached[1] > 0) {
         return cached;
      } else {
         try {
            ResourceManager rm = Minecraft.getInstance().getResourceManager();
            Optional<Resource> opt = rm.getResource(id);
            if (opt.isEmpty()) {
               if (!id.getPath().startsWith("hlalpha/")) {
                  System.err.println("[HEV] Missing HUD texture (will retry): " + id);
               }

               return new int[]{0, 0};
            } else {
               int[] var7;
               try (InputStream in = opt.get().open()) {
                  NativeImage img = NativeImage.read(in);
                  int[] sz = new int[]{img.getWidth(), img.getHeight()};
                  if (sz[0] > 0 && sz[1] > 0) {
                     TEX_SIZE.put(id, sz);
                  }

                  var7 = sz;
               }

               return var7;
            }
         } catch (IOException var10) {
            System.err.println("[HEV] Failed to read HUD texture (will retry): " + id + " -> " + var10);
            return new int[]{0, 0};
         }
      }
   }

   private static void drawImage(Object g, ResourceLocation id, int x, int y, int color) {
      ResourceLocation pid = ensureHlProcessed(id);
      int[] s = sizeOf(pid);
      if (s[0] > 0 && s[1] > 0) {
         sprDrawGeneric(g, pid, x, y, s[0], s[1], null, color);
      }
   }

   private static int withOpacity(int argb, float opacity) {
      int a = argb >>> 24 & 0xFF;
      int na = Math.max(0, Math.min(255, Math.round(a * opacity)));
      return na << 24 | argb & 16777215;
   }

   public static void setColdActive(boolean active) {
      coldActive = active;
   }

   public static void triggerElectricalAlert() {
      electricalAlertUntilMs = System.currentTimeMillis() + 5000L;
   }

   public static void clearElectricalAlert() {
      electricalAlertUntilMs = 0L;
   }

   public static void setRadiationActive(boolean active) {
      radiationActive = active;
   }

   public static void setBiohazardActive(boolean active) {
      biohazardActive = active;
   }

   private static boolean isElectricalActive() {
      return electricalAlertUntilMs > System.currentTimeMillis();
   }

   private static void drawImageScaled(Object g, ResourceLocation id, int x, int y, float scale, int color) {
      ResourceLocation pid = ensureHlProcessed(id);
      int[] s = sizeOf(pid);
      if (s[0] > 0 && s[1] > 0) {
         PoseStack m = ((GuiGraphics)g).pose();
         m.pushPose();
         m.scale(scale, scale, 1.0F);
         drawImage(g, pid, Math.round(x / scale), Math.round(y / scale), color);
         m.popPose();
      }
   }

   private static int drawIconBottomAlignedScaled(Object g, ResourceLocation id, int xLeft, int baselineY, float scale, int color) {
      return drawIconBottomAlignedScaled(g, id, xLeft, baselineY, scale, color, null, null);
   }

   private static int drawIconBottomAlignedScaled(Object g, ResourceLocation id, int xLeft, int baselineY, float scale, int color, String context) {
      return drawIconBottomAlignedScaled(g, id, xLeft, baselineY, scale, color, context, null);
   }

   private static int drawIconBottomAlignedScaled(Object g, ResourceLocation id, int xLeft, int baselineY, float scale, int color, String context, String role) {
      ResourceLocation pid = ensureHlProcessed(id);
      int[] s = sizeOf(pid);
      if (s[0] > 0 && s[1] > 0) {
         int offX = Math.round(iconOffX(id, context, role) * scale);
         int offY = Math.round(iconOffY(id, context, role) * scale);
         int yTop = baselineY - Math.round(s[1] * scale) + offY;
         drawImageScaled(g, pid, xLeft + offX, yTop, scale, color);
         return Math.round(s[0] * scale);
      } else {
         return 0;
      }
   }

   private static void drawCroppedImageScaled(Object g, ResourceLocation id, int x, int y, float scale, int color, HevHud.Rect prc, int destW, int destH) {
      PoseStack m = ((GuiGraphics)g).pose();
      m.pushPose();
      m.scale(scale, scale, 1.0F);
      sprDrawGeneric(g, id, Math.round(x / scale), Math.round(y / scale), destW, destH, prc, color);
      m.popPose();
   }

   private static int drawArmorGauge(Object g, int xLeft, int baselineY, float scale, int color, int armorPctClamped) {
      int[] baseSize = sizeOf(ICON_NOARMOR);
      if (baseSize[0] > 0 && baseSize[1] > 0) {
         int[] fullSize = sizeOf(ICON_ARMOR_ON);
         int baseOffX = Math.round(iconOffX(ICON_NOARMOR, "armor_icon") * scale);
         int baseOffY = Math.round(iconOffY(ICON_NOARMOR, "armor_icon") * scale);
         int baseYTop = baselineY - Math.round(baseSize[1] * scale) + baseOffY;
         drawImageScaled(g, ICON_NOARMOR, xLeft + baseOffX, baseYTop, scale, color);
         int alignShiftX = fullSize[0] > baseSize[0] ? (fullSize[0] - baseSize[0]) / 2 : 0;
         int advanceWidthPx = Math.max(baseSize[0], fullSize[0] - alignShiftX);
         if (armorPctClamped > 0 && fullSize[0] > 0 && fullSize[1] > 0) {
            int pctClamped100 = Math.min(100, armorPctClamped);
            int cropTop = Math.round(fullSize[1] * (100 - pctClamped100) * 0.01F);
            if (cropTop < fullSize[1]) {
               int fullOffX = Math.round(iconOffX(ICON_ARMOR_ON, "armor_icon") * scale) - Math.round(alignShiftX * scale);
               int fullOffY = Math.round(iconOffY(ICON_ARMOR_ON, "armor_icon") * scale);
               int fullYTopUncropped = baselineY - Math.round(fullSize[1] * scale) + fullOffY;
               int croppedYTop = fullYTopUncropped + Math.round(cropTop * scale);
               HevHud.Rect prc = new HevHud.Rect(0, cropTop, fullSize[0], fullSize[1]);
               drawCroppedImageScaled(g, ICON_ARMOR_ON, xLeft + fullOffX, croppedYTop, scale, color, prc, fullSize[0], fullSize[1] - cropTop);
            }
         }

         return Math.round(advanceWidthPx * scale);
      } else {
         return 0;
      }
   }

   private static int drawFlashlightGauge(Object g, int xLeft, int baselineY, float scale, int color, int battery, boolean isOn) {
      int[] baseSize = sizeOf(ICON_FLASH_EMPTY);
      if (baseSize[0] > 0 && baseSize[1] > 0) {
         int[] fullSize = sizeOf(ICON_FLASH_FULL);
         int[] beamSize = sizeOf(ICON_FLASH_BEAM);
         int baseOffX = Math.round(iconOffX(ICON_FLASH_EMPTY, "flashlight_icon") * scale);
         int baseOffY = Math.round(iconOffY(ICON_FLASH_EMPTY, "flashlight_icon") * scale);
         int baseYTop = baselineY - Math.round(baseSize[1] * scale) + baseOffY;
         drawImageScaled(g, ICON_FLASH_EMPTY, xLeft + baseOffX, baseYTop, scale, color);
         int advanceWidthPx = Math.max(baseSize[0], fullSize[0] + 1);
         int pctClamped = Math.max(0, Math.min(100, battery));
         if (pctClamped > 0 && fullSize[0] > 0 && fullSize[1] > 0) {
            int cropLeft = Math.round(fullSize[0] * (100 - pctClamped) * 0.01F);
            if (cropLeft < fullSize[0]) {
               int fullOffX = Math.round(iconOffX(ICON_FLASH_FULL, "flashlight_icon") * scale) + Math.round(1.0F * scale);
               int fullOffY = Math.round(iconOffY(ICON_FLASH_FULL, "flashlight_icon") * scale);
               int fullYTop = baselineY - Math.round(fullSize[1] * scale) + fullOffY;
               int croppedXLeft = xLeft + fullOffX + Math.round(cropLeft * scale);
               HevHud.Rect prc = new HevHud.Rect(cropLeft, 0, fullSize[0], fullSize[1]);
               drawCroppedImageScaled(g, ICON_FLASH_FULL, croppedXLeft, fullYTop, scale, color, prc, fullSize[0] - cropLeft, fullSize[1]);
            }
         }

         if (isOn && beamSize[0] > 0 && beamSize[1] > 0) {
            int beamOffX = Math.round(28.0F * scale) + baseOffX;
            drawImageScaled(g, ICON_FLASH_BEAM, xLeft + beamOffX, baseYTop, scale, color);
            advanceWidthPx = Math.max(advanceWidthPx, 28 + beamSize[0]);
         }

         return Math.round(advanceWidthPx * scale);
      } else {
         return 0;
      }
   }

   private static int measureDigitString(String text, float scale) {
      int w = 0;

      for (int i = 0; i < text.length(); i++) {
         ResourceLocation id = DIGITS.get(text.charAt(i));
         if (id != null) {
            int[] sz = sizeOf(id);
            if (sz[0] > 0) {
               w += Math.round((sz[0] - 1) * scale);
            }
         }
      }

      return w;
   }

   private static int drawDigitStringScaled(Object g, String text, int xLeft, int baselineY, float scale, int color) {
      return drawDigitStringScaled(g, text, xLeft, baselineY, scale, color, null);
   }

   private static int drawDigitStringScaled(Object g, String text, int xLeft, int baselineY, float scale, int color, String context) {
      int cursor = xLeft;

      for (int i = 0; i < text.length(); i++) {
         ResourceLocation id = DIGITS.get(text.charAt(i));
         if (id != null) {
            ResourceLocation pid = ensureHlProcessed(id);
            int[] sz = sizeOf(pid);
            if (sz[0] > 0 && sz[1] > 0) {
               String role = i == 0 ? "primary" : "secondary";
               int adv = drawIconBottomAlignedScaled(g, pid, cursor, baselineY, scale, color, context, role);
               int kern = kernFor(text.charAt(i));
               cursor += adv + Math.round(kern * scale) - Math.round(1.0F * scale);
            }
         }
      }

      return cursor - xLeft;
   }

   private static int drawDigitStringScaled(Object g, String text, int xLeft, int baselineY, float scale) {
      return drawDigitStringScaled(g, text, xLeft, baselineY, scale, HevSettings.hudPrimaryColor);
   }

   private static boolean isEntityDead(Entity entity) {
      return entity instanceof LivingEntity ? ((LivingEntity)entity).getHealth() <= 0.0F : false;
   }

   public static void render(GuiGraphics graphics) {
      class AS {
         ResourceLocation id;
         float sc;

         AS(String n, float s) {
            this.id = HevHud.tex(n);
            this.sc = s;
         }

         AS(ResourceLocation i, float s) {
            this.id = i;
            this.sc = s;
         }
      }

               if (HevSettings.hudEnabled) {
                  Minecraft client = Minecraft.getInstance();
                  Player player = client.player;
                  if (player != null && !client.options.hideGui) {
                     int width = client.getWindow().getGuiScaledWidth();
                     int height = client.getWindow().getGuiScaledHeight();
                     int[] d0sz = sizeOf(DIGITS.get('0'));
                     int baseDigitH = d0sz[1] > 0 ? d0sz[1] : 24;
                     int[] iconHsz = sizeOf(ICON_HEALTH);
                     int baseIconH = iconHsz[1] > 0 ? iconHsz[1] : 32;
                     int targetDigitH = Math.max(10, Math.min(18, Math.round(height * 0.03F)));
                     float uiDigitScale = (float)targetDigitH / baseDigitH * HevHud.HudTuning.digitScaleMul;
                     int targetIconH = Math.round(targetDigitH * 1.35F);
                     float uiIconScale = (float)targetIconH / baseIconH * HevHud.HudTuning.iconScaleMul;
                     int uiPAD = Math.max(6, Math.round(targetDigitH * 0.7F));
                     int uiGAP = Math.max(2, Math.round(targetDigitH * 0.25F));
                     int uiCOL_GAP = Math.max(6, Math.round(targetDigitH * 0.9F));
                     int uiBaseline = height - uiPAD + Math.round(HevHud.HudTuning.baselineOffsetY * uiDigitScale);
                     int PRIMARY = HevSettings.hudPrimaryColor;
                     int RED = -65536;
                     float raw = player.getHealth() + player.getAbsorptionAmount();
                     float maxH = Math.max(1.0F, player.getMaxHealth());
                     int hp = Math.round(Mth.clamp(raw / maxH * 100.0F, 0.0F, 100.0F));
                     int armorPct = Math.max(0, getScaledArmorValue(player));
                     ItemStack mainHand = player.getMainHandItem();
                     int loaded = mainHand.isEmpty() ? 0 : mainHand.getCount();
                     int reserve = mainHand.isEmpty() ? 0 : calculateTotalAmmo(player, mainHand.getItem());
                     String lStr = Integer.toString(Math.max(0, loaded));
                     String rStr = Integer.toString(Math.max(0, reserve));
                     boolean showO2 = player.isUnderWater() || player.getAirSupply() < player.getMaxAirSupply();
                     boolean showFire = player.isOnFire();
                     int smallGap = Math.max(4, Math.round(targetDigitH * 0.35F));
                     int baselineCenter = height / 2 + Math.round(HevHud.HudTuning.baselineOffsetY * uiDigitScale);
                     int digitsBaseCenter = baselineCenter
                        - Math.round(2.0F * uiDigitScale)
                        + Math.round(HevHud.HudTuning.digitBaselineOffsetY * uiDigitScale);
                     if (HevSettings.hudAlignmentMode) {
                        ArrayList<AS> items = new ArrayList<>();

                        for (String name : ALL_HUD_ASSETS) {
                           float sc = name.startsWith("digit_")
                              ? uiDigitScale
                              : (!name.endsWith("sm") && !name.endsWith("small") ? uiIconScale : uiIconScale * 0.75F);
                           items.add(new AS(name, sc));
                        }

                        for (char c = '0'; c <= '9'; c++) {
                           items.add(new AS(DIGITS.get(c), uiDigitScale));
                        }

                        int gap = Math.max(4, Math.round(targetDigitH * 0.35F));
                        int total = 0;
                        int count = 0;

                        for (AS a : items) {
                           int[] sz = sizeOf(a.id);
                           if (sz[0] > 0) {
                              if (count > 0) {
                                 total += gap;
                              }

                              total += Math.round(sz[0] * a.sc);
                              count++;
                           }
                        }

                        int start = (width - total) / 2;
                        int baselineAlign = baselineCenter;
                        int x = start;

                        for (AS ax : items) {
                           int[] sz = sizeOf(ax.id);
                           if (sz[0] > 0 && sz[1] > 0) {
                              if (x != start) {
                                 x += gap;
                              }

                              x += drawIconBottomAlignedScaled(graphics, ax.id, x, baselineAlign, ax.sc, PRIMARY, null);
                           }
                        }
                     } else {
                        ArrayList<ResourceLocation> statusIcons = new ArrayList<>();
                        ArrayList<String> statusContexts = new ArrayList<>();
                        if (showO2) {
                           statusIcons.add(ICON_O2);
                           statusContexts.add("status_o2_icon");
                        }

                        if (showFire) {
                           statusIcons.add(ICON_FIRE);
                           statusContexts.add("status_fire_icon");
                        }

                        if (coldActive) {
                           statusIcons.add(ICON_COLD);
                           statusContexts.add("status_cold_icon");
                        }

                        if (isElectricalActive()) {
                           statusIcons.add(ICON_ELECTRICAL);
                           statusContexts.add("status_electrical_icon");
                        }

                        if (radiationActive) {
                           statusIcons.add(ICON_RADIATION);
                           statusContexts.add("status_radiation_icon");
                        }

                        if (biohazardActive) {
                           statusIcons.add(ICON_BIOHAZARD);
                           statusContexts.add("status_biohazard_icon");
                        }

                        if (!statusIcons.isEmpty()) {
                           int statusBaseline = uiBaseline - Math.round(targetIconH + targetDigitH * 0.9F);
                           int statusX = uiPAD;
                           int statusSpacing = Math.max(6, Math.round(targetDigitH * 0.8F));

                           for (int idx = 0; idx < statusIcons.size(); idx++) {
                              ResourceLocation icon = statusIcons.get(idx);
                              String context = statusContexts.get(idx);
                              statusX += drawIconBottomAlignedScaled(graphics, icon, statusX, statusBaseline, uiIconScale * 0.65F, PRIMARY, context);
                              statusX += statusSpacing;
                           }
                        }

                        if (HevSettings.hudFlashlightEnabled && LAMBDYNLIGHTS_LOADED) {
                           int[] flashBaseSize = sizeOf(ICON_FLASH_EMPTY);
                           int[] flashFullSize = sizeOf(ICON_FLASH_FULL);
                           int[] flashBeamSize = sizeOf(ICON_FLASH_BEAM);
                           boolean flashOn = HevFlashlight.isOn();
                           int flashWidthPx = Math.max(flashBaseSize[0], flashFullSize[0] + 1);
                           flashWidthPx = Math.max(flashWidthPx, 28 + flashBeamSize[0]);
                           int flashX = width - uiPAD - Math.round(flashWidthPx * uiIconScale);
                           int flashBaselineY = uiPAD + Math.round(flashBaseSize[1] * uiIconScale);
                           int flashColor = HevFlashlight.isLowBattery() ? -65536 : PRIMARY;
                           drawFlashlightGauge(graphics, flashX, flashBaselineY, uiIconScale, flashColor, HevFlashlight.getBattery(), flashOn);
                        }

                        int xLeft = uiPAD;
                        if (HevSettings.hudHealthEnabled) {
                           int healthColor = hp < 20 ? -65536 : PRIMARY;
                           xLeft = uiPAD
                              + drawIconBottomAlignedScaled(graphics, ICON_HEALTH, uiPAD, uiBaseline, uiIconScale, healthColor, "health_icon")
                              + uiGAP;
                           int healthDigitsBase = uiBaseline
                              - Math.round(2.0F * uiDigitScale)
                              + Math.round(HevHud.HudTuning.digitBaselineOffsetY * uiDigitScale);
                           xLeft += drawDigitStringScaled(graphics, Integer.toString(hp), xLeft, healthDigitsBase, uiDigitScale, healthColor, "health_digits");
                        }

                        if (HevSettings.hudArmorEnabled) {
                           int armorDigitsBase = uiBaseline
                              - Math.round(2.0F * uiDigitScale)
                              + Math.round(HevHud.HudTuning.digitBaselineOffsetY * uiDigitScale);
                           int armorPctClamped = Math.max(0, armorPct);
                           if (HevSettings.hudHealthEnabled) {
                              int baseBarX1 = xLeft + Math.max(4, Math.round(targetDigitH * 0.25F));
                              int barX1 = baseBarX1 + Math.round(HevHud.HudTuning.healthArmorDividerOffsetX * uiDigitScale);
                              int barWidth = Math.max(1, Math.round(HevHud.HudTuning.healthArmorDividerWidth * uiDigitScale));
                              int barX2 = barX1 + barWidth;
                              int baseTop = uiBaseline - Math.round(16.0F * uiDigitScale);
                              int barTop = baseTop + Math.round(HevHud.HudTuning.healthArmorDividerTopOffset * uiDigitScale);
                              int barHeight = Math.max(1, Math.round(HevHud.HudTuning.healthArmorDividerHeight * uiDigitScale));
                              int barBot = barTop + barHeight + Math.round(HevHud.HudTuning.healthArmorDividerBottomOffset * uiDigitScale);
                              graphics.fill(barX1, barTop, barX2, barBot, withOpacity(PRIMARY, HUD_OPACITY));
                              xLeft = barX2 + uiCOL_GAP;
                           }

                           xLeft += drawArmorGauge(graphics, xLeft, uiBaseline, uiIconScale, PRIMARY, armorPctClamped) + uiGAP;
                           drawDigitStringScaled(graphics, Integer.toString(armorPctClamped), xLeft, armorDigitsBase, uiDigitScale, PRIMARY, "armor_digits");
                        }

                        if (HevSettings.hudAmmoEnabled && !mainHand.isEmpty()) {
                           int rWidth = measureDigitString(rStr, uiDigitScale);
                           int dividerGap = Math.max(6, Math.round(targetDigitH * 0.45F));
                           int startR = width - uiPAD - rWidth;
                           int digitsBase = uiBaseline - Math.round(2.0F * uiDigitScale) + Math.round(HevHud.HudTuning.digitBaselineOffsetY * uiDigitScale);
                           drawDigitStringScaled(graphics, rStr, startR, digitsBase, uiDigitScale, PRIMARY, "ammo_right_digits");
                           int barX1 = startR - dividerGap + Math.round(HevHud.HudTuning.ammoDividerOffsetX * uiDigitScale);
                           int barWidth = Math.max(1, Math.round(HevHud.HudTuning.ammoDividerWidth * uiDigitScale));
                           int barX2 = barX1 + barWidth;
                           int baseTop = uiBaseline - Math.round(16.0F * uiDigitScale);
                           int barTop = baseTop + Math.round(HevHud.HudTuning.ammoDividerTopOffset * uiDigitScale);
                           int barHeight = Math.max(1, Math.round(HevHud.HudTuning.ammoDividerHeight * uiDigitScale));
                           int barBot = barTop + barHeight + Math.round(HevHud.HudTuning.ammoDividerBottomOffset * uiDigitScale);
                           graphics.fill(barX1, barTop, barX2, barBot, withOpacity(PRIMARY, HUD_OPACITY));
                           int lWidth = measureDigitString(lStr, uiDigitScale);
                           int startL = barX1 - Math.max(6, Math.round(targetDigitH * 0.35F)) - lWidth;
                           drawDigitStringScaled(graphics, lStr, startL, digitsBase, uiDigitScale, PRIMARY, "ammo_left_digits");
                        }

                        if (HevSettings.damageIndicatorsEnabled) {
                           renderDamageIndicators(graphics, client);
                        }

                        if (HevSettings.threatIndicatorsEnabled) {
                           renderThreatIndicators(graphics, Minecraft.getInstance());
                        }
                     }
                  }
               }
   }

   public static void tick(Minecraft client) {
      tickCounter++;
         if (client.player != null && HevSettings.threatIndicatorsEnabled) {
            threatScanTimer++;
            if (threatScanTimer >= 20.0F) {
               scanForThreats(client);
               updateThreatIndicators(client);
               threatScanTimer = 0.0F;
            }
         }
   }

   public static int getScaledArmorValue(Player player) {
      int baseArmor = player.getArmorValue();
      double durabilityMultiplier = calculateArmorDurabilityMultiplier(player);
      return (int)(baseArmor * durabilityMultiplier * 5.0);
   }

   private static int calculateTotalAmmo(Player player, Item item) {
      if (!(item instanceof BowItem) && !(item instanceof CrossbowItem)) {
         int total = 0;

         for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() == item) {
               total += stack.getCount();
            }
         }

         return total;
      } else {
         int total = 0;

         for (int ix = 0; ix < player.getInventory().getContainerSize(); ix++) {
            ItemStack stack = player.getInventory().getItem(ix);
            if (stack.getItem() instanceof ArrowItem) {
               total += stack.getCount();
            }
         }

         return total;
      }
   }

   private static double calculateArmorDurabilityMultiplier(Player player) {
      double totalDurability = 0.0;
      int armorPieces = 0;
      EquipmentSlot[] armorSlots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

      for (EquipmentSlot armorSlot : armorSlots) {
         ItemStack armorPiece = player.getItemBySlot(armorSlot);
         if (!armorPiece.isEmpty() && (armorSlot != EquipmentSlot.CHEST || !armorPiece.getItem().getDescriptionId().toLowerCase().contains("elytra"))) {
            int maxDurability = armorPiece.getMaxDamage();
            if (maxDurability > 0) {
               int currentDamage = armorPiece.getDamageValue();
               double pieceDurability = (double)(maxDurability - currentDamage) / maxDurability;
               totalDurability += pieceDurability;
               armorPieces++;
            }
         }
      }

      return armorPieces > 0 ? totalDurability / armorPieces : 1.0;
   }

   private static void renderDamageIndicators(Object graphics, Minecraft client) {
      int width = client.getWindow().getGuiScaledWidth();
      int height = client.getWindow().getGuiScaledHeight();
      int centerX = width / 2;
      int centerY = height / 2;
      activeIndicators.removeIf(indicatorx -> {
         indicatorx.timeLeft -= 0.05F;
         return indicatorx.timeLeft <= 0.0F;
      });

      for (HevHud.DamageIndicator indicator : activeIndicators) {
         float alpha = Math.min(1.0F, indicator.timeLeft / 10.0F);
         int color = (int)(alpha * 119.0F) << 24 | 0xFF0000;
         Vec3 dir = indicator.direction.normalize();
         String dominantDirection = getDominantDirection(dir);
         int[] xPoints = new int[3];
         int[] yPoints = new int[3];
         switch (dominantDirection) {
            case "FRONT":
               xPoints[0] = centerX;
               yPoints[0] = centerY - 60;
               xPoints[1] = centerX - 40;
               yPoints[1] = centerY - 60 - 15;
               xPoints[2] = centerX + 40;
               yPoints[2] = centerY - 60 - 15;
               break;
            case "BACK":
               xPoints[0] = centerX;
               yPoints[0] = centerY + 60;
               xPoints[1] = centerX - 40;
               yPoints[1] = centerY + 60 + 15;
               xPoints[2] = centerX + 40;
               yPoints[2] = centerY + 60 + 15;
               break;
            case "LEFT":
               xPoints[0] = centerX - 60;
               yPoints[0] = centerY;
               xPoints[1] = centerX - 60 - 15;
               yPoints[1] = centerY - 40;
               xPoints[2] = centerX - 60 - 15;
               yPoints[2] = centerY + 40;
               break;
            case "RIGHT":
               xPoints[0] = centerX + 60;
               yPoints[0] = centerY;
               xPoints[1] = centerX + 60 + 15;
               yPoints[1] = centerY - 40;
               xPoints[2] = centerX + 60 + 15;
               yPoints[2] = centerY + 40;
         }

         fillTriangle(graphics, xPoints, yPoints, color);
      }
   }

   private static void scanForThreats(Minecraft client) {
      Player player = client.player;
      if (player != null) {
         Vec3 playerPos = player.position();
         AABB detectionBox = new AABB(playerPos.x - 15.0, playerPos.y - 3.0, playerPos.z - 15.0, playerPos.x + 15.0, playerPos.y + 3.0, playerPos.z + 15.0);

         for (Entity entity : client.level
            .getEntitiesOfClass(
               Entity.class,
               detectionBox,
               entityx -> (entityx instanceof Monster || entityx instanceof Enemy)
                  && !entityx.isRemoved()
                  && entityx.isAlive()
                  && Math.sqrt(Math.pow(entityx.getX() - playerPos.x, 2.0) + Math.pow(entityx.getZ() - playerPos.z, 2.0)) <= 15.0
                  && Math.abs(entityx.getY() - playerPos.y) <= 3.0
            )) {
            if (!activeThreatIndicators.containsKey(entity.getId())) {
               Vec3 direction = entity.position().subtract(playerPos);
               double rad = Math.toRadians(player.getYRot());
               double forwardX = -Math.sin(rad);
               double forwardZ = Math.cos(rad);
               double rightX = -Math.cos(rad);
               double rightZ = -Math.sin(rad);
               double localX = direction.x * rightX + direction.z * rightZ;
               double localZ = direction.x * forwardX + direction.z * forwardZ;
               activeThreatIndicators.put(entity.getId(), new HevHud.ThreatIndicator(entity, new Vec3(localX, direction.y, localZ)));
            }
         }
      }
   }

   private static void updateThreatIndicators(Minecraft client) {
      if (client.player != null) {
         Vec3 playerPos = client.player.position();
         float playerYaw = client.player.getYRot();
         Iterator<Entry<Integer, HevHud.ThreatIndicator>> it = activeThreatIndicators.entrySet().iterator();

         while (it.hasNext()) {
            Entry<Integer, HevHud.ThreatIndicator> entry = it.next();
            HevHud.ThreatIndicator indicator = entry.getValue();
            double horizontalDistance = Math.sqrt(Math.pow(indicator.entity.getX() - playerPos.x, 2.0) + Math.pow(indicator.entity.getZ() - playerPos.z, 2.0));
            double yDiff = Math.abs(indicator.entity.getY() - playerPos.y);
            if (indicator.isActive && !indicator.entity.isRemoved() && !isEntityDead(indicator.entity) && !(horizontalDistance > 15.0) && !(yDiff > 3.0)) {
               indicator.update(playerPos, playerYaw);
            } else {
               it.remove();
            }
         }
      }
   }

   private static void renderThreatIndicators(Object graphics, Minecraft client) {
      int width = client.getWindow().getGuiScaledWidth();
      int height = client.getWindow().getGuiScaledHeight();
      int centerX = width / 2;
      int centerY = height / 2;

      for (HevHud.ThreatIndicator indicator : activeThreatIndicators.values()) {
         if (indicator.isActive) {
            float pulseProgress = tickCounter % 40.0F / 40.0F;
            float pulseValue = (Mth.sin(pulseProgress * 2.0F * (float) Math.PI) + 1.0F) / 2.0F;
            float alpha = 0.3F + pulseValue * 0.6F;
            int color = (int)(alpha * 255.0F) << 24 | 16753920;
            String dominantDirection = getDominantDirection(indicator.currentDirection);
            int[] xPoints = new int[3];
            int[] yPoints = new int[3];
            switch (dominantDirection) {
               case "FRONT":
                  xPoints[0] = centerX;
                  yPoints[0] = centerY - 20;
                  xPoints[1] = centerX - 15;
                  yPoints[1] = centerY - 20 - 5;
                  xPoints[2] = centerX + 15;
                  yPoints[2] = centerY - 20 - 5;
                  break;
               case "BACK":
                  xPoints[0] = centerX;
                  yPoints[0] = centerY + 20;
                  xPoints[1] = centerX - 15;
                  yPoints[1] = centerY + 20 + 5;
                  xPoints[2] = centerX + 15;
                  yPoints[2] = centerY + 20 + 5;
                  break;
               case "LEFT":
                  xPoints[0] = centerX - 20;
                  yPoints[0] = centerY;
                  xPoints[1] = centerX - 20 - 5;
                  yPoints[1] = centerY - 15;
                  xPoints[2] = centerX - 20 - 5;
                  yPoints[2] = centerY + 15;
                  break;
               case "RIGHT":
                  xPoints[0] = centerX + 20;
                  yPoints[0] = centerY;
                  xPoints[1] = centerX + 20 + 5;
                  yPoints[1] = centerY - 15;
                  xPoints[2] = centerX + 20 + 5;
                  yPoints[2] = centerY + 15;
            }

            fillTriangle(graphics, xPoints, yPoints, color);
         }
      }
   }

   private static String getDominantDirection(Vec3 localDir) {
      double angle = Math.atan2(localDir.x, localDir.z);
      if (angle > -Math.PI / 4 && angle <= Math.PI / 4) {
         return "FRONT";
      } else if (angle > Math.PI / 4 && angle <= Math.PI * 3.0 / 4.0) {
         return "RIGHT";
      } else {
         return angle <= -Math.PI / 4 && angle > -Math.PI * 3.0 / 4.0 ? "LEFT" : "BACK";
      }
   }

   private static void fillTriangle(Object graphics, int[] xPoints, int[] yPoints, int color) {
      int minY = Math.min(Math.min(yPoints[0], yPoints[1]), yPoints[2]);
      int maxY = Math.max(Math.max(yPoints[0], yPoints[1]), yPoints[2]);

      for (int y = minY; y <= maxY; y++) {
         List<Integer> intersections = new ArrayList<>();

         for (int i = 0; i < 3; i++) {
            int j = (i + 1) % 3;
            int x1 = xPoints[i];
            int y1 = yPoints[i];
            int x2 = xPoints[j];
            int y2 = yPoints[j];
            if (y1 <= y && y2 > y || y2 <= y && y1 > y) {
               intersections.add(x1 + (y - y1) * (x2 - x1) / (y2 - y1));
            }
         }

         if (intersections.size() >= 2) {
            int x1 = Math.min(intersections.get(0), intersections.get(1));
            int x2 = Math.max(intersections.get(0), intersections.get(1));
            ((GuiGraphics)graphics).fill(x1, y, x2, y + 1, color);
         }
      }
   }

   public static void addDamageIndicator(Vec3 damageSource, Vec3 playerPos, float playerYaw, float playerPitch) {
      Vec3 direction = damageSource.subtract(playerPos).normalize();
      double rad = Math.toRadians(playerYaw);
      double forwardX = -Math.sin(rad);
      double forwardZ = Math.cos(rad);
      double rightX = -Math.cos(rad);
      double rightZ = -Math.sin(rad);
      double localX = direction.x * rightX + direction.z * rightZ;
      double localZ = direction.x * forwardX + direction.z * forwardZ;
      activeIndicators.add(new HevHud.DamageIndicator(new Vec3(localX, direction.y, localZ)));
   }

   private static class DamageIndicator {
      final Vec3 direction;
      float timeLeft;

      DamageIndicator(Vec3 direction) {
         this.direction = direction;
         this.timeLeft = 20.0F;
      }
   }

   private static class HudTuning {
      static float iconScaleMul = 1.0F;
      static float digitScaleMul = 1.0F;
      static int baselineOffsetY = 0;
      static int digitBaselineOffsetY = 0;
      static int healthArmorDividerOffsetX = 0;
      static int healthArmorDividerTopOffset = -20;
      static int healthArmorDividerBottomOffset = 0;
      static int healthArmorDividerWidth = 1;
      static int healthArmorDividerHeight = 35;
      static int ammoDividerOffsetX = 0;
      static int ammoDividerTopOffset = -20;
      static int ammoDividerBottomOffset = 0;
      static int ammoDividerWidth = 1;
      static int ammoDividerHeight = 35;
      static final Map<String, HevHud.Vec2i> iconOffsets = createIconOffsets();
      static final Map<String, Integer> digitKerning = createDigitKerning();

      private static Map<String, HevHud.Vec2i> createIconOffsets() {
         Map<String, HevHud.Vec2i> map = new HashMap<>();
         put(map, "armoron", 0, 5);
         put(map, "armorsmall", 0, 0);
         put(map, "biohazard", 0, 0);
         put(map, "biohazardsm", 0, 0);
         put(map, "cold", 0, 0);
         put(map, "coldsm", 0, 0);
         put(map, "eletrical", 0, 0);
         put(map, "eletricalsm", 0, 0);
         put(map, "fire", 0, 0);
         put(map, "firesm", 0, 0);
         put(map, "health", 0, 3);
         put(map, "lightoff", 0, 0);
         put(map, "lighton", 0, 0);
         put(map, "nervegas", 0, 0);
         put(map, "nervegassm", 0, 0);
         put(map, "noarmor", 0, 5);
         put(map, "noarmorsmall", 0, 0);
         put(map, "oxygen", 0, 0);
         put(map, "oxygensm", 0, 0);
         put(map, "radiation", 0, 0);
         put(map, "radiationsm", 0, 0);
         put(map, "waste", 0, 0);
         put(map, "wastesm", 0, 0);

         for (int d = 0; d <= 9; d++) {
            put(map, "digit_" + d, 0, 0);
         }

         return Map.copyOf(map);
      }

      private static Map<String, Integer> createDigitKerning() {
         Map<String, Integer> map = new HashMap<>();

         for (int d = 0; d <= 9; d++) {
            map.put(Integer.toString(d), 0);
         }

         return Map.copyOf(map);
      }

      private static void put(Map<String, HevHud.Vec2i> map, String key, int x, int y) {
         map.put(key, new HevHud.Vec2i(x, y));
      }
   }

   private static class Rect {
      int left;
      int top;
      int right;
      int bottom;

      Rect(int l, int t, int r, int b) {
         this.left = l;
         this.top = t;
         this.right = r;
         this.bottom = b;
      }

      int width() {
         return this.right - this.left;
      }

      int height() {
         return this.bottom - this.top;
      }
   }

   private static class ThreatIndicator {
      final Entity entity;
      Vec3 currentDirection;
      boolean isActive;

      ThreatIndicator(Entity entity, Vec3 direction) {
         this.entity = entity;
         this.currentDirection = direction;
         this.isActive = true;
      }

      public void update(Vec3 playerPos, float playerYaw) {
         if (!this.entity.isRemoved() && !HevHud.isEntityDead(this.entity)) {
            Vec3 entityPos = this.entity.position();
            Vec3 directionVec = entityPos.subtract(playerPos).normalize();
            double rad = Math.toRadians(playerYaw);
            double forwardX = -Math.sin(rad);
            double forwardZ = Math.cos(rad);
            double rightX = -Math.cos(rad);
            double rightZ = -Math.sin(rad);
            double localX = directionVec.x * rightX + directionVec.z * rightZ;
            double localZ = directionVec.x * forwardX + directionVec.z * forwardZ;
            this.currentDirection = new Vec3(localX, directionVec.y, localZ);
         } else {
            this.isActive = false;
         }
      }
   }

   private static class Vec2i {
      int x;
      int y;

      Vec2i() {
      }

      Vec2i(int x, int y) {
         this.x = x;
         this.y = y;
      }
   }
}
