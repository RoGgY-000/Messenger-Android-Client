# Сохраняем атрибуты, необходимые для сериализации и работы suspend-функций в Retrofit
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*

# Запрещаем R8 трогать внутренности библиотеки Gson
-keep class com.google.gson.** { *; }

# Запрещаем оптимизатору удалять поля, помеченные аннотацией @SerializedName
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
