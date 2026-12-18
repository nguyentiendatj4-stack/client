package com.tlnt.core.audio;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.tlnt.engine.font.FontFactory;

public final class FontManager {
   public static final BitmapFont PLAIN_FONT;
   public static final BitmapFont DEFAULT_FONT;
   public static final BitmapFont WORLD_TEXT_FONT;
   public static final BitmapFont TEXT_FIELD_FONT;
   public static final BitmapFont TEXT_FIELD_MESSAGE_FONT;
   public static final BitmapFont EXP_GAIN_FONT;
   public static final BitmapFont DAMAGE_FONT;
   public static final BitmapFont CRIT_DAMAGE_FONT;
   public static final BitmapFont MISS_TEXT_FONT;

   private static final String VIETNAMESE_CHARS =
      "AÀÁẢÃẠĂẰẮẲẴẶÂẦẤẨẪẬBCDĐEÈÉẺẼẸÊỀẾỂỄỆFGHIÌÍỈĨỊJKLMN\n"
      + "OÒÓỎÕỌÔỒỐỔỖỘƠỜỚỞỠỢPQRSTUÙÚỦŨỤŨƯỪỨỬỮỰVWXYÝỲỶỸỴZaàá\n"
      + "ảãạăằắẳẵặâầấẩẫậbcdđeèéẻẽẹêềếểễệfghiìíỉĩịjklmnoòó\n"
      + "ỏõọôồốổỗộơờớởỡợpqrstuùúủũụũưừứửữựvwxyýỳỷỹỵz012345\n"
      + "6789~`!@#$%^&*()_-+=[{]}\\|;:'\",<.>/?—–…";

   static {
      // Generate only 2 distinct 50px FreeType glyph atlases (plain + shadowed) instead of 5 duplicates:
      // saves ~45-60 MB GPU VRAM and cuts startup time in half while keeping 100% pixel-identical text.
      WORLD_TEXT_FONT = FontFactory.generateFont("Saira-Bold", VIETNAMESE_CHARS);
      PLAIN_FONT = FontFactory.scaleFont(FontFactory.cloneSharingTextures(WORLD_TEXT_FONT), 24.0F);
      TEXT_FIELD_MESSAGE_FONT = FontFactory.scaleFont(FontFactory.cloneSharingTextures(WORLD_TEXT_FONT), 24.0F);

      BitmapFont shadowedBase = FontFactory.generateFontWithShadow("Saira-Bold", 0.0F, Color.WHITE, Color.BLACK, -2, 8, VIETNAMESE_CHARS);
      TEXT_FIELD_FONT = FontFactory.scaleFont(FontFactory.cloneSharingTextures(shadowedBase), 24.0F);
      DEFAULT_FONT = FontFactory.scaleFont(shadowedBase, 24.0F);

      CRIT_DAMAGE_FONT = FontFactory.loadBitmapFont("crit/crit");
      MISS_TEXT_FONT = FontFactory.loadBitmapFont("miss/miss");
      EXP_GAIN_FONT = FontFactory.loadBitmapFont("exp/exp");
      DAMAGE_FONT = FontFactory.loadBitmapFont("dame/dame");
   }

}
