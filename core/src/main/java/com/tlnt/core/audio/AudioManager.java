package com.tlnt.core.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ObjectMap;
import com.badlogic.gdx.utils.ObjectSet;
import com.tlnt.core.Settings;
import com.tlnt.core.TaskScheduler;
import com.tlnt.world.entity.player.PlayerEntity;
import java.util.concurrent.TimeUnit;

public final class AudioManager {
   public static float musicVolume = 0.5F;
   public static float soundVolume = 0.5F;
   public static AssetManager assetManager = new AssetManager();
   public static ObjectMap<String, String> audioPaths = new ObjectMap<>();
   public static ObjectMap<String, Music> diskMusicCache = new ObjectMap<>();
   public static ObjectMap<String, Sound> externalSoundCache = new ObjectMap<>();
   public static ObjectMap<Object, ObjectMap<Sound, Long>> loopedSoundIds = new ObjectMap<>();
   public static ObjectSet<Music> playingMusic = new ObjectSet<>();
   private static volatile Music currentMusic = null;
   private static volatile int fadeGeneration = 0;

   public static void setMusicVolume(float volume) {
      Settings.saveMusicVolume(volume);
      musicVolume = volume / 100.0F;
      fadeGeneration++;
      ObjectSet.ObjectSetIterator it = playingMusic.iterator();

      while (it.hasNext()) {
         ((Music)it.next()).setVolume(musicVolume);
      }
   }

   public static void setSoundVolume(float volume) {
      Settings.saveSoundVolume(volume);
      soundVolume = volume / 100.0F;

      for (Object owner : loopedSoundIds.keys()) {
         ObjectMap<Sound, Long> sounds;
         ObjectMap.Keys it = (sounds = loopedSoundIds.get(owner)).keys().iterator();

         while (it.hasNext()) {
            Sound sound;
            (sound = (Sound)it.next()).setVolume(sounds.get(sound, -1L), soundVolume);
         }
      }
   }

   public static int getMusicVolumePercent() {
      return (int)(musicVolume * 100.0F);
   }

   public static int getSoundVolumePercent() {
      return (int)(soundVolume * 100.0F);
   }

   public static boolean isFinished() {
      return assetManager.isFinished();
   }

   public static void finishLoading() {
      if (!assetManager.isFinished()) {
         assetManager.finishLoading();
      }
   }

   /**
    * Reloads external DataGame audio overrides ({@code sounds/<name>.ogg|.mp3|.wav}) on the GL thread so
    * newly downloaded audio patches take effect without rebuilding the client.
    */
   public static void reloadExternalOverrides() {
      try {
         FileHandle extDir = com.tlnt.util.FileStorage.getExternalFile("sounds");
         if (extDir == null || !extDir.exists() || !extDir.isDirectory()) {
            return;
         }
         FileHandle[] files = extDir.list();
         if (files == null) {
            return;
         }
         for (FileHandle f : files) {
            if (f == null || f.isDirectory()) {
               continue;
            }
            String ext = f.extension().toLowerCase();
            if (!ext.equals("ogg") && !ext.equals("mp3") && !ext.equals("wav")) {
               continue;
            }
            String stem = f.nameWithoutExtension();
            // BGM files follow sound_<n> naming or musics list; everything else is SFX.
            boolean isBgm = stem.startsWith("sound_") || diskMusicCache.containsKey(stem);
            if (isBgm) {
               try {
                  Music old = diskMusicCache.remove(stem);
                  if (old != null && !old.equals(currentMusic)) {
                     old.dispose();
                  }
                  diskMusicCache.put(stem, Gdx.audio.newMusic(f));
                  audioPaths.put(stem, f.path());
               } catch (Throwable ignored) {
               }
            } else {
               try {
                  Sound oldSfx = externalSoundCache.remove(stem);
                  if (oldSfx != null) {
                     oldSfx.dispose();
                  }
                  externalSoundCache.put(stem, Gdx.audio.newSound(f));
                  audioPaths.put(stem, f.path());
               } catch (Throwable ignored) {
               }
            }
         }
      } catch (Throwable ignored) {
      }
   }

   public static void playMusic(final String musicName) {
      if (!assetManager.isFinished()) {
         TaskScheduler.schedule(new PlayMusicTask(musicName), 1000L, TimeUnit.MILLISECONDS);
      } else if (Gdx.app != null) {
         // Always touch OpenALMusic on the main GL thread (TaskScheduler / Netty thread calling play()
         // concurrently with OpenALLwjgl3Audio.update() corrupts JOrbis/JLayer stream buffers!).
         Gdx.app.postRunnable(new Runnable() {
            @Override
            public void run() {
               try {
                  Music resolved = diskMusicCache.get(musicName);
                  if (resolved == null) {
                     String path = audioPaths.get(musicName);
                     if (path == null || !assetManager.isLoaded(path)) {
                        return;
                     }
                     resolved = assetManager.get(path);
                  }
                  final Music music = resolved;
                  // Keep same BGM looping uninterrupted across adjacent maps of the same region
                  if (music.equals(currentMusic) && music.isPlaying()) {
                     music.setVolume(musicVolume);
                     music.setLooping(true);
                     return;
                  }
                  // Smooth 500ms crossfade out of previous biome music while fading in new track!
                  final Music oldMusic = currentMusic;
                  final int gen = ++fadeGeneration;
                  if (oldMusic != null && !oldMusic.equals(music) && oldMusic.isPlaying()) {
                     final float oldStartVol = musicVolume;
                     final int outSteps = 5;
                     for (int s = 1; s <= outSteps; s++) {
                        final float outFrac = Math.max(0.0F, 1.0F - ((float)s / (float)outSteps));
                        final boolean isLast = (s == outSteps);
                        TaskScheduler.schedule(new Runnable() {
                           @Override
                           public void run() {
                              if (Gdx.app != null) {
                                 Gdx.app.postRunnable(new Runnable() {
                                    @Override
                                    public void run() {
                                       try {
                                          if (isLast) {
                                             oldMusic.stop();
                                             playingMusic.remove(oldMusic);
                                          } else if (oldMusic.isPlaying()) {
                                             oldMusic.setVolume(oldStartVol * outFrac);
                                          }
                                       } catch (Exception ignored) {
                                       }
                                    }
                                 });
                              }
                           }
                        }, s * 95L, TimeUnit.MILLISECONDS);
                     }
                  }
                  stopOtherMusic(oldMusic != null && !oldMusic.equals(music) ? oldMusic : music);
                  currentMusic = music;
                  playingMusic.add(music);
                  music.setLooping(true);
                  final float targetVol = musicVolume;
                  if (targetVol <= 0.001F) {
                     music.setVolume(0.0F);
                     music.play();
                  } else {
                     music.setVolume(targetVol * 0.12F);
                     music.play();
                     final int steps = 7;
                     for (int step = 1; step <= steps; step++) {
                        final float frac = 0.12F + 0.88F * ((float)step / (float)steps);
                        TaskScheduler.schedule(new Runnable() {
                           @Override
                           public void run() {
                              if (Gdx.app != null && gen == fadeGeneration) {
                                 Gdx.app.postRunnable(new Runnable() {
                                    @Override
                                    public void run() {
                                       if (gen == fadeGeneration && music.equals(currentMusic) && music.isPlaying()) {
                                          music.setVolume(musicVolume * frac);
                                       }
                                    }
                                 });
                              }
                           }
                        }, step * 100L, TimeUnit.MILLISECONDS);
                     }
                  }
               } catch (Exception e) {
                  stopOtherMusic(null);
                  currentMusic = null;
                  System.out.println(e.getMessage());
               }
            }
         });
      }
   }

   public static void stopOtherMusic(Music keep) {
      ObjectSet.ObjectSetIterator it = playingMusic.iterator();

      while (it.hasNext()) {
         Music music;
         if (!(music = (Music)it.next()).equals(keep)) {
            music.stop();
            it.remove();
         }
      }
   }

   public static long playSound(String soundName) {
      return playSound(soundName, null);
   }

   public static long playSound(String soundName, Vector2 position) {
      float distanceScale = 1.0F;
      float pan = 0.0F;
      if (position != null && PlayerEntity.getInstance() != null) {
         Vector2 playerPos = PlayerEntity.getInstance().getCenterPosition();
         float dst = position.dst(playerPos);
         if (dst > 11.0F) {
            return -1L;
         }
         // Smooth linear falloff from 2.5m..11m + subtle 2D stereo panning (-0.65 left .. +0.65 right)
         if (dst > 2.5F) {
            distanceScale = Math.max(0.16F, 1.0F - ((dst - 2.5F) / 8.5F) * 0.84F);
         }
         float dx = position.x - playerPos.x;
         pan = Math.max(-0.65F, Math.min(0.65F, dx / 7.5F));
      }
      try {
         Sound sfx = externalSoundCache.get(soundName);
         if (sfx == null) {
            String path = audioPaths.get(soundName);
            if (path == null) {
               return -1L;
            }
            if (!assetManager.isLoaded(path)) {
               assetManager.load(path, Sound.class);
               assetManager.finishLoadingAsset(path);
            }
            sfx = assetManager.get(path);
         }
         float vol = soundVolume * distanceScale;
         if (vol <= 0.001F || sfx == null) {
            return -1L;
         }
         // Organic subtle pitch variation across combat, movement, and UI clicks to prevent repetition fatigue
         float pitch = 1.0F;
         if (soundName != null) {
            if (soundName.startsWith("hit_") || soundName.contains("_attack") || soundName.startsWith("mob_")) {
               pitch = 0.94F + (float)(Math.random() * 0.12D);
            } else if (soundName.contains("_skill") || soundName.equals("jump") || soundName.equals("pick") || soundName.equals("click")) {
               pitch = 0.96F + (float)(Math.random() * 0.08D);
            }
         }
         return sfx.play(vol, pitch, pan);
      } catch (Exception e) {
         System.out.println(e.getMessage());
         return -1L;
      }
   }

   private static Sound resolveSound(String soundName) {
      Sound sfx = externalSoundCache.get(soundName);
      if (sfx != null) {
         return sfx;
      }
      String path = audioPaths.get(soundName);
      if (path == null) {
         return null;
      }
      if (!assetManager.isLoaded(path)) {
         assetManager.load(path, Sound.class);
         assetManager.finishLoadingAsset(path);
      }
      return assetManager.get(path);
   }

   public static void loopSound(Object owner, String soundName, Vector2 position) {
      if (position == null || PlayerEntity.getInstance() == null || !(position.dst(PlayerEntity.getInstance().getCenterPosition()) > 10.0F)) {
         try {
            ObjectMap<Sound, Long> sounds;
            if ((sounds = loopedSoundIds.get(owner)) == null) {
               sounds = new ObjectMap<>();
               loopedSoundIds.put(owner, sounds);
            }

            Sound sound = resolveSound(soundName);
            if (sound == null) {
               return;
            }
            if (sounds.get(sound, -1L) != -1L) {
               stopLoopedSound(owner, soundName);
            }

            long loopId = sound.loop(soundVolume);
            sounds.put(sound, loopId);
         } catch (Exception e) {
            System.out.println(e.getMessage());
         }
      }
   }

   public static void stopLoopedSound(Object owner, String soundName) {
      try {
         ObjectMap<Sound, Long> sounds;
         if ((sounds = loopedSoundIds.get(owner)) != null) {
            Sound sound = resolveSound(soundName);
            if (sound == null) {
               return;
            }
            long loopId;
            if ((loopId = sounds.get(sound, -1L)) != -1L) {
               sound.stop(loopId);
               sounds.put(sound, -1L);
            }
         }
      } catch (Exception e) {
         System.out.println(e.getMessage());
      }
   }

   public static long getLoopedSoundIdForPlayer(PlayerEntity player, String soundName) {
      try {
         ObjectMap<Sound, Long> sounds;
         if ((sounds = loopedSoundIds.get(player)) == null) {
            return -1L;
         } else {
            Sound sound = resolveSound(soundName);
            return sound != null ? sounds.get(sound, -1L) : -1L;
         }
      } catch (Exception e) {
         return -1L;
      }
   }

   public static void stopAllLoopedSounds() {
      for (Object owner : loopedSoundIds.keys()) {
         ObjectMap<Sound, Long> sounds;
         ObjectMap.Keys it = (sounds = loopedSoundIds.get(owner)).keys().iterator();

         while (it.hasNext()) {
            Sound sound;
            (sound = (Sound)it.next()).stop(sounds.get(sound, -1L));
         }
      }
   }

   static {
      String[] soundLines;
      int soundLineCount = (soundLines = Gdx.files.internal("sounds/sounds.txt").readString().split("\n")).length;

      for (int i = 0; i < soundLineCount; i++) {
         String soundName;
         FileHandle soundFile;
         if (!(soundName = (soundName = soundLines[i]).trim()).isEmpty() && (soundFile = Gdx.files.internal("sounds/" + soundName)).exists()) {
            String soundExt = soundFile.extension();
            if (soundExt.equals("ogg")) {
               assetManager.load(soundFile.path(), Sound.class);
               audioPaths.put(soundFile.nameWithoutExtension(), soundFile.path());
            }
         }
      }

      String[] musicLines;
      int musicLineCount = (musicLines = Gdx.files.internal("sounds/musics.txt").readString().split("\n")).length;

      for (int j = 0; j < musicLineCount; j++) {
         String musicLine;
         String musicName;
         FileHandle musicFile;
         if (!(musicName = (musicLine = musicLines[j]).trim()).isEmpty() && (musicFile = Gdx.files.internal("sounds/" + musicName)).exists()) {
            String musicExt = musicFile.extension();
            if (musicExt.equals("ogg") || musicExt.equals("mp3") || musicExt.equals("wav")) {
               String stem = musicFile.nameWithoutExtension();
               // On Desktop, extract BGM OGGs once to local disk cache so OpenALMusic streams via FileInputStream
               // instead of ZipFileInflaterInputStream (prevents ZLIB EOFException crash on long/looping BGM!).
               boolean loadedFromDisk = false;
               if (Gdx.app != null && Gdx.app.getType() == com.badlogic.gdx.Application.ApplicationType.Desktop) {
                  try {
                     FileHandle cached = com.tlnt.util.FileStorage.getExternalFile("bgm_cache/" + musicName);
                     long expectedLen = musicFile.length();
                     if (!cached.exists() || (expectedLen > 0L && cached.length() != expectedLen)) {
                        byte[] raw = musicFile.readBytes();
                        if (!cached.exists() || cached.length() != (long)raw.length) {
                           cached.parent().mkdirs();
                           cached.writeBytes(raw, false);
                        }
                     }
                     Music diskMusic = Gdx.audio.newMusic(cached);
                     diskMusicCache.put(stem, diskMusic);
                     audioPaths.put(stem, musicFile.path());
                     loadedFromDisk = true;
                  } catch (Throwable ignored) {
                  }
               }
               if (!loadedFromDisk) {
                  assetManager.load(musicFile.path(), Music.class);
                  audioPaths.put(stem, musicFile.path());
               }
            }
         }
      }
      reloadExternalOverrides();
   }

}
