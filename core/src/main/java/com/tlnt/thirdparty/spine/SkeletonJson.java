package com.tlnt.thirdparty.spine;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.utils.IntArray;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.Null;
import com.badlogic.gdx.utils.SerializationException;
import com.tlnt.thirdparty.spine.attachment.Attachment;
import com.tlnt.thirdparty.spine.attachment.AttachmentLoader;
import com.tlnt.thirdparty.spine.attachment.BoundingBoxAttachment;
import com.tlnt.thirdparty.spine.attachment.ClippingAttachment;
import com.tlnt.thirdparty.spine.attachment.MeshAttachment;
import com.tlnt.thirdparty.spine.attachment.PathAttachment;
import com.tlnt.thirdparty.spine.attachment.PointAttachment;
import com.tlnt.thirdparty.spine.attachment.RegionAttachment;
import com.tlnt.thirdparty.spine.attachment.VertexAttachment;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Loads Spine 3.8 JSON skeletons (such as exports from FlowBoneEditor) into the client's
 * native Spine 4.2 {@link SkeletonData} model without requiring an external converter.
 *
 * <p>Uses libGDX's {@link JsonReader} (no reflection), so it works identically on Desktop,
 * Android (R8), Web (TeaVM), and iOS (RoboVM). Also tolerates common Spine 4.x JSON field
 * aliases (e.g. {@code value} vs {@code angle}, {@code rgba} vs {@code color}, {@code inherit}
 * vs {@code transform}).
 */
public final class SkeletonJson extends SkeletonLoader {
   private final Array<LinkedMesh> linkedMeshes = new Array<>();
   private boolean spine4Format;

   public SkeletonJson(TextureAtlas atlas) {
      super(atlas);
   }

   public SkeletonJson(AttachmentLoader attachmentLoader) {
      super(attachmentLoader);
   }

   public SkeletonData readSkeletonData(FileHandle file) {
      if (file == null) {
         throw new IllegalArgumentException("file cannot be null.");
      }
      SkeletonData skeletonData = readSkeletonData(new JsonReader().parse(file));
      skeletonData.name = file.nameWithoutExtension();
      return skeletonData;
   }

   public SkeletonData readSkeletonData(InputStream input) {
      if (input == null) {
         throw new IllegalArgumentException("input cannot be null.");
      }
      return readSkeletonData(new JsonReader().parse(new InputStreamReader(input, StandardCharsets.UTF_8)));
   }

   public SkeletonData readSkeletonData(String json) {
      if (json == null) {
         throw new IllegalArgumentException("json cannot be null.");
      }
      return readSkeletonData(new JsonReader().parse(json));
   }

   public SkeletonData readSkeletonData(JsonValue root) {
      if (root == null) {
         throw new SerializationException("Empty skeleton JSON.");
      }
      float scale = super.scale;
      SkeletonData skeletonData = new SkeletonData();
      linkedMeshes.clear();

      // --- Header ---
      spine4Format = false;
      JsonValue skeletonMap = root.get("skeleton");
      if (skeletonMap != null) {
         skeletonData.hash = skeletonMap.getString("hash", null);
         skeletonData.version = skeletonMap.getString("spine", null);
         spine4Format = skeletonData.version != null && skeletonData.version.startsWith("4.");
         skeletonData.x = skeletonMap.getFloat("x", 0.0F);
         skeletonData.y = skeletonMap.getFloat("y", 0.0F);
         skeletonData.width = skeletonMap.getFloat("width", 0.0F);
         skeletonData.height = skeletonMap.getFloat("height", 0.0F);
         skeletonData.referenceScale = skeletonMap.getFloat("referenceScale", 100.0F) * scale;
         skeletonData.fps = skeletonMap.getFloat("fps", 30.0F);
         skeletonData.imagesPath = skeletonMap.getString("images", null);
         skeletonData.audioPath = skeletonMap.getString("audio", null);
      }

      // --- Bones ---
      for (JsonValue boneMap = root.getChild("bones"); boneMap != null; boneMap = boneMap.next) {
         BoneData parent = null;
         String parentName = boneMap.getString("parent", null);
         if (parentName != null) {
            parent = findBone(skeletonData, parentName);
            if (parent == null) {
               throw new SerializationException("Parent bone not found: " + parentName);
            }
         }
         BoneData data = new BoneData(skeletonData.bones.size, boneMap.getString("name"), parent);
         data.length = boneMap.getFloat("length", 0.0F) * scale;
         data.x = boneMap.getFloat("x", 0.0F) * scale;
         data.y = boneMap.getFloat("y", 0.0F) * scale;
         data.rotation = boneMap.getFloat("rotation", 0.0F);
         data.scaleX = boneMap.getFloat("scaleX", 1.0F);
         data.scaleY = boneMap.getFloat("scaleY", 1.0F);
         data.shearX = boneMap.getFloat("shearX", 0.0F);
         data.shearY = boneMap.getFloat("shearY", 0.0F);
         String inheritMode = boneMap.getString("inherit", boneMap.getString("transform", "normal"));
         data.inherit = parseInheritMode(inheritMode);
         data.skinRequired = boneMap.getBoolean("skin", false);
         String colorHex = boneMap.getString("color", null);
         if (colorHex != null) {
            parseColor(colorHex, data.color, true);
         }
         data.icon = boneMap.getString("icon", null);
         data.visible = boneMap.getBoolean("visible", true);
         skeletonData.bones.add(data);
      }

      // --- Slots ---
      for (JsonValue slotMap = root.getChild("slots"); slotMap != null; slotMap = slotMap.next) {
         String slotName = slotMap.getString("name");
         String boneName = slotMap.getString("bone");
         BoneData boneData = findBone(skeletonData, boneName);
         if (boneData == null) {
            throw new SerializationException("Slot bone not found: " + boneName);
         }
         SlotData data = new SlotData(skeletonData.slots.size, slotName, boneData);
         String colorHex = slotMap.getString("color", null);
         if (colorHex != null) {
            parseColor(colorHex, data.color, true);
         }
         String darkHex = slotMap.getString("dark", null);
         if (darkHex != null) {
            data.darkColor = new Color(0.0F, 0.0F, 0.0F, 1.0F);
            parseColor(darkHex, data.darkColor, false);
         }
         data.attachmentName = slotMap.getString("attachment", null);
         data.blendMode = parseBlendMode(slotMap.getString("blend", "normal"));
         data.visible = slotMap.getBoolean("visible", true);
         skeletonData.slots.add(data);
      }

      // --- IK Constraints ---
      for (JsonValue constraintMap = root.getChild("ik"); constraintMap != null; constraintMap = constraintMap.next) {
         IkConstraintData data = new IkConstraintData(constraintMap.getString("name"));
         data.order = constraintMap.getInt("order", 0);
         data.skinRequired = constraintMap.getBoolean("skin", false);
         for (JsonValue entry = constraintMap.getChild("bones"); entry != null; entry = entry.next) {
            BoneData bone = findBone(skeletonData, entry.asString());
            if (bone == null) {
               throw new SerializationException("IK bone not found: " + entry.asString());
            }
            data.bones.add(bone);
         }
         String targetName = constraintMap.getString("target");
         data.target = findBone(skeletonData, targetName);
         if (data.target == null) {
            throw new SerializationException("IK target bone not found: " + targetName);
         }
         data.mix = constraintMap.getFloat("mix", 1.0F);
         data.softness = constraintMap.getFloat("softness", 0.0F) * scale;
         if (constraintMap.has("bendPositive")) {
            data.bendDirection = constraintMap.getBoolean("bendPositive", true) ? 1 : -1;
         } else {
            data.bendDirection = constraintMap.getInt("bendDirection", 1) >= 0 ? 1 : -1;
         }
         data.compress = constraintMap.getBoolean("compress", false);
         data.stretch = constraintMap.getBoolean("stretch", false);
         data.uniform = constraintMap.getBoolean("uniform", false);
         skeletonData.ikConstraints.add(data);
      }

      // --- Transform Constraints ---
      for (JsonValue constraintMap = root.getChild("transform"); constraintMap != null; constraintMap = constraintMap.next) {
         TransformConstraintData data = new TransformConstraintData(constraintMap.getString("name"));
         data.order = constraintMap.getInt("order", 0);
         data.skinRequired = constraintMap.getBoolean("skin", false);
         for (JsonValue entry = constraintMap.getChild("bones"); entry != null; entry = entry.next) {
            BoneData bone = findBone(skeletonData, entry.asString());
            if (bone == null) {
               throw new SerializationException("Transform constraint bone not found: " + entry.asString());
            }
            data.bones.add(bone);
         }
         String targetName = constraintMap.getString("target");
         data.target = findBone(skeletonData, targetName);
         if (data.target == null) {
            throw new SerializationException("Transform constraint target bone not found: " + targetName);
         }
         data.local = constraintMap.getBoolean("local", false);
         data.relative = constraintMap.getBoolean("relative", false);
         data.offsetRotation = constraintMap.getFloat("rotation", 0.0F);
         data.offsetX = constraintMap.getFloat("x", 0.0F) * scale;
         data.offsetY = constraintMap.getFloat("y", 0.0F) * scale;
         data.offsetScaleX = constraintMap.getFloat("scaleX", 0.0F);
         data.offsetScaleY = constraintMap.getFloat("scaleY", 0.0F);
         data.offsetShearY = constraintMap.getFloat("shearY", 0.0F);

         // Spine 3.8 uses rotateMix / translateMix / scaleMix / shearMix (default 1.0);
         // Spine 4.x uses mixRotate / mixX / mixY / mixScaleX / mixScaleY / mixShearY.
         float defaultMix = constraintMap.has("mixRotate") || constraintMap.has("mixX") ? 0.0F : 1.0F;
         data.mixRotate = constraintMap.getFloat("mixRotate", constraintMap.getFloat("rotateMix", defaultMix));
         float transMix = constraintMap.getFloat("translateMix", defaultMix);
         data.mixX = constraintMap.getFloat("mixX", transMix);
         data.mixY = constraintMap.getFloat("mixY", constraintMap.getFloat("mixX", transMix));
         float scaleMix = constraintMap.getFloat("scaleMix", defaultMix);
         data.mixScaleX = constraintMap.getFloat("mixScaleX", scaleMix);
         data.mixScaleY = constraintMap.getFloat("mixScaleY", constraintMap.getFloat("mixScaleX", scaleMix));
         data.mixShearY = constraintMap.getFloat("mixShearY", constraintMap.getFloat("shearMix", defaultMix));
         skeletonData.transformConstraints.add(data);
      }

      // --- Path Constraints ---
      for (JsonValue constraintMap = root.getChild("path"); constraintMap != null; constraintMap = constraintMap.next) {
         PathConstraintData data = new PathConstraintData(constraintMap.getString("name"));
         data.order = constraintMap.getInt("order", 0);
         data.skinRequired = constraintMap.getBoolean("skin", false);
         for (JsonValue entry = constraintMap.getChild("bones"); entry != null; entry = entry.next) {
            BoneData bone = findBone(skeletonData, entry.asString());
            if (bone == null) {
               throw new SerializationException("Path constraint bone not found: " + entry.asString());
            }
            data.bones.add(bone);
         }
         String targetName = constraintMap.getString("target");
         data.target = findSlot(skeletonData, targetName);
         if (data.target == null) {
            throw new SerializationException("Path constraint target slot not found: " + targetName);
         }
         data.positionMode = parsePositionMode(constraintMap.getString("positionMode", "percent"));
         data.spacingMode = parseSpacingMode(constraintMap.getString("spacingMode", "length"));
         data.rotateMode = parseRotateMode(constraintMap.getString("rotateMode", "tangent"));
         data.offsetRotation = constraintMap.getFloat("rotation", 0.0F);
         data.position = constraintMap.getFloat("position", 0.0F);
         if (data.positionMode == PathConstraintData.PositionMode.FIXED) {
            data.position *= scale;
         }
         data.spacing = constraintMap.getFloat("spacing", 0.0F);
         if (data.spacingMode == PathConstraintData.SpacingMode.LENGTH
               || data.spacingMode == PathConstraintData.SpacingMode.FIXED) {
            data.spacing *= scale;
         }
         data.mixRotate = constraintMap.getFloat("mixRotate", constraintMap.getFloat("rotateMix", 1.0F));
         float tMix = constraintMap.getFloat("translateMix", 1.0F);
         data.mixX = constraintMap.getFloat("mixX", tMix);
         data.mixY = constraintMap.getFloat("mixY", tMix);
         skeletonData.pathConstraints.add(data);
      }

      // --- Skins (Spine 3.8 array OR Spine 3.7 object map) ---
      JsonValue skinsValue = root.get("skins");
      if (skinsValue != null) {
         if (skinsValue.isArray()) {
            for (JsonValue skinMap = skinsValue.child; skinMap != null; skinMap = skinMap.next) {
               Skin skin = new Skin(skinMap.getString("name"));
               String colorHex = skinMap.getString("color", null);
               if (colorHex != null) {
                  parseColor(colorHex, skin.color, true);
               }
               for (JsonValue entry = skinMap.getChild("bones"); entry != null; entry = entry.next) {
                  BoneData bone = findBone(skeletonData, entry.asString());
                  if (bone == null) {
                     throw new SerializationException("Skin bone not found: " + entry.asString());
                  }
                  skin.bones.add(bone);
               }
               for (JsonValue entry = skinMap.getChild("ik"); entry != null; entry = entry.next) {
                  IkConstraintData c = findIkConstraint(skeletonData, entry.asString());
                  if (c == null) {
                     throw new SerializationException("Skin IK constraint not found: " + entry.asString());
                  }
                  skin.constraints.add(c);
               }
               for (JsonValue entry = skinMap.getChild("transform"); entry != null; entry = entry.next) {
                  TransformConstraintData c = findTransformConstraint(skeletonData, entry.asString());
                  if (c == null) {
                     throw new SerializationException("Skin transform constraint not found: " + entry.asString());
                  }
                  skin.constraints.add(c);
               }
               for (JsonValue entry = skinMap.getChild("path"); entry != null; entry = entry.next) {
                  PathConstraintData c = findPathConstraint(skeletonData, entry.asString());
                  if (c == null) {
                     throw new SerializationException("Skin path constraint not found: " + entry.asString());
                  }
                  skin.constraints.add(c);
               }
               readSkinAttachments(skinMap.get("attachments"), skeletonData, skin);
               skeletonData.skins.add(skin);
               if (skin.name.equals("default")) {
                  skeletonData.defaultSkin = skin;
               }
            }
         } else {
            // Legacy map format: "skins": { "default": { slotName: { attName: {...} } } }
            for (JsonValue skinMap = skinsValue.child; skinMap != null; skinMap = skinMap.next) {
               Skin skin = new Skin(skinMap.name);
               readSkinAttachments(skinMap, skeletonData, skin);
               skeletonData.skins.add(skin);
               if (skin.name.equals("default")) {
                  skeletonData.defaultSkin = skin;
               }
            }
         }
      }

      // Resolve linked meshes after all skins are populated
      for (int i = 0, n = linkedMeshes.size; i < n; i++) {
         LinkedMesh lm = linkedMeshes.get(i);
         Skin skin = lm.skin == null ? skeletonData.defaultSkin : skeletonData.findSkin(lm.skin);
         if (skin == null) {
            throw new SerializationException("Skin not found for linked mesh: " + lm.skin);
         }
         Attachment parent = skin.getAttachment(lm.slotIndex, lm.parent);
         if (!(parent instanceof MeshAttachment)) {
            throw new SerializationException("Parent mesh not found: " + lm.parent);
         }
         lm.mesh.setTimelineAttachment(lm.inheritDeform ? (VertexAttachment)parent : lm.mesh);
         lm.mesh.setParentMesh((MeshAttachment)parent);
         if (lm.mesh.getSequence() == null) {
            lm.mesh.updateRegion();
         }
      }
      linkedMeshes.clear();

      // --- Events ---
      for (JsonValue eventMap = root.getChild("events"); eventMap != null; eventMap = eventMap.next) {
         EventData data = new EventData(eventMap.name);
         data.intValue = eventMap.getInt("int", 0);
         data.floatValue = eventMap.getFloat("float", 0.0F);
         data.stringValue = eventMap.getString("string", "");
         data.audioPath = eventMap.getString("audio", null);
         if (data.audioPath != null) {
            data.volume = eventMap.getFloat("volume", 1.0F);
            data.balance = eventMap.getFloat("balance", 0.0F);
         }
         skeletonData.events.add(data);
      }

      // --- Animations ---
      for (JsonValue animationMap = root.getChild("animations"); animationMap != null; animationMap = animationMap.next) {
         skeletonData.animations.add(readAnimation(animationMap, animationMap.name, skeletonData));
      }

      return skeletonData;
   }

   private void readSkinAttachments(@Null JsonValue attachmentsMap, SkeletonData skeletonData, Skin skin) {
      if (attachmentsMap == null) {
         return;
      }
      for (JsonValue slotEntry = attachmentsMap.child; slotEntry != null; slotEntry = slotEntry.next) {
         SlotData slot = findSlot(skeletonData, slotEntry.name);
         if (slot == null) {
            throw new SerializationException("Slot not found: " + slotEntry.name);
         }
         for (JsonValue entry = slotEntry.child; entry != null; entry = entry.next) {
            Attachment attachment = readAttachment(entry, skeletonData, skin, slot.index, entry.name);
            if (attachment != null) {
               skin.setAttachment(slot.index, entry.name, attachment);
            }
         }
      }
   }

   @Null
   private Attachment readAttachment(JsonValue map, SkeletonData skeletonData, Skin skin, int slotIndex, String name) {
      float scale = super.scale;
      name = map.getString("name", name);
      String type = map.getString("type", "region");

      switch (type) {
         case "region": {
            String path = map.getString("path", name);
            RegionAttachment region = super.attachmentLoader.newRegionAttachment(name, path, null);
            if (region == null) {
               return null;
            }
            region.setX(map.getFloat("x", 0.0F) * scale);
            region.setY(map.getFloat("y", 0.0F) * scale);
            region.setScaleX(map.getFloat("scaleX", 1.0F));
            region.setScaleY(map.getFloat("scaleY", 1.0F));
            region.setRotation(map.getFloat("rotation", 0.0F));
            region.setWidth(map.getFloat("width", 0.0F) * scale);
            region.setHeight(map.getFloat("height", 0.0F) * scale);
            String colorHex = map.getString("color", null);
            if (colorHex != null) {
               parseColor(colorHex, region.getColor(), true);
            }
            region.updateRegion();
            return region;
         }
         case "boundingbox": {
            BoundingBoxAttachment box = super.attachmentLoader.newBoundingBoxAttachment(name);
            if (box == null) {
               return null;
            }
            readVertices(map, box, map.getInt("vertexCount") << 1);
            String colorHex = map.getString("color", null);
            if (colorHex != null) {
               parseColor(colorHex, box.getColor(), true);
            }
            return box;
         }
         case "mesh":
         case "linkedmesh": {
            String path = map.getString("path", name);
            MeshAttachment mesh = super.attachmentLoader.newMeshAttachment(name, path, null);
            if (mesh == null) {
               return null;
            }
            String colorHex = map.getString("color", null);
            if (colorHex != null) {
               parseColor(colorHex, mesh.getColor(), true);
            }
            mesh.setWidth(map.getFloat("width", 0.0F) * scale);
            mesh.setHeight(map.getFloat("height", 0.0F) * scale);

            String parent = map.getString("parent", null);
            if (parent != null) {
               boolean inherit = map.getBoolean("timelines", map.getBoolean("deform", true));
               linkedMeshes.add(new LinkedMesh(mesh, map.getString("skin", null), slotIndex, parent, inherit));
               return mesh;
            }

            float[] uvs = map.require("uvs").asFloatArray();
            readVertices(map, mesh, uvs.length);
            mesh.setTriangles(map.require("triangles").asShortArray());
            mesh.setRegionUVs(uvs);
            mesh.updateRegion();
            if (map.has("hull")) {
               mesh.setHullLength(map.getInt("hull") << 1);
            }
            if (map.has("edges")) {
               mesh.setEdges(map.get("edges").asShortArray());
            }
            return mesh;
         }
         case "path": {
            PathAttachment pathAtt = super.attachmentLoader.newPathAttachment(name);
            if (pathAtt == null) {
               return null;
            }
            pathAtt.setClosed(map.getBoolean("closed", false));
            pathAtt.setConstantSpeed(map.getBoolean("constantSpeed", true));
            int vertexCount = map.getInt("vertexCount");
            readVertices(map, pathAtt, vertexCount << 1);
            float[] lengths = new float[vertexCount / 3];
            JsonValue lengthsVal = map.get("lengths");
            if (lengthsVal != null) {
               int i = 0;
               for (JsonValue cur = lengthsVal.child; cur != null && i < lengths.length; cur = cur.next) {
                  lengths[i++] = cur.asFloat() * scale;
               }
            }
            pathAtt.setLengths(lengths);
            String colorHex = map.getString("color", null);
            if (colorHex != null) {
               parseColor(colorHex, pathAtt.getColor(), true);
            }
            return pathAtt;
         }
         case "point": {
            PointAttachment point = super.attachmentLoader.newPointAttachment(name);
            if (point == null) {
               return null;
            }
            String colorHex = map.getString("color", null);
            if (colorHex != null) {
               parseColor(colorHex, point.getColor(), true);
            }
            return point;
         }
         case "clipping": {
            ClippingAttachment clip = super.attachmentLoader.newClippingAttachment(name);
            if (clip == null) {
               return null;
            }
            String end = map.getString("end", null);
            if (end != null) {
               SlotData slot = findSlot(skeletonData, end);
               if (slot == null) {
                  throw new SerializationException("Clipping end slot not found: " + end);
               }
               clip.setEndSlot(slot);
            }
            readVertices(map, clip, map.getInt("vertexCount") << 1);
            String colorHex = map.getString("color", null);
            if (colorHex != null) {
               parseColor(colorHex, clip.getColor(), true);
            }
            return clip;
         }
         default:
            return null;
      }
   }

   private void readVertices(JsonValue map, VertexAttachment attachment, int verticesLength) {
      attachment.setWorldVerticesLength(verticesLength);
      float[] vertices = map.require("vertices").asFloatArray();
      float scale = super.scale;
      if (verticesLength == vertices.length) {
         if (scale != 1.0F) {
            for (int i = 0; i < vertices.length; i++) {
               vertices[i] *= scale;
            }
         }
         attachment.setVertices(vertices);
         return;
      }
      FloatArray weights = new FloatArray(verticesLength * 3 * 3);
      IntArray bones = new IntArray(verticesLength * 3);
      for (int i = 0, n = vertices.length; i < n; ) {
         int boneCount = (int)vertices[i++];
         bones.add(boneCount);
         for (int nn = i + boneCount * 4; i < nn; i += 4) {
            bones.add((int)vertices[i]);
            weights.add(vertices[i + 1] * scale);
            weights.add(vertices[i + 2] * scale);
            weights.add(vertices[i + 3]);
         }
      }
      attachment.setBones(bones.toArray());
      attachment.setVertices(weights.toArray());
   }

   private Animation readAnimation(JsonValue map, String name, SkeletonData skeletonData) {
      Array<Animation.Timeline> timelines = new Array<>();
      float scale = super.scale;

      // --- Slot timelines ---
      for (JsonValue slotMap = map.getChild("slots"); slotMap != null; slotMap = slotMap.next) {
         SlotData slot = findSlot(skeletonData, slotMap.name);
         if (slot == null) {
            throw new SerializationException("Slot not found in animation: " + slotMap.name);
         }
         int slotIndex = slot.index;
         for (JsonValue timelineMap = slotMap.child; timelineMap != null; timelineMap = timelineMap.next) {
            int frames = timelineMap.size;
            if (frames == 0) {
               continue;
            }
            String timelineName = timelineMap.name;
            if ("attachment".equals(timelineName)) {
               Animation.AttachmentTimeline timeline = new Animation.AttachmentTimeline(frames, slotIndex);
               int frame = 0;
               for (JsonValue keyMap = timelineMap.child; keyMap != null; keyMap = keyMap.next) {
                  timeline.setFrame(frame++, keyMap.getFloat("time", 0.0F), keyMap.getString("name", null));
               }
               timelines.add(timeline);
            } else if ("color".equals(timelineName) || "rgba".equals(timelineName)) {
               int beziers = countBezierSegments(timelineMap, 4);
               Animation.RGBATimeline timeline = new Animation.RGBATimeline(frames, beziers, slotIndex);
               JsonValue keyMap = timelineMap.child;
               float time = keyMap.getFloat("time", 0.0F);
               Color c1 = parseColorOrDefault(keyMap.getString("color", "ffffffff"), true);
               int frame = 0;
               int bezier = 0;
               while (true) {
                  timeline.setFrame(frame, time, c1.r, c1.g, c1.b, c1.a);
                  JsonValue nextMap = keyMap.next;
                  if (nextMap == null) {
                     break;
                  }
                  float time2 = nextMap.getFloat("time", 0.0F);
                  Color c2 = parseColorOrDefault(nextMap.getString("color", "ffffffff"), true);
                  bezier = applyCurveMulti(
                        keyMap,
                        timeline,
                        bezier,
                        frame,
                        time,
                        time2,
                        new float[]{c1.r, c1.g, c1.b, c1.a},
                        new float[]{c2.r, c2.g, c2.b, c2.a},
                        1.0F);
                  keyMap = nextMap;
                  time = time2;
                  c1 = c2;
                  frame++;
               }
               timelines.add(timeline);
            } else if ("twoColor".equals(timelineName) || "rgba2".equals(timelineName)) {
               int beziers = countBezierSegments(timelineMap, 7);
               Animation.RGBA2Timeline timeline = new Animation.RGBA2Timeline(frames, beziers, slotIndex);
               JsonValue keyMap = timelineMap.child;
               float time = keyMap.getFloat("time", 0.0F);
               Color l1 = parseColorOrDefault(keyMap.getString("light", "ffffffff"), true);
               Color d1 = parseColorOrDefault(keyMap.getString("dark", "000000"), false);
               int frame = 0;
               int bezier = 0;
               while (true) {
                  timeline.setFrame(frame, time, l1.r, l1.g, l1.b, l1.a, d1.r, d1.g, d1.b);
                  JsonValue nextMap = keyMap.next;
                  if (nextMap == null) {
                     break;
                  }
                  float time2 = nextMap.getFloat("time", 0.0F);
                  Color l2 = parseColorOrDefault(nextMap.getString("light", "ffffffff"), true);
                  Color d2 = parseColorOrDefault(nextMap.getString("dark", "000000"), false);
                  bezier = applyCurveMulti(
                        keyMap,
                        timeline,
                        bezier,
                        frame,
                        time,
                        time2,
                        new float[]{l1.r, l1.g, l1.b, l1.a, d1.r, d1.g, d1.b},
                        new float[]{l2.r, l2.g, l2.b, l2.a, d2.r, d2.g, d2.b},
                        1.0F);
                  keyMap = nextMap;
                  time = time2;
                  l1 = l2;
                  d1 = d2;
                  frame++;
               }
               timelines.add(timeline);
            } else if ("rgb".equals(timelineName)) {
               int beziers = countBezierSegments(timelineMap, 3);
               Animation.RGBTimeline timeline = new Animation.RGBTimeline(frames, beziers, slotIndex);
               JsonValue keyMap = timelineMap.child;
               float time = keyMap.getFloat("time", 0.0F);
               Color c1 = parseColorOrDefault(keyMap.getString("color", "ffffff"), false);
               int frame = 0;
               int bezier = 0;
               while (true) {
                  timeline.setFrame(frame, time, c1.r, c1.g, c1.b);
                  JsonValue nextMap = keyMap.next;
                  if (nextMap == null) {
                     break;
                  }
                  float time2 = nextMap.getFloat("time", 0.0F);
                  Color c2 = parseColorOrDefault(nextMap.getString("color", "ffffff"), false);
                  bezier = applyCurveMulti(
                        keyMap,
                        timeline,
                        bezier,
                        frame,
                        time,
                        time2,
                        new float[]{c1.r, c1.g, c1.b},
                        new float[]{c2.r, c2.g, c2.b},
                        1.0F);
                  keyMap = nextMap;
                  time = time2;
                  c1 = c2;
                  frame++;
               }
               timelines.add(timeline);
            } else if ("alpha".equals(timelineName)) {
               int beziers = countBezierSegments(timelineMap, 1);
               Animation.AlphaTimeline timeline = new Animation.AlphaTimeline(frames, beziers, slotIndex);
               readCurveTimeline1(timelineMap, timeline, "value", 1.0F, 1.0F);
               timelines.add(timeline);
            }
         }
      }

      // --- Bone timelines ---
      for (JsonValue boneMap = map.getChild("bones"); boneMap != null; boneMap = boneMap.next) {
         BoneData bone = findBone(skeletonData, boneMap.name);
         if (bone == null) {
            throw new SerializationException("Bone not found in animation: " + boneMap.name);
         }
         int boneIndex = bone.index;
         for (JsonValue timelineMap = boneMap.child; timelineMap != null; timelineMap = timelineMap.next) {
            int frames = timelineMap.size;
            if (frames == 0) {
               continue;
            }
            String timelineName = timelineMap.name;
            switch (timelineName) {
               case "rotate": {
                  int beziers = countBezierSegments(timelineMap, 1);
                  Animation.RotateTimeline timeline = new Animation.RotateTimeline(frames, beziers, boneIndex);
                  // Spine 3.8 uses "angle"; Spine 4.x uses "value".
                  readRotateTimeline(timelineMap, timeline);
                  timelines.add(timeline);
                  break;
               }
               case "translate": {
                  int beziers = countBezierSegments(timelineMap, 2);
                  Animation.TranslateTimeline timeline = new Animation.TranslateTimeline(frames, beziers, boneIndex);
                  readCurveTimeline2(timelineMap, timeline, "x", "y", 0.0F, scale);
                  timelines.add(timeline);
                  break;
               }
               case "translatex": {
                  int beziers = countBezierSegments(timelineMap, 1);
                  Animation.TranslateXTimeline timeline = new Animation.TranslateXTimeline(frames, beziers, boneIndex);
                  readCurveTimeline1(timelineMap, timeline, "value", 0.0F, scale);
                  timelines.add(timeline);
                  break;
               }
               case "translatey": {
                  int beziers = countBezierSegments(timelineMap, 1);
                  Animation.TranslateYTimeline timeline = new Animation.TranslateYTimeline(frames, beziers, boneIndex);
                  readCurveTimeline1(timelineMap, timeline, "value", 0.0F, scale);
                  timelines.add(timeline);
                  break;
               }
               case "scale": {
                  int beziers = countBezierSegments(timelineMap, 2);
                  Animation.ScaleTimeline timeline = new Animation.ScaleTimeline(frames, beziers, boneIndex);
                  readCurveTimeline2(timelineMap, timeline, "x", "y", 1.0F, 1.0F);
                  timelines.add(timeline);
                  break;
               }
               case "scalex": {
                  int beziers = countBezierSegments(timelineMap, 1);
                  Animation.ScaleXTimeline timeline = new Animation.ScaleXTimeline(frames, beziers, boneIndex);
                  readCurveTimeline1(timelineMap, timeline, "value", 1.0F, 1.0F);
                  timelines.add(timeline);
                  break;
               }
               case "scaley": {
                  int beziers = countBezierSegments(timelineMap, 1);
                  Animation.ScaleYTimeline timeline = new Animation.ScaleYTimeline(frames, beziers, boneIndex);
                  readCurveTimeline1(timelineMap, timeline, "value", 1.0F, 1.0F);
                  timelines.add(timeline);
                  break;
               }
               case "shear": {
                  int beziers = countBezierSegments(timelineMap, 2);
                  Animation.ShearTimeline timeline = new Animation.ShearTimeline(frames, beziers, boneIndex);
                  readCurveTimeline2(timelineMap, timeline, "x", "y", 0.0F, 1.0F);
                  timelines.add(timeline);
                  break;
               }
               case "shearx": {
                  int beziers = countBezierSegments(timelineMap, 1);
                  Animation.ShearXTimeline timeline = new Animation.ShearXTimeline(frames, beziers, boneIndex);
                  readCurveTimeline1(timelineMap, timeline, "value", 0.0F, 1.0F);
                  timelines.add(timeline);
                  break;
               }
               case "sheary": {
                  int beziers = countBezierSegments(timelineMap, 1);
                  Animation.ShearYTimeline timeline = new Animation.ShearYTimeline(frames, beziers, boneIndex);
                  readCurveTimeline1(timelineMap, timeline, "value", 0.0F, 1.0F);
                  timelines.add(timeline);
                  break;
               }
               case "inherit": {
                  Animation.InheritTimeline timeline = new Animation.InheritTimeline(frames, boneIndex);
                  int frame = 0;
                  for (JsonValue keyMap = timelineMap.child; keyMap != null; keyMap = keyMap.next) {
                     timeline.setFrame(frame++, keyMap.getFloat("time", 0.0F), parseInheritMode(keyMap.getString("inherit", "normal")));
                  }
                  timelines.add(timeline);
                  break;
               }
               default:
                  break;
            }
         }
      }

      // --- IK Constraint timelines ---
      for (JsonValue constraintMap = map.getChild("ik"); constraintMap != null; constraintMap = constraintMap.next) {
         int frames = constraintMap.size;
         if (frames == 0) {
            continue;
         }
         int constraintIndex = findIkConstraintIndex(skeletonData, constraintMap.name);
         if (constraintIndex < 0) {
            throw new SerializationException("IK constraint not found in animation: " + constraintMap.name);
         }
         int beziers = countBezierSegments(constraintMap, 2);
         Animation.IkConstraintTimeline timeline = new Animation.IkConstraintTimeline(frames, beziers, constraintIndex);
         JsonValue keyMap = constraintMap.child;
         float time = keyMap.getFloat("time", 0.0F);
         float mix = keyMap.getFloat("mix", 1.0F);
         float softness = keyMap.getFloat("softness", 0.0F) * scale;
         int frame = 0;
         int bezier = 0;
         while (true) {
            int bend = keyMap.has("bendPositive")
                  ? (keyMap.getBoolean("bendPositive", true) ? 1 : -1)
                  : (keyMap.getInt("bendDirection", 1) >= 0 ? 1 : -1);
            timeline.setFrame(
                  frame,
                  time,
                  mix,
                  softness,
                  bend,
                  keyMap.getBoolean("compress", false),
                  keyMap.getBoolean("stretch", false));
            JsonValue nextMap = keyMap.next;
            if (nextMap == null) {
               break;
            }
            float time2 = nextMap.getFloat("time", 0.0F);
            float mix2 = nextMap.getFloat("mix", 1.0F);
            float softness2 = nextMap.getFloat("softness", 0.0F) * scale;
            bezier = applyCurveMulti(
                  keyMap,
                  timeline,
                  bezier,
                  frame,
                  time,
                  time2,
                  new float[]{mix, softness},
                  new float[]{mix2, softness2},
                  new float[]{1.0F, scale});
            keyMap = nextMap;
            time = time2;
            mix = mix2;
            softness = softness2;
            frame++;
         }
         timelines.add(timeline);
      }

      // --- Transform Constraint timelines ---
      for (JsonValue constraintMap = map.getChild("transform"); constraintMap != null; constraintMap = constraintMap.next) {
         int frames = constraintMap.size;
         if (frames == 0) {
            continue;
         }
         int constraintIndex = findTransformConstraintIndex(skeletonData, constraintMap.name);
         if (constraintIndex < 0) {
            throw new SerializationException("Transform constraint not found in animation: " + constraintMap.name);
         }
         int beziers = countBezierSegments(constraintMap, 6);
         Animation.TransformConstraintTimeline timeline = new Animation.TransformConstraintTimeline(frames, beziers, constraintIndex);
         JsonValue keyMap = constraintMap.child;
         float time = keyMap.getFloat("time", 0.0F);
         float[] m1 = readTransformMixes(keyMap);
         int frame = 0;
         int bezier = 0;
         while (true) {
            timeline.setFrame(frame, time, m1[0], m1[1], m1[2], m1[3], m1[4], m1[5]);
            JsonValue nextMap = keyMap.next;
            if (nextMap == null) {
               break;
            }
            float time2 = nextMap.getFloat("time", 0.0F);
            float[] m2 = readTransformMixes(nextMap);
            bezier = applyCurveMulti(keyMap, timeline, bezier, frame, time, time2, m1, m2, 1.0F);
            keyMap = nextMap;
            time = time2;
            m1 = m2;
            frame++;
         }
         timelines.add(timeline);
      }

      // --- Path Constraint timelines ---
      for (JsonValue constraintMap = map.getChild("path"); constraintMap != null; constraintMap = constraintMap.next) {
         int constraintIndex = findPathConstraintIndex(skeletonData, constraintMap.name);
         if (constraintIndex < 0) {
            throw new SerializationException("Path constraint not found in animation: " + constraintMap.name);
         }
         PathConstraintData data = skeletonData.pathConstraints.get(constraintIndex);
         for (JsonValue timelineMap = constraintMap.child; timelineMap != null; timelineMap = timelineMap.next) {
            int frames = timelineMap.size;
            if (frames == 0) {
               continue;
            }
            String timelineName = timelineMap.name;
            if ("position".equals(timelineName)) {
               int beziers = countBezierSegments(timelineMap, 1);
               float posScale = data.positionMode == PathConstraintData.PositionMode.FIXED ? scale : 1.0F;
               Animation.PathConstraintPositionTimeline timeline =
                     new Animation.PathConstraintPositionTimeline(frames, beziers, constraintIndex);
               readCurveTimeline1(timelineMap, timeline, "position", 0.0F, posScale);
               timelines.add(timeline);
            } else if ("spacing".equals(timelineName)) {
               int beziers = countBezierSegments(timelineMap, 1);
               float spScale = (data.spacingMode == PathConstraintData.SpacingMode.LENGTH
                     || data.spacingMode == PathConstraintData.SpacingMode.FIXED) ? scale : 1.0F;
               Animation.PathConstraintSpacingTimeline timeline =
                     new Animation.PathConstraintSpacingTimeline(frames, beziers, constraintIndex);
               readCurveTimeline1(timelineMap, timeline, "spacing", 0.0F, spScale);
               timelines.add(timeline);
            } else if ("mix".equals(timelineName)) {
               int beziers = countBezierSegments(timelineMap, 3);
               Animation.PathConstraintMixTimeline timeline =
                     new Animation.PathConstraintMixTimeline(frames, beziers, constraintIndex);
               JsonValue keyMap = timelineMap.child;
               float time = keyMap.getFloat("time", 0.0F);
               float[] m1 = readPathMixes(keyMap);
               int frame = 0;
               int bezier = 0;
               while (true) {
                  timeline.setFrame(frame, time, m1[0], m1[1], m1[2]);
                  JsonValue nextMap = keyMap.next;
                  if (nextMap == null) {
                     break;
                  }
                  float time2 = nextMap.getFloat("time", 0.0F);
                  float[] m2 = readPathMixes(nextMap);
                  bezier = applyCurveMulti(keyMap, timeline, bezier, frame, time, time2, m1, m2, 1.0F);
                  keyMap = nextMap;
                  time = time2;
                  m1 = m2;
                  frame++;
               }
               timelines.add(timeline);
            }
         }
      }

      // --- Deform timelines: Spine 3.8 ("deform") ---
      for (JsonValue skinMap = map.getChild("deform"); skinMap != null; skinMap = skinMap.next) {
         Skin skin = skeletonData.findSkin(skinMap.name);
         if (skin == null) {
            throw new SerializationException("Skin not found in deform timeline: " + skinMap.name);
         }
         for (JsonValue slotMap = skinMap.child; slotMap != null; slotMap = slotMap.next) {
            SlotData slot = findSlot(skeletonData, slotMap.name);
            if (slot == null) {
               throw new SerializationException("Slot not found in deform timeline: " + slotMap.name);
            }
            for (JsonValue timelineMap = slotMap.child; timelineMap != null; timelineMap = timelineMap.next) {
               readDeformTimeline(timelineMap, skin, slot.index, timelineMap.name, scale, timelines);
            }
         }
      }

      // --- Deform timelines: Spine 4.x ("attachments") ---
      for (JsonValue skinMap = map.getChild("attachments"); skinMap != null; skinMap = skinMap.next) {
         Skin skin = skeletonData.findSkin(skinMap.name);
         if (skin == null) {
            throw new SerializationException("Skin not found in attachments timeline: " + skinMap.name);
         }
         for (JsonValue slotMap = skinMap.child; slotMap != null; slotMap = slotMap.next) {
            SlotData slot = findSlot(skeletonData, slotMap.name);
            if (slot == null) {
               throw new SerializationException("Slot not found in attachments timeline: " + slotMap.name);
            }
            for (JsonValue attMap = slotMap.child; attMap != null; attMap = attMap.next) {
               JsonValue deformMap = attMap.get("deform");
               if (deformMap != null) {
                  readDeformTimeline(deformMap, skin, slot.index, attMap.name, scale, timelines);
               }
            }
         }
      }

      // --- Draw order timeline ---
      JsonValue drawOrderValues = map.get("drawOrder");
      if (drawOrderValues == null) {
         drawOrderValues = map.get("draworder");
      }
      if (drawOrderValues != null && drawOrderValues.size > 0) {
         Animation.DrawOrderTimeline timeline = new Animation.DrawOrderTimeline(drawOrderValues.size);
         int slotCount = skeletonData.slots.size;
         int frame = 0;
         for (JsonValue drawOrderMap = drawOrderValues.child; drawOrderMap != null; drawOrderMap = drawOrderMap.next) {
            int[] drawOrder = null;
            JsonValue offsets = drawOrderMap.get("offsets");
            if (offsets != null) {
               drawOrder = new int[slotCount];
               for (int i = slotCount - 1; i >= 0; i--) {
                  drawOrder[i] = -1;
               }
               int[] unchanged = new int[slotCount - offsets.size];
               int originalIndex = 0;
               int unchangedIndex = 0;
               for (JsonValue offsetMap = offsets.child; offsetMap != null; offsetMap = offsetMap.next) {
                  SlotData slot = findSlot(skeletonData, offsetMap.getString("slot"));
                  if (slot == null) {
                     throw new SerializationException("Slot not found in drawOrder: " + offsetMap.getString("slot"));
                  }
                  int slotIndex = slot.index;
                  while (originalIndex != slotIndex) {
                     unchanged[unchangedIndex++] = originalIndex++;
                  }
                  drawOrder[originalIndex + offsetMap.getInt("offset")] = originalIndex++;
               }
               while (originalIndex < slotCount) {
                  unchanged[unchangedIndex++] = originalIndex++;
               }
               for (int i = slotCount - 1; i >= 0; i--) {
                  if (drawOrder[i] == -1) {
                     drawOrder[i] = unchanged[--unchangedIndex];
                  }
               }
            }
            timeline.setFrame(frame++, drawOrderMap.getFloat("time", 0.0F), drawOrder);
         }
         timelines.add(timeline);
      }

      // --- Event timeline ---
      JsonValue eventsMap = map.get("events");
      if (eventsMap != null && eventsMap.size > 0) {
         Animation.EventTimeline timeline = new Animation.EventTimeline(eventsMap.size);
         int frame = 0;
         for (JsonValue eventMap = eventsMap.child; eventMap != null; eventMap = eventMap.next) {
            String eventName = eventMap.getString("name");
            EventData eventData = findEvent(skeletonData, eventName);
            if (eventData == null) {
               throw new SerializationException("Event not found: " + eventName);
            }
            Event event = new Event(eventMap.getFloat("time", 0.0F), eventData);
            event.intValue = eventMap.getInt("int", eventData.intValue);
            event.floatValue = eventMap.getFloat("float", eventData.floatValue);
            event.stringValue = eventMap.getString("string", eventData.stringValue);
            if (eventData.audioPath != null) {
               event.volume = eventMap.getFloat("volume", eventData.volume);
               event.balance = eventMap.getFloat("balance", eventData.balance);
            }
            timeline.setFrame(frame++, event);
         }
         timelines.add(timeline);
      }

      float duration = 0.0F;
      for (int i = 0, n = timelines.size; i < n; i++) {
         duration = Math.max(duration, timelines.get(i).getDuration());
      }
      return new Animation(name, timelines, duration);
   }

   private void readDeformTimeline(
         JsonValue timelineMap, Skin skin, int slotIndex, String attachmentName, float scale, Array<Animation.Timeline> timelines) {
      int frames = timelineMap.size;
      if (frames == 0) {
         return;
      }
      Attachment attachment = skin.getAttachment(slotIndex, attachmentName);
      if (!(attachment instanceof VertexAttachment)) {
         throw new SerializationException("Deform attachment not found: " + attachmentName);
      }
      VertexAttachment vertexAttachment = (VertexAttachment)attachment;
      boolean weighted = vertexAttachment.getBones() != null;
      float[] vertices = vertexAttachment.getVertices();
      int deformLength = weighted ? (vertices.length / 3) << 1 : vertices.length;

      int beziers = countBezierSegments(timelineMap, 1);
      Animation.DeformTimeline timeline = new Animation.DeformTimeline(frames, beziers, slotIndex, vertexAttachment);

      JsonValue keyMap = timelineMap.child;
      float time = keyMap.getFloat("time", 0.0F);
      int frame = 0;
      int bezier = 0;
      while (true) {
         float[] deform;
         JsonValue verticesValue = keyMap.get("vertices");
         if (verticesValue == null) {
            deform = weighted ? new float[deformLength] : vertices;
         } else {
            deform = new float[deformLength];
            int start = keyMap.getInt("offset", 0);
            float[] raw = verticesValue.asFloatArray();
            int len = Math.min(raw.length, deformLength - start);
            if (scale == 1.0F) {
               System.arraycopy(raw, 0, deform, start, len);
            } else {
               for (int i = 0; i < len; i++) {
                  deform[start + i] = raw[i] * scale;
               }
            }
            if (!weighted) {
               for (int i = 0; i < deformLength; i++) {
                  deform[i] += vertices[i];
               }
            }
         }
         timeline.setFrame(frame, time, deform);
         JsonValue nextMap = keyMap.next;
         if (nextMap == null) {
            break;
         }
         float time2 = nextMap.getFloat("time", 0.0F);
         bezier = applyCurveSingle(keyMap, timeline, bezier, frame, 0, time, time2, 0.0F, 1.0F, 1.0F);
         keyMap = nextMap;
         time = time2;
         frame++;
      }
      timelines.add(timeline);
   }

   private void readRotateTimeline(JsonValue timelineMap, Animation.RotateTimeline timeline) {
      JsonValue keyMap = timelineMap.child;
      float time = keyMap.getFloat("time", 0.0F);
      float value = keyMap.has("angle") ? keyMap.getFloat("angle", 0.0F) : keyMap.getFloat("value", 0.0F);
      int frame = 0;
      int bezier = 0;
      while (true) {
         timeline.setFrame(frame, time, value);
         JsonValue nextMap = keyMap.next;
         if (nextMap == null) {
            break;
         }
         float time2 = nextMap.getFloat("time", 0.0F);
         float value2 = nextMap.has("angle") ? nextMap.getFloat("angle", 0.0F) : nextMap.getFloat("value", 0.0F);
         bezier = applyCurveSingle(keyMap, timeline, bezier, frame, 0, time, time2, value, value2, 1.0F);
         keyMap = nextMap;
         time = time2;
         value = value2;
         frame++;
      }
   }

   private void readCurveTimeline1(
         JsonValue timelineMap, Animation.CurveTimeline1 timeline, String valueKey, float defaultVal, float scale) {
      JsonValue keyMap = timelineMap.child;
      float time = keyMap.getFloat("time", 0.0F);
      float value = readFloatFallback(keyMap, valueKey, "value", defaultVal) * scale;
      int frame = 0;
      int bezier = 0;
      while (true) {
         timeline.setFrame(frame, time, value);
         JsonValue nextMap = keyMap.next;
         if (nextMap == null) {
            break;
         }
         float time2 = nextMap.getFloat("time", 0.0F);
         float value2 = readFloatFallback(nextMap, valueKey, "value", defaultVal) * scale;
         bezier = applyCurveSingle(keyMap, timeline, bezier, frame, 0, time, time2, value, value2, scale);
         keyMap = nextMap;
         time = time2;
         value = value2;
         frame++;
      }
   }

   private void readCurveTimeline2(
         JsonValue timelineMap, Animation.CurveTimeline2 timeline, String key1, String key2, float defaultVal, float scale) {
      JsonValue keyMap = timelineMap.child;
      float time = keyMap.getFloat("time", 0.0F);
      float v1 = keyMap.getFloat(key1, defaultVal) * scale;
      float v2 = keyMap.getFloat(key2, defaultVal) * scale;
      int frame = 0;
      int bezier = 0;
      while (true) {
         timeline.setFrame(frame, time, v1, v2);
         JsonValue nextMap = keyMap.next;
         if (nextMap == null) {
            break;
         }
         float time2 = nextMap.getFloat("time", 0.0F);
         float nv1 = nextMap.getFloat(key1, defaultVal) * scale;
         float nv2 = nextMap.getFloat(key2, defaultVal) * scale;
         bezier = applyCurveMulti(
               keyMap,
               timeline,
               bezier,
               frame,
               time,
               time2,
               new float[]{v1, v2},
               new float[]{nv1, nv2},
               scale);
         keyMap = nextMap;
         time = time2;
         v1 = nv1;
         v2 = nv2;
         frame++;
      }
   }

   /** Counts how many Bezier slots must be preallocated in CurveTimeline.PROPERTY_IDS. */
   private static int countBezierSegments(JsonValue timelineMap, int channels) {
      int total = 0;
      for (JsonValue keyMap = timelineMap.child; keyMap != null && keyMap.next != null; keyMap = keyMap.next) {
         JsonValue curve = keyMap.get("curve");
         if (curve != null && (curve.isNumber() || curve.isArray())) {
            total += channels;
         }
      }
      return total;
   }

   /**
    * Converts Spine 3.8 normalized Bezier curves (either shorthand {@code curve, c2, c3, c4}
    * or 4-float array {@code [cx1, cy1, cx2, cy2]}) OR Spine 4.x absolute Bezier arrays
    * into Spine 4.2 {@link Animation.CurveTimeline#setBezier}.
    */
   private int applyCurveSingle(
         JsonValue keyMap,
         Animation.CurveTimeline timeline,
         int bezier,
         int frame,
         int valueIdx,
         float time1,
         float time2,
         float value1,
         float value2,
         float scale) {
      JsonValue curve = keyMap.get("curve");
      if (curve == null) {
         return bezier;
      }
      if (curve.isString()) {
         if ("stepped".equals(curve.asString())) {
            timeline.PROPERTY_IDS[frame] = 1.0F;
         }
         return bezier;
      }
      if (curve.isNumber()) {
         // Spine 3.8 normalized shorthand: curve=cx1, c2=cy1, c3=cx2, c4=cy2
         float nx1 = curve.asFloat();
         float ny1 = keyMap.getFloat("c2", 0.0F);
         float nx2 = keyMap.getFloat("c3", 1.0F);
         float ny2 = keyMap.getFloat("c4", 1.0F);
         setNormalizedBezier(timeline, bezier, frame, valueIdx, time1, time2, value1, value2, nx1, ny1, nx2, ny2);
         return bezier + 1;
      }
      if (curve.isArray()) {
         float[] c = curve.asFloatArray();
         if (c.length >= 4) {
            if (!spine4Format) {
               setNormalizedBezier(timeline, bezier, frame, valueIdx, time1, time2, value1, value2, c[0], c[1], c[2], c[3]);
            } else {
               timeline.setBezier(bezier, frame, valueIdx, time1, value1, c[0], c[1] * scale, c[2], c[3] * scale, time2, value2);
            }
            return bezier + 1;
         }
      }
      return bezier;
   }

   private int applyCurveMulti(
         JsonValue keyMap,
         Animation.CurveTimeline timeline,
         int bezier,
         int frame,
         float time1,
         float time2,
         float[] v1,
         float[] v2,
         float uniformScale) {
      float[] scales = new float[v1.length];
      for (int i = 0; i < scales.length; i++) {
         scales[i] = uniformScale;
      }
      return applyCurveMulti(keyMap, timeline, bezier, frame, time1, time2, v1, v2, scales);
   }

   private int applyCurveMulti(
         JsonValue keyMap,
         Animation.CurveTimeline timeline,
         int bezier,
         int frame,
         float time1,
         float time2,
         float[] v1,
         float[] v2,
         float[] scales) {
      JsonValue curve = keyMap.get("curve");
      if (curve == null) {
         return bezier;
      }
      if (curve.isString()) {
         if ("stepped".equals(curve.asString())) {
            timeline.PROPERTY_IDS[frame] = 1.0F;
         }
         return bezier;
      }
      int channels = v1.length;
      if (curve.isNumber()) {
         float nx1 = curve.asFloat();
         float ny1 = keyMap.getFloat("c2", 0.0F);
         float nx2 = keyMap.getFloat("c3", 1.0F);
         float ny2 = keyMap.getFloat("c4", 1.0F);
         for (int ch = 0; ch < channels; ch++) {
            setNormalizedBezier(timeline, bezier++, frame, ch, time1, time2, v1[ch], v2[ch], nx1, ny1, nx2, ny2);
         }
         return bezier;
      }
      if (curve.isArray()) {
         float[] c = curve.asFloatArray();
         if (spine4Format && c.length == channels * 4) {
            // Spine 4.x per-channel absolute Bezier [cx1, cy1, cx2, cy2, ...]
            for (int ch = 0; ch < channels; ch++) {
               int o = ch * 4;
               timeline.setBezier(
                     bezier++, frame, ch, time1, v1[ch], c[o], c[o + 1] * scales[ch], c[o + 2], c[o + 3] * scales[ch], time2, v2[ch]);
            }
            return bezier;
         }
         if (c.length >= 4) {
            // Spine 3.7/3.8 shared 4-float normalized Bezier across all channels
            for (int ch = 0; ch < channels; ch++) {
               setNormalizedBezier(timeline, bezier++, frame, ch, time1, time2, v1[ch], v2[ch], c[0], c[1], c[2], c[3]);
            }
            return bezier;
         }
      }
      return bezier;
   }

   private static void setNormalizedBezier(
         Animation.CurveTimeline timeline,
         int bezier,
         int frame,
         int valueIdx,
         float time1,
         float time2,
         float value1,
         float value2,
         float nx1,
         float ny1,
         float nx2,
         float ny2) {
      float dt = time2 - time1;
      float dv = value2 - value1;
      float cx1 = time1 + nx1 * dt;
      float cy1 = value1 + ny1 * dv;
      float cx2 = time1 + nx2 * dt;
      float cy2 = value1 + ny2 * dv;
      timeline.setBezier(bezier, frame, valueIdx, time1, value1, cx1, cy1, cx2, cy2, time2, value2);
   }

   private static float[] readTransformMixes(JsonValue keyMap) {
      float defaultMix = keyMap.has("mixRotate") || keyMap.has("mixX") ? 0.0F : 1.0F;
      float rot = keyMap.getFloat("mixRotate", keyMap.getFloat("rotateMix", defaultMix));
      float trans = keyMap.getFloat("translateMix", defaultMix);
      float mx = keyMap.getFloat("mixX", trans);
      float my = keyMap.getFloat("mixY", keyMap.getFloat("mixX", trans));
      float sc = keyMap.getFloat("scaleMix", defaultMix);
      float msx = keyMap.getFloat("mixScaleX", sc);
      float msy = keyMap.getFloat("mixScaleY", keyMap.getFloat("mixScaleX", sc));
      float msh = keyMap.getFloat("mixShearY", keyMap.getFloat("shearMix", defaultMix));
      return new float[]{rot, mx, my, msx, msy, msh};
   }

   private static float[] readPathMixes(JsonValue keyMap) {
      float rot = keyMap.getFloat("mixRotate", keyMap.getFloat("rotateMix", 1.0F));
      float trans = keyMap.getFloat("translateMix", 1.0F);
      float mx = keyMap.getFloat("mixX", trans);
      float my = keyMap.getFloat("mixY", trans);
      return new float[]{rot, mx, my};
   }

   private static float readFloatFallback(JsonValue map, String key1, String key2, float defaultVal) {
      if (map.has(key1)) {
         return map.getFloat(key1, defaultVal);
      }
      return map.getFloat(key2, defaultVal);
   }

   private static int parseInheritMode(String value) {
      if (value == null) {
         return BoneData.Inherit.NORMAL;
      }
      switch (value.toLowerCase()) {
         case "onlytranslation":
            return BoneData.Inherit.ONLY_TRANSLATION;
         case "norotationorreflection":
            return BoneData.Inherit.NO_ROTATION_OR_REFLECTION;
         case "noscale":
            return BoneData.Inherit.NO_SCALE;
         case "noscaleorreflection":
            return BoneData.Inherit.NO_SCALE_OR_REFLECTION;
         default:
            return BoneData.Inherit.NORMAL;
      }
   }

   private static BlendMode parseBlendMode(String value) {
      if (value == null) {
         return BlendMode.NORMAL;
      }
      switch (value.toLowerCase()) {
         case "additive":
            return BlendMode.ADDITIVE;
         case "multiply":
            return BlendMode.MULTIPLY;
         case "screen":
            return BlendMode.SCREEN;
         default:
            return BlendMode.NORMAL;
      }
   }

   private static int parsePositionMode(String value) {
      return "fixed".equalsIgnoreCase(value)
            ? PathConstraintData.PositionMode.FIXED
            : PathConstraintData.PositionMode.PERCENT;
   }

   private static int parseSpacingMode(String value) {
      if (value == null) {
         return PathConstraintData.SpacingMode.LENGTH;
      }
      switch (value.toLowerCase()) {
         case "fixed":
            return PathConstraintData.SpacingMode.FIXED;
         case "percent":
            return PathConstraintData.SpacingMode.PERCENT;
         case "proportional":
            return PathConstraintData.SpacingMode.PROPORTIONAL;
         default:
            return PathConstraintData.SpacingMode.LENGTH;
      }
   }

   private static int parseRotateMode(String value) {
      if (value == null) {
         return PathConstraintData.RotateMode.TANGENT;
      }
      switch (value.toLowerCase()) {
         case "chain":
            return PathConstraintData.RotateMode.CHAIN;
         case "chainscale":
            return PathConstraintData.RotateMode.CHAIN_SCALE;
         default:
            return PathConstraintData.RotateMode.TANGENT;
      }
   }

   private static Color parseColorOrDefault(String hex, boolean hasAlpha) {
      Color c = new Color(1.0F, 1.0F, 1.0F, 1.0F);
      parseColor(hex, c, hasAlpha);
      return c;
   }

   private static void parseColor(String hex, Color out, boolean hasAlpha) {
      if (hex == null || hex.isEmpty()) {
         return;
      }
      String h = hex.startsWith("#") ? hex.substring(1) : hex;
      if (h.length() < 6) {
         return;
      }
      out.r = Integer.parseInt(h.substring(0, 2), 16) / 255.0F;
      out.g = Integer.parseInt(h.substring(2, 4), 16) / 255.0F;
      out.b = Integer.parseInt(h.substring(4, 6), 16) / 255.0F;
      if (hasAlpha && h.length() >= 8) {
         out.a = Integer.parseInt(h.substring(6, 8), 16) / 255.0F;
      } else {
         out.a = 1.0F;
      }
   }

   @Null
   private static BoneData findBone(SkeletonData data, String name) {
      Object[] items = data.bones.items;
      for (int i = 0, n = data.bones.size; i < n; i++) {
         BoneData b = (BoneData)items[i];
         if (b.name.equals(name)) {
            return b;
         }
      }
      return null;
   }

   @Null
   private static SlotData findSlot(SkeletonData data, String name) {
      Object[] items = data.slots.items;
      for (int i = 0, n = data.slots.size; i < n; i++) {
         SlotData s = (SlotData)items[i];
         if (s.name.equals(name)) {
            return s;
         }
      }
      return null;
   }

   @Null
   private static IkConstraintData findIkConstraint(SkeletonData data, String name) {
      int idx = findIkConstraintIndex(data, name);
      return idx >= 0 ? data.ikConstraints.get(idx) : null;
   }

   private static int findIkConstraintIndex(SkeletonData data, String name) {
      Object[] items = data.ikConstraints.items;
      for (int i = 0, n = data.ikConstraints.size; i < n; i++) {
         if (((IkConstraintData)items[i]).name.equals(name)) {
            return i;
         }
      }
      return -1;
   }

   @Null
   private static TransformConstraintData findTransformConstraint(SkeletonData data, String name) {
      int idx = findTransformConstraintIndex(data, name);
      return idx >= 0 ? data.transformConstraints.get(idx) : null;
   }

   private static int findTransformConstraintIndex(SkeletonData data, String name) {
      Object[] items = data.transformConstraints.items;
      for (int i = 0, n = data.transformConstraints.size; i < n; i++) {
         if (((TransformConstraintData)items[i]).name.equals(name)) {
            return i;
         }
      }
      return -1;
   }

   @Null
   private static PathConstraintData findPathConstraint(SkeletonData data, String name) {
      int idx = findPathConstraintIndex(data, name);
      return idx >= 0 ? data.pathConstraints.get(idx) : null;
   }

   private static int findPathConstraintIndex(SkeletonData data, String name) {
      Object[] items = data.pathConstraints.items;
      for (int i = 0, n = data.pathConstraints.size; i < n; i++) {
         if (((PathConstraintData)items[i]).name.equals(name)) {
            return i;
         }
      }
      return -1;
   }

   @Null
   private static EventData findEvent(SkeletonData data, String name) {
      Object[] items = data.events.items;
      for (int i = 0, n = data.events.size; i < n; i++) {
         EventData e = (EventData)items[i];
         if (e.name.equals(name)) {
            return e;
         }
      }
      return null;
   }

   private static final class LinkedMesh {
      final MeshAttachment mesh;
      @Null
      final String skin;
      final int slotIndex;
      final String parent;
      final boolean inheritDeform;

      LinkedMesh(MeshAttachment mesh, @Null String skin, int slotIndex, String parent, boolean inheritDeform) {
         this.mesh = mesh;
         this.skin = skin;
         this.slotIndex = slotIndex;
         this.parent = parent;
         this.inheritDeform = inheritDeform;
      }
   }
}
