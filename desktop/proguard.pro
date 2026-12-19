# ProGuard for the PC build (task :desktop:obfJar). ONLY obfuscates our own code (com.tlnt.**): libraries
# (libGDX, kryo/kryonet, okhttp, box2dlights, textratypist, jackson, lwjgl...) are libraryjars and stay untouched.
# Mapping: desktop/build/obf/mapping.txt — KEEP one per release to read stack traces (retrace).
# Renaming style / optimization are toggled in desktop/build.gradle (-Pobf=..., -Popt=on).

-dontwarn **
-dontnote **
-dontusemixedcaseclassnames
-keepattributes InnerClasses,EnclosingMethod,Signature,*Annotation*,Exceptions
-renamesourcefileattribute ""
-repackageclasses 'a'
-allowaccessmodification
-overloadaggressively

# Entry points
-keep public class com.tlnt.desktop.DesktopLauncher { public static void main(java.lang.String[]); }
# Custom LWJGL3 backend class override (must keep exact class & method names for gdx-backend-lwjgl3!)
-keep class com.badlogic.gdx.** { *; }

# Loaded dynamically via Class.forName("com.tlnt.net.KryoNetworkClient") in ServerPacketSender.
-keep class com.tlnt.net.KryoNetworkClient { *; }
-keep class com.tlnt.net.NetworkClient { *; }
-keep interface com.tlnt.net.INetworkClient { *; }
-keep class com.tlnt.core.JvmTaskScheduler { *; }
-keep interface com.tlnt.core.TaskScheduler$IScheduler { *; }

# Kryo packets (KryoNet): FieldSerializer writes fields IN NAME ORDER -> renaming a field = protocol mismatch with the server.
-keep class com.tlnt.net.DataPacket { *; }
-keep class com.tlnt.net.FragmentPacket { *; }

# Enum / native / Serializable — standard rules
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclasseswithmembernames,includedescriptorclasses class * { native <methods>; }
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}
