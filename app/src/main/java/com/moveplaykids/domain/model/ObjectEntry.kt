package com.moveplaykids.domain.model

import androidx.compose.ui.geometry.Offset

data class ObjectEntry(
    val id: String,
    val labelEn: String,
    val labelTr: String,
    val descriptionTr: String,
    val whatItDoesTr: String? = null,  // Ne işe yarar — çocuk dostu açıklama
    val category: ObjectCategory,
    val activities: List<Activity>,
    val funFact: String? = null,
    val triggerGame: GameTrigger? = null,
)

data class GameTrigger(
    val gameId: String,
    val promptTr: String,
    val confirmLabel: String,
)

data class Activity(
    val id: String,
    val title: String,
    val description: String,
    val steps: List<ActivityStep>,
    val difficulty: Difficulty,
    // JSON'dan { "first": 4, "last": 10 } olarak geliyor — IntRange yerine AgeRange
    val ageRange: AgeRange = AgeRange(4, 10),
    val estimatedMinutes: Int,
    val physicalActivity: PhysicalLevel,
)

/** Gson-serialize edilebilir yaş aralığı */
data class AgeRange(val first: Int, val last: Int)

data class ActivityStep(
    val order: Int,
    val instruction: String,
    val durationSeconds: Int,
    val tip: String? = null,
)

enum class ObjectCategory { FURNITURE, TEXTILE, KITCHEN, TOY, STATIONERY, CLOTHING, ELECTRONICS, OTHER }
enum class Difficulty { EASY, MEDIUM, HARD }
enum class PhysicalLevel { LOW, MEDIUM, HIGH }

/**
 * 10 parmak ucu pozisyonu (normalize 0..1) — MediaPipe HandLandmarker landmark indeksleri:
 * Thumb=4, Index=8, Middle=12, Ring=16, Pinky=20 — her iki el için
 */
data class FingertipState(
    val leftFingertips: List<Offset> = emptyList(),   // max 5 nokta
    val rightFingertips: List<Offset> = emptyList(),  // max 5 nokta
) {
    /** Tüm aktif parmak uçlarını tek liste olarak ver */
    val allTips: List<Offset> get() = leftFingertips + rightFingertips
}
