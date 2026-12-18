package com.tlnt.model.character;

import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectMap;
import com.badlogic.gdx.utils.OrderedMap;
import com.tlnt.util.JsonUiBuilder;

public final class CharacterTemplate {
   public static final ObjectMap<Integer, CharacterTemplate> REGISTRY = new OrderedMap<>();
   public int id;
   public String name;
   public String skeletonPath;
   public String avatarIconPath;
   public String infoTableJson;
   public float[] statRatings;
   public boolean selectable;
   public JsonUiBuilder uiBuilder = new JsonUiBuilder();
   public Table infoTable;

   public static void clearAll() {
      synchronized (REGISTRY) {
         REGISTRY.clear();
      }
   }

   public static void register(CharacterTemplate template) {
      synchronized (REGISTRY) {
         REGISTRY.put(template.id, template);
      }
   }

   public static void replaceAll(java.util.List<CharacterTemplate> templates) {
      synchronized (REGISTRY) {
         REGISTRY.clear();
         if (templates != null) {
            for (int i = 0; i < templates.size(); i++) {
               CharacterTemplate t = templates.get(i);
               if (t != null) {
                  REGISTRY.put(t.id, t);
               }
            }
         }
      }
   }

   public static CharacterTemplate getById(int id) {
      synchronized (REGISTRY) {
         return REGISTRY.get(id);
      }
   }

   public static Array<CharacterTemplate> getSelectable() {
      Array<CharacterTemplate> result = new Array<>();
      synchronized (REGISTRY) {
         for (ObjectMap.Entry<Integer, CharacterTemplate> entry : REGISTRY.entries()) {
            CharacterTemplate template = entry.value;
            if (template != null && template.selectable) {
               result.add(template);
            }
         }
      }
      return result;
   }

   public CharacterTemplate(int id, String name, String skeletonPath, String avatarIconPath, String infoTableJson, float[] statRatings, boolean selectable) {
      this.id = id;
      this.name = name;
      this.skeletonPath = skeletonPath;
      this.avatarIconPath = avatarIconPath;
      this.infoTableJson = infoTableJson;
      this.statRatings = statRatings;
      this.selectable = selectable;
   }
}
