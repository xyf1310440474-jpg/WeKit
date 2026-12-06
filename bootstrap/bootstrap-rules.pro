# Independently built payloads call these symbols without bootstrap's R8 mapping.
-keep class com.wkwt.app.loader.api.** { *; }
-keep class com.wkwt.app.loader.abc.** { *; }
-keep class kotlin.** { *; }
-keep class dev.ujhhgtg.reflekt.** { *; }
# Native registration and injection metadata name these classes directly.
-keep class com.wkwt.app.bootstrap.loader.entry.** { *; }
-keep class com.wkwt.app.bootstrap.payload.LoaderNatives { *; }

# BeanShell snapshots use Java serialization of AST classes and fields.
-keep class bsh.** { *; }
