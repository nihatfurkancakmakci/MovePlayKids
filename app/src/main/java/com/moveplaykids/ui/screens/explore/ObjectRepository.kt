package com.moveplaykids.ui.screens.explore

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.moveplaykids.domain.model.ObjectEntry
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ObjectRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val objects: List<ObjectEntry> by lazy { loadObjects() }

    private val byLabelEn: Map<String, ObjectEntry> by lazy {
        objects.associateBy { it.labelEn.lowercase() }
    }

    private val byLabelTr: Map<String, ObjectEntry> by lazy {
        objects.associateBy { it.labelTr.lowercase() }
    }

    /**
     * ML Kit Image Labeler'ın döndürdüğü etiketle eşleştir.
     * Labeler bazen çok kelimeli döndürür ("Computer mouse", "Cardboard box")
     * — her kelimeyi ayrı ayrı dene, sonra tam eşleşme dene.
     */
    fun findByLabelEn(rawLabel: String): ObjectEntry? {
        val label = rawLabel.lowercase().trim()

        // 1. Tam eşleşme
        byLabelEn[label]?.let { return it }

        // 2. Her entry'nin labelEn'i raw label'ın içinde mi? (partial match)
        objects.forEach { entry ->
            if (label.contains(entry.labelEn.lowercase())) return entry
        }

        // 3. Raw label, entry labelEn'i içeriyor mu? (ters partial)
        objects.forEach { entry ->
            if (entry.labelEn.lowercase().split(" ").any { word -> label.contains(word) && word.length > 3 }) {
                return entry
            }
        }

        return null
    }

    fun findByLabelTr(labelTr: String): ObjectEntry? {
        return byLabelTr[labelTr.lowercase().trim()]
    }

    fun getAll(): List<ObjectEntry> = objects

    private fun loadObjects(): List<ObjectEntry> = try {
        val json = context.assets.open("objects/objects.json")
            .bufferedReader()
            .use { it.readText() }
        val type = object : TypeToken<List<ObjectEntry>>() {}.type
        Gson().fromJson<List<ObjectEntry>>(json, type)
    } catch (e: Exception) {
        e.printStackTrace()
        emptyList()
    }
}
