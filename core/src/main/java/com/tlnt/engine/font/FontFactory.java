package com.tlnt.engine.font;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.utils.ObjectMap;
import com.github.tommyettinger.textra.Font;

public final class FontFactory {
   public static final ObjectMap<String, Font> fontCache = new ObjectMap<>();

   public static BitmapFont loadBitmapFont(String fontName) {
      FileHandle fontFile = Gdx.files.internal("fonts/" + fontName + ".fnt");
      BitmapFont font;
      (font = new BitmapFont(fontFile, false))
         .getRegion()
         .getTexture()
         .setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
      return font;
   }

   public static BitmapFont generateFont(String fontName, String characters) {
      int shadowOffsetX = 0;
      int shadowOffsetY = 0;
      return generateTtfFont(
         fontName, 0.0F, Color.BLACK, Color.BLACK, shadowOffsetX, shadowOffsetY, 0, 0, characters
      );
   }

   public static BitmapFont generateFontWithShadow(String fontName, float borderWidth, Color borderColor, Color shadowColor, int shadowOffsetX, int shadowOffsetY, String characters) {
      return generateTtfFont(fontName, 0.0F, borderColor, shadowColor, shadowOffsetX, shadowOffsetY, 0, 0, characters);
   }

   public static BitmapFont generateTtfFont(String fontName, float borderWidth, Color borderColor, Color shadowColor, int shadowOffsetX, int shadowOffsetY, int spaceX, int spaceY, String characters) {
      FreeTypeFontGenerator generator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/" + fontName + ".ttf"));
      try {
         FreeTypeFontGenerator.FreeTypeFontParameter parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
         parameter.characters = characters;
         parameter.size = 50;
         parameter.color = Color.WHITE;
         parameter.minFilter = Texture.TextureFilter.MipMapLinearLinear;
         parameter.magFilter = Texture.TextureFilter.Linear;
         parameter.genMipMaps = true;
         parameter.borderWidth = borderWidth;
         parameter.borderColor = borderColor;
         parameter.shadowColor = shadowColor;
         parameter.shadowOffsetX = shadowOffsetX;
         parameter.shadowOffsetY = shadowOffsetY;
         parameter.spaceX = spaceX;
         parameter.spaceY = spaceY;
         parameter.kerning = true;
         return generator.generateFont(parameter);
      } finally {
         // Free native FreeType face + loaded TTF buffer immediately (prevents permanent native RAM leak).
         generator.dispose();
      }
   }

   /**
    * Creates an independent {@link BitmapFont} (own scale, tint, and cache) that shares the exact same GPU
    * glyph atlas textures as {@code source}. Eliminates duplicate 50px mipmapped font atlases (~15-20 MB VRAM each)
    * with 100% pixel-identical text rendering.
    */
   public static BitmapFont cloneSharingTextures(BitmapFont source) {
      BitmapFont.BitmapFontData src = source.getData();
      BitmapFont.BitmapFontData dst = new BitmapFont.BitmapFontData();
      dst.name = src.name;
      dst.imagePaths = src.imagePaths;
      dst.fontFile = src.fontFile;
      dst.flipped = src.flipped;
      dst.padTop = src.padTop;
      dst.padRight = src.padRight;
      dst.padBottom = src.padBottom;
      dst.padLeft = src.padLeft;
      dst.lineHeight = src.lineHeight;
      dst.capHeight = src.capHeight;
      dst.ascent = src.ascent;
      dst.descent = src.descent;
      dst.down = src.down;
      dst.blankLineScale = src.blankLineScale;
      dst.scaleX = src.scaleX;
      dst.scaleY = src.scaleY;
      dst.markupEnabled = src.markupEnabled;
      dst.cursorX = src.cursorX;
      dst.missingGlyph = src.missingGlyph;
      dst.spaceXadvance = src.spaceXadvance;
      dst.xHeight = src.xHeight;
      dst.breakChars = src.breakChars;
      dst.xChars = src.xChars;
      dst.capChars = src.capChars;
      for (int p = 0; p < src.glyphs.length; p++) {
         if (src.glyphs[p] != null) {
            dst.glyphs[p] = src.glyphs[p];
         }
      }
      BitmapFont clone = new BitmapFont(dst, source.getRegions(), source.usesIntegerPositions());
      clone.setOwnsTexture(false);
      return clone;
   }

   public static BitmapFont scaleFont(BitmapFont font, float scale) {
      return scaleAndTintFont(font, scale, Color.WHITE.r, Color.WHITE.g, Color.WHITE.b, Color.WHITE.a);
   }

   public static BitmapFont scaleAndTintFont(BitmapFont font, float scale, float r, float g, float b, float a) {
      if (font == null) {
         return null;
      } else {
         scale *= 2.0F;
         font.getData().setScale(scale / 100.0F);
         font.setColor(r, g, b, a);
         return font;
      }
   }

   public static BitmapFont scaleFontWithColor(BitmapFont font, float scale, Color color) {
      return scaleAndTintFont(font, scale, color.r, color.g, color.b, color.a);
   }

   public static Font getCachedTextraFont(BitmapFont bitmapFont, int size) {
      Color color = Color.WHITE;
      String key = bitmapFont.hashCode() + "_" + size;
      Font font;
      if ((font = fontCache.get(key)) == null) {
         scaleFontWithColor(bitmapFont, (float)size, color);
         font = new Font(bitmapFont);
         fontCache.put(key, font);
      }

      return font;
   }

   public static Font createTextraFontWithLineHeight(BitmapFont bitmapFont, int size, float lineHeight) {
      String key = bitmapFont.hashCode() + "_" + size + "_lh_" + Math.round(lineHeight * 100.0F);
      Font cached = fontCache.get(key);
      if (cached == null) {
         scaleFontWithColor(bitmapFont, (float)size, Color.WHITE);
         cached = new Font(bitmapFont).adjustLineHeight(lineHeight);
         fontCache.put(key, cached);
      }
      return cached;
   }
}
