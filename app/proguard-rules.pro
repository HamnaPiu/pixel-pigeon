# ML Kit creates its registrars by reflection; without this the release build crashes on opening the scanner.
-keep class * implements com.google.firebase.components.ComponentRegistrar { <init>(); }
