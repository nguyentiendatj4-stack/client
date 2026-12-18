package com.tlnt.model.guide;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.ObjectMap;

public final class GuideCategory implements Disposable {
   public static volatile boolean dirty;
   public static ObjectMap<Integer, GuideCategory> byId = new ObjectMap<>();
   public static Array<GuideCategory> all = new Array<>();
   public int id;
   public String name;
   public String iconPath;
   public Array<GuideTopic> topics = new Array<>();

   public static synchronized void register(GuideCategory category) {
      byId.put(category.id, category);
      all.add(category);
   }

   public static synchronized void clearAll() {
      byId.clear();
      all.clear();
   }

   public static synchronized void replaceAllPreservingItems(Array<GuideCategory> newCategories) {
      if (newCategories == null) {
         return;
      }
      for (int i = 0; i < newCategories.size; i++) {
         GuideCategory nextCat = newCategories.get(i);
         GuideCategory prevCat = byId.get(nextCat.id);
         if (prevCat != null && prevCat.topics != null && nextCat.topics != null) {
            for (int j = 0; j < nextCat.topics.size; j++) {
               GuideTopic nextTopic = nextCat.topics.get(j);
               for (int k = 0; k < prevCat.topics.size; k++) {
                  GuideTopic prevTopic = prevCat.topics.get(k);
                  if (prevTopic != null && prevTopic.id == nextTopic.id && prevTopic.items != null) {
                     nextTopic.items = prevTopic.items;
                     break;
                  }
               }
            }
         }
      }
      byId.clear();
      all.clear();
      for (int i = 0; i < newCategories.size; i++) {
         GuideCategory cat = newCategories.get(i);
         byId.put(cat.id, cat);
         all.add(cat);
      }
      dirty = true;
   }

   public static synchronized Array<GuideCategory> getAll() {
      return new Array<>(all);
   }

   public static synchronized GuideCategory getOrCreate(int id) {
      if (!byId.containsKey(id)) {
         byId.put(id, new GuideCategory());
      }

      return byId.get(id);
   }

   @Override
   public final void dispose() {
      this.name = null;
   }
}
