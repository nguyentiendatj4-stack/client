package com.tlnt.thirdparty.spine;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Null;
import com.tlnt.thirdparty.spine.attachment.AttachmentLoader;
import com.tlnt.thirdparty.spine.attachment.BoundingBoxAttachment;
import com.tlnt.thirdparty.spine.attachment.ClippingAttachment;
import com.tlnt.thirdparty.spine.attachment.MeshAttachment;
import com.tlnt.thirdparty.spine.attachment.PathAttachment;
import com.tlnt.thirdparty.spine.attachment.PointAttachment;
import com.tlnt.thirdparty.spine.attachment.RegionAttachment;
import com.tlnt.thirdparty.spine.attachment.Sequence;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies {@link SkeletonJson} loading FlowBoneEditor / Spine 3.8 JSON exports directly
 * into the client's native Spine 4.2 {@link SkeletonData}, {@link Skeleton}, and
 * {@link AnimationState} without requiring an OpenGL context.
 */
class SkeletonJsonTest {

   /** Headless stub AttachmentLoader that binds neutral UV TextureRegions without OpenGL. */
   private static AttachmentLoader stubLoader() {
      return new AttachmentLoader() {
         private TextureRegion fakeRegion() {
            return new TextureRegion() {
               @Override
               public float getU() {
                  return 0.0F;
               }

               @Override
               public float getV() {
                  return 0.0F;
               }

               @Override
               public float getU2() {
                  return 1.0F;
               }

               @Override
               public float getV2() {
                  return 1.0F;
               }
            };
         }

         @Override
         public RegionAttachment newRegionAttachment(String name, String path, @Null Sequence sequence) {
            RegionAttachment a = new RegionAttachment(name);
            a.setRegion(fakeRegion());
            return a;
         }

         @Override
         public MeshAttachment newMeshAttachment(String name, String path, @Null Sequence sequence) {
            MeshAttachment m = new MeshAttachment(name);
            m.setRegion(fakeRegion());
            return m;
         }

         @Override
         public BoundingBoxAttachment newBoundingBoxAttachment(String name) {
            return new BoundingBoxAttachment(name);
         }

         @Override
         public ClippingAttachment newClippingAttachment(String name) {
            return new ClippingAttachment(name);
         }

         @Override
         public PathAttachment newPathAttachment(String name) {
            return new PathAttachment(name);
         }

         @Override
         public PointAttachment newPointAttachment(String name) {
            return new PointAttachment(name);
         }
      };
   }

   @Test
   void loadsFullSpine38JsonAndAnimatesCorrectly() {
      String spine38Json = "{\n"
            + "  \"skeleton\": { \"hash\": \"abc123\", \"spine\": \"3.8.99\", \"x\": -64, \"y\": 0, \"width\": 128, \"height\": 160, \"fps\": 30 },\n"
            + "  \"bones\": [\n"
            + "    { \"name\": \"root\" },\n"
            + "    { \"name\": \"hip\", \"parent\": \"root\", \"x\": 0, \"y\": 50, \"length\": 40 },\n"
            + "    { \"name\": \"arm\", \"parent\": \"hip\", \"x\": 10, \"y\": 20, \"rotation\": 15, \"length\": 30, \"transform\": \"noScale\" },\n"
            + "    { \"name\": \"ik_target\", \"parent\": \"root\", \"x\": 40, \"y\": 80 }\n"
            + "  ],\n"
            + "  \"slots\": [\n"
            + "    { \"name\": \"body\", \"bone\": \"hip\", \"color\": \"ffcc88ff\", \"attachment\": \"torso\", \"blend\": \"normal\" },\n"
            + "    { \"name\": \"fx\", \"bone\": \"arm\", \"color\": \"ffffffff\", \"dark\": \"112233\", \"attachment\": \"blade\", \"blend\": \"additive\" },\n"
            + "    { \"name\": \"cape\", \"bone\": \"hip\", \"attachment\": \"cape_mesh\" }\n"
            + "  ],\n"
            + "  \"ik\": [\n"
            + "    { \"name\": \"arm_ik\", \"order\": 0, \"bones\": [\"arm\"], \"target\": \"ik_target\", \"bendPositive\": false, \"mix\": 0.75, \"softness\": 4 }\n"
            + "  ],\n"
            + "  \"transform\": [\n"
            + "    { \"name\": \"follow_x\", \"order\": 1, \"bones\": [\"arm\"], \"target\": \"ik_target\", \"rotateMix\": 0.5, \"translateMix\": 0.25, \"scaleMix\": 0, \"shearMix\": 0, \"local\": true }\n"
            + "  ],\n"
            + "  \"skins\": [\n"
            + "    {\n"
            + "      \"name\": \"default\",\n"
            + "      \"attachments\": {\n"
            + "        \"body\": {\n"
            + "          \"torso\": { \"type\": \"region\", \"x\": 4, \"y\": 12, \"rotation\": 5, \"width\": 64, \"height\": 80, \"color\": \"ffffffcc\" }\n"
            + "        },\n"
            + "        \"fx\": {\n"
            + "          \"blade\": { \"width\": 48, \"height\": 16 },\n"
            + "          \"blade_glow\": { \"width\": 64, \"height\": 24 }\n"
            + "        },\n"
            + "        \"cape\": {\n"
            + "          \"cape_mesh\": {\n"
            + "            \"type\": \"mesh\",\n"
            + "            \"uvs\": [0, 0, 1, 0, 1, 1, 0, 1],\n"
            + "            \"triangles\": [0, 1, 2, 2, 3, 0],\n"
            + "            \"vertices\": [-10, 10, 10, 10, 10, -10, -10, -10],\n"
            + "            \"hull\": 4,\n"
            + "            \"width\": 20, \"height\": 20\n"
            + "          }\n"
            + "        }\n"
            + "      }\n"
            + "    },\n"
            + "    {\n"
            + "      \"name\": \"fire_skin\",\n"
            + "      \"attachments\": {\n"
            + "        \"cape\": {\n"
            + "          \"cape_mesh\": { \"type\": \"linkedmesh\", \"skin\": \"default\", \"parent\": \"cape_mesh\", \"deform\": true }\n"
            + "        }\n"
            + "      }\n"
            + "    }\n"
            + "  ],\n"
            + "  \"events\": {\n"
            + "    \"hit\": { \"int\": 1, \"float\": 1.5, \"string\": \"slash\" }\n"
            + "  },\n"
            + "  \"animations\": {\n"
            + "    \"attack_1\": {\n"
            + "      \"bones\": {\n"
            + "        \"arm\": {\n"
            + "          \"rotate\": [\n"
            + "            { \"time\": 0, \"angle\": 0, \"curve\": 0.25, \"c2\": 0, \"c3\": 0.75, \"c4\": 1 },\n"
            + "            { \"time\": 1.0, \"angle\": 90, \"curve\": \"stepped\" },\n"
            + "            { \"time\": 1.5, \"angle\": 0 }\n"
            + "          ],\n"
            + "          \"translate\": [\n"
            + "            { \"time\": 0, \"x\": 0, \"y\": 0 },\n"
            + "            { \"time\": 1.0, \"x\": 20, \"y\": 40 }\n"
            + "          ],\n"
            + "          \"scale\": [\n"
            + "            { \"time\": 0 },\n"
            + "            { \"time\": 1.0, \"x\": 2.0, \"y\": 0.5 }\n"
            + "          ]\n"
            + "        }\n"
            + "      },\n"
            + "      \"slots\": {\n"
            + "        \"fx\": {\n"
            + "          \"attachment\": [\n"
            + "            { \"time\": 0, \"name\": \"blade\" },\n"
            + "            { \"time\": 0.5, \"name\": \"blade_glow\" }\n"
            + "          ],\n"
            + "          \"color\": [\n"
            + "            { \"time\": 0, \"color\": \"ffffffff\" },\n"
            + "            { \"time\": 1.0, \"color\": \"ff000000\" }\n"
            + "          ]\n"
            + "        }\n"
            + "      },\n"
            + "      \"deform\": {\n"
            + "        \"default\": {\n"
            + "          \"cape\": {\n"
            + "            \"cape_mesh\": [\n"
            + "              { \"time\": 0 },\n"
            + "              { \"time\": 1.0, \"offset\": 2, \"vertices\": [4, -6] }\n"
            + "            ]\n"
            + "          }\n"
            + "        }\n"
            + "      },\n"
            + "      \"drawOrder\": [\n"
            + "        { \"time\": 0.5, \"offsets\": [ { \"slot\": \"body\", \"offset\": 2 } ] }\n"
            + "      ],\n"
            + "      \"events\": [\n"
            + "        { \"time\": 0.4, \"name\": \"hit\", \"int\": 99 }\n"
            + "      ]\n"
            + "    }\n"
            + "  }\n"
            + "}";

      SkeletonJson loader = new SkeletonJson(stubLoader());
      loader.setScale(0.5F);
      SkeletonData data = loader.readSkeletonData(spine38Json);

      assertEquals("3.8.99", data.version);
      assertEquals(4, data.bones.size);
      assertEquals(3, data.slots.size);
      assertEquals(2, data.skins.size);
      assertEquals(1, data.ikConstraints.size);
      assertEquals(1, data.transformConstraints.size);
      assertEquals(1, data.events.size);
      assertEquals(1, data.animations.size);

      // Verify scale applied to bones & constraints
      BoneData hip = data.bones.get(1);
      BoneData arm = data.bones.get(2);
      assertEquals(25.0F, hip.y, 0.001F);
      assertEquals(BoneData.Inherit.NO_SCALE, arm.inherit);
      assertEquals(-1, data.ikConstraints.get(0).bendDirection);
      assertEquals(2.0F, data.ikConstraints.get(0).softness, 0.001F);
      assertEquals(0.5F, data.transformConstraints.get(0).mixRotate, 0.001F);
      assertEquals(0.25F, data.transformConstraints.get(0).mixX, 0.001F);

      // Verify slot blend mode & dark color
      assertEquals(BlendMode.ADDITIVE, data.slots.get(1).blendMode);
      assertNotNull(data.slots.get(1).darkColor);

      // Verify linked mesh resolved to parent mesh
      Skin fireSkin = data.findSkin("fire_skin");
      assertNotNull(fireSkin);
      MeshAttachment linkedCape = (MeshAttachment)fireSkin.getAttachment(2, "cape_mesh");
      assertNotNull(linkedCape);
      assertNotNull(linkedCape.parentMesh);

      // Step the animation on a real Skeleton + AnimationState
      Skeleton skeleton = new Skeleton(data);
      skeleton.setSlotsToSetupPose();
      Animation anim = data.findAnimation("attack_1");
      assertNotNull(anim);
      assertEquals(1.5F, anim.getDuration(), 0.001F);

      Array<Event> firedEvents = new Array<>();
      AnimationState state = new AnimationState(new AnimationStateData(data));
      state.addListener(new AnimationState.AnimationStateAdapter() {
         @Override
         public void event(AnimationState.TrackEntry entry, Event event) {
            firedEvents.add(event);
         }
      });
      state.setAnimation(0, "attack_1", false);

      // Advance to t = 0.5s (Bezier midpoint of 0..90 is 45 deg, translate scaled by 0.5 -> (5, 10), scale -> (1.5, 0.75))
      state.update(0.5F);
      state.apply(skeleton);
      Bone armBone = skeleton.bones.get(2);
      assertEquals(15.0F + 45.0F, armBone.rotation, 1.5F, "Spine 3.8 symmetric ease-in-out midpoint");
      assertEquals(5.0F + 5.0F, armBone.x, 0.01F);
      assertEquals(10.0F + 10.0F, armBone.y, 0.01F);
      assertEquals(1.5F, armBone.scaleX, 0.01F);
      assertEquals(0.75F, armBone.scaleY, 0.01F);

      // Slot switched to blade_glow and event fired at t=0.4s
      Slot fxSlot = skeleton.slots.get(1);
      assertEquals("blade_glow", fxSlot.attachment.toString());
      assertEquals(0.5F, fxSlot.color.a, 0.02F);
      assertEquals(1, firedEvents.size);
      assertEquals(99, firedEvents.get(0).intValue);
      assertEquals("slash", firedEvents.get(0).stringValue);

      // Draw order moved "body" (index 0) by +2 to the end
      assertEquals("body", skeleton.drawOrder.get(2).data.name);

      // Advance into stepped hold at t = 1.25s (rotation stays pinned at setup 15 + 90 = 105)
      state.update(0.75F);
      state.apply(skeleton);
      assertEquals(105.0F, armBone.rotation, 0.01F, "Stepped curve holds value until next keyframe");

      // Advance to t = 1.5s -> rotation snaps to setup 15 + 0 = 15
      state.update(0.25F);
      state.apply(skeleton);
      assertEquals(15.0F, armBone.rotation, 0.01F);
   }

   @Test
   void supportsLegacySkinMapAndArrayBezierCurve() {
      String json = "{\n"
            + "  \"skeleton\": { \"spine\": \"3.8.75\" },\n"
            + "  \"bones\": [ { \"name\": \"root\" } ],\n"
            + "  \"slots\": [ { \"name\": \"s\", \"bone\": \"root\", \"attachment\": \"img\" } ],\n"
            + "  \"skins\": {\n"
            + "    \"default\": {\n"
            + "      \"s\": { \"img\": { \"width\": 32, \"height\": 32 } }\n"
            + "    }\n"
            + "  },\n"
            + "  \"animations\": {\n"
            + "    \"spin\": {\n"
            + "      \"bones\": {\n"
            + "        \"root\": {\n"
            + "          \"rotate\": [\n"
            + "            { \"time\": 0, \"angle\": 0, \"curve\": [0.0, 1.0, 0.5, 1.0] },\n"
            + "            { \"time\": 1.0, \"angle\": 100 }\n"
            + "          ]\n"
            + "        }\n"
            + "      }\n"
            + "    }\n"
            + "  }\n"
            + "}";

      SkeletonData data = new SkeletonJson(stubLoader()).readSkeletonData(json);
      assertNotNull(data.defaultSkin);
      assertNotNull(data.defaultSkin.getAttachment(0, "img"));

      Skeleton skeleton = new Skeleton(data);
      skeleton.setSlotsToSetupPose();
      AnimationState state = new AnimationState(new AnimationStateData(data));
      state.setAnimation(0, "spin", false);
      state.update(0.5F);
      state.apply(skeleton);
      // Fast ease-out curve [0, 1, 0.5, 1] at t=0.5 must be well above linear midpoint 50
      assertTrue(skeleton.bones.get(0).rotation > 70.0F,
            "3.8 array curve [0,1,0.5,1] should ease out fast: " + skeleton.bones.get(0).rotation);
      assertFalse(skeleton.bones.get(0).rotation > 100.0F);
      assertNull(data.findSkin("nonexistent"));
   }
}
