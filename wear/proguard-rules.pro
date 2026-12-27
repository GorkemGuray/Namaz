# R8 / ProGuard Configuration for Namaz Wear OS App

-keepclasseswithmembernames class * {
    native <methods>;
}

-keep class co.gorkem.namaz.core.WearPrayerData { *; }
-keep class co.gorkem.namaz.core.WearPrayerItem { *; }
-keep class co.gorkem.namaz.core.WearNextPrayer { *; }
-keep class co.gorkem.namaz.core.WearKerahatInfo { *; }
-keep class co.gorkem.namaz.core.AladhanResponse { *; }
-keep class co.gorkem.namaz.core.Aladhan** { *; }
-keep class co.gorkem.namaz.core.offline.DistrictDb { *; }
