# Veritabanı Şeması

## Genel Yaklaşım

MVP'de **offline-first**. Tüm veriler **Room DB** (yapılandırılmış veriler) ve **DataStore Preferences** (ayarlar) ile cihazda tutulur. Backend (Supabase) Faz 2'de eklenir.

---

## Lokal Veri Katmanı

### Room Database Kurulumu

```kotlin
@Database(
    entities = [
        GameScoreEntity::class,
        ActivitySessionEntity::class,
        DiscoveredObjectEntity::class,
        EarnedBadgeEntity::class,
        DailySummaryEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class MovePlayDatabase : RoomDatabase() {
    abstract fun gameScoreDao(): GameScoreDao
    abstract fun activitySessionDao(): ActivitySessionDao
    abstract fun discoveredObjectDao(): DiscoveredObjectDao
    abstract fun dailySummaryDao(): DailySummaryDao
}

// Hilt modülünde
@Provides
@Singleton
fun provideDatabase(@ApplicationContext context: Context): MovePlayDatabase =
    Room.databaseBuilder(context, MovePlayDatabase::class.java, "moveplay.db")
        .build()
```

---

### 1. Oyun Skorları

```kotlin
@Entity(tableName = "game_scores")
data class GameScoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameType: String,           // "balloon_pop" | "endless_runner" | "dodge_game" | "soccer_shot"
    val score: Int,
    val playedAt: Long,             // epoch millis
    val durationSeconds: Int,
    val difficultyLevel: Int,
    val movementCount: Int,
)

@Dao
interface GameScoreDao {
    @Query("SELECT * FROM game_scores WHERE gameType = :gameType ORDER BY score DESC LIMIT 10")
    fun getTopScores(gameType: String): Flow<List<GameScoreEntity>>

    @Query("SELECT MAX(score) FROM game_scores WHERE gameType = :gameType")
    suspend fun getBestScore(gameType: String): Int?

    @Insert
    suspend fun insert(score: GameScoreEntity)
}
```

---

### 2. Aktivite Oturumları

```kotlin
@Entity(tableName = "activity_sessions")
data class ActivitySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionType: String,        // "game" | "explore"
    val gameId: String?,
    val startedAt: Long,
    val endedAt: Long?,
    val totalMovements: Int = 0,
    val activeSeconds: Int = 0,
    val idleSeconds: Int = 0,
    val objectsDiscovered: String = "[]",     // JSON array
    val activitiesCompleted: String = "[]",   // JSON array
)

@Dao
interface ActivitySessionDao {
    @Query("SELECT * FROM activity_sessions WHERE startedAt >= :fromMs ORDER BY startedAt DESC")
    fun getSessionsSince(fromMs: Long): Flow<List<ActivitySessionEntity>>

    @Query("""
        SELECT 
            SUM(activeSeconds) as totalActive,
            SUM(idleSeconds) as totalIdle,
            COUNT(*) as sessionCount
        FROM activity_sessions 
        WHERE startedAt >= :dayStartMs
    """)
    suspend fun getDailySummary(dayStartMs: Long): DailySummaryResult?

    @Insert
    suspend fun insert(session: ActivitySessionEntity): Long

    @Update
    suspend fun update(session: ActivitySessionEntity)
}

data class DailySummaryResult(
    val totalActive: Int,
    val totalIdle: Int,
    val sessionCount: Int,
)
```

---

### 3. Keşif Koleksiyonu

```kotlin
@Entity(tableName = "discovered_objects")
data class DiscoveredObjectEntity(
    @PrimaryKey val objectId: String,
    val firstDiscoveredAt: Long,
    val timesDiscovered: Int = 1,
    val activitiesCompleted: String = "[]",   // JSON array
)

@Entity(tableName = "earned_badges")
data class EarnedBadgeEntity(
    @PrimaryKey val badgeId: String,
    val earnedAt: Long,
)

@Dao
interface DiscoveredObjectDao {
    @Query("SELECT COUNT(*) FROM discovered_objects")
    fun getTotalDiscovered(): Flow<Int>

    @Query("SELECT * FROM discovered_objects ORDER BY firstDiscoveredAt DESC")
    fun getAllDiscovered(): Flow<List<DiscoveredObjectEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfNew(obj: DiscoveredObjectEntity)

    @Query("UPDATE discovered_objects SET timesDiscovered = timesDiscovered + 1 WHERE objectId = :id")
    suspend fun incrementTimesDiscovered(id: String)
}
```

---

### 4. Günlük Özet (Materialized Cache)

```kotlin
@Entity(tableName = "daily_summaries", indices = [Index(value = ["date"], unique = true)])
data class DailySummaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,               // "2026-04-29"
    val totalMinutes: Int = 0,
    val gameMinutes: Int = 0,
    val exploreMinutes: Int = 0,
    val totalMovements: Int = 0,
    val objectsDiscovered: Int = 0,
    val activitiesCompleted: Int = 0,
)

@Dao
interface DailySummaryDao {
    @Query("SELECT * FROM daily_summaries ORDER BY date DESC LIMIT 30")
    fun getLast30Days(): Flow<List<DailySummaryEntity>>

    @Query("SELECT * FROM daily_summaries WHERE date = :date")
    suspend fun getByDate(date: String): DailySummaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(summary: DailySummaryEntity)
}
```

---

## DataStore Preferences (Ayarlar)

```kotlin
object PreferenceKeys {
    val PARENT_PIN_HASH = stringPreferencesKey("parent_pin_hash")
    val DAILY_LIMIT_MINUTES = intPreferencesKey("daily_limit_minutes")
    val AGE_GROUP = stringPreferencesKey("age_group")          // "4-5" | "6-7" | "8-10"
    val TTS_SPEED = floatPreferencesKey("tts_speed")           // 0.5 - 1.5
    val SOUND_EFFECTS = booleanPreferencesKey("sound_effects")
    val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
    val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
    val CHILD_NAME = stringPreferencesKey("child_name")
    val AVATAR_ID = stringPreferencesKey("avatar_id")
    val FIRST_LAUNCH = booleanPreferencesKey("first_launch")
    // İlk kez görülen ekranlar (sesli anlatım için)
    val SEEN_SCREENS = stringSetPreferencesKey("seen_screens")
}

@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            dailyLimitMinutes = prefs[DAILY_LIMIT_MINUTES] ?: 0,
            ageGroup = prefs[AGE_GROUP] ?: "6-7",
            ttsSpeed = prefs[TTS_SPEED] ?: 0.85f,
            soundEffectsEnabled = prefs[SOUND_EFFECTS] ?: true,
            musicEnabled = prefs[MUSIC_ENABLED] ?: true,
            hapticEnabled = prefs[HAPTIC_ENABLED] ?: true,
        )
    }

    suspend fun updateDailyLimit(minutes: Int) {
        dataStore.edit { it[DAILY_LIMIT_MINUTES] = minutes }
    }

    suspend fun verifyPin(input: String): Boolean {
        val stored = dataStore.data.first()[PARENT_PIN_HASH] ?: return false
        return BCrypt.checkpw(input, stored)
    }

    suspend fun setPin(pin: String) {
        dataStore.edit { it[PARENT_PIN_HASH] = BCrypt.hashpw(pin, BCrypt.gensalt()) }
    }
}
```

---

## Supabase Şeması (Faz 2 - Backend)

Faz 2'de Kotlin **ktor HTTP client** veya **supabase-kt** kütüphanesi (`io.github.jan-tennert.supabase`) ile bağlantı kurulur.

```sql
-- Ebeveyn profilleri
CREATE TABLE profiles (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  parent_email TEXT UNIQUE NOT NULL,
  created_at TIMESTAMPTZ DEFAULT now()
);

-- Çocuk profilleri
CREATE TABLE children (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  profile_id UUID REFERENCES profiles(id) ON DELETE CASCADE,
  name TEXT,
  age_group TEXT CHECK (age_group IN ('4-5', '6-7', '8-10')),
  avatar_id TEXT,
  created_at TIMESTAMPTZ DEFAULT now()
);

-- Oyun skorları
CREATE TABLE game_scores (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  child_id UUID REFERENCES children(id) ON DELETE CASCADE,
  game_type TEXT NOT NULL CHECK (game_type IN ('balloon_pop', 'endless_runner', 'dodge_game', 'soccer_shot')),
  score INTEGER NOT NULL,
  duration_seconds INTEGER,
  difficulty_level INTEGER,
  movement_count INTEGER,
  played_at TIMESTAMPTZ DEFAULT now()
);

-- Aktivite logları
CREATE TABLE activity_sessions (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  child_id UUID REFERENCES children(id) ON DELETE CASCADE,
  session_type TEXT NOT NULL CHECK (session_type IN ('game', 'explore')),
  game_id TEXT,
  started_at TIMESTAMPTZ NOT NULL,
  ended_at TIMESTAMPTZ,
  total_movements INTEGER DEFAULT 0,
  active_seconds INTEGER DEFAULT 0
);

-- Keşfedilen nesneler
CREATE TABLE discovered_objects (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  child_id UUID REFERENCES children(id) ON DELETE CASCADE,
  object_id TEXT NOT NULL,
  first_discovered_at TIMESTAMPTZ DEFAULT now(),
  times_discovered INTEGER DEFAULT 1,
  UNIQUE(child_id, object_id)
);

-- RLS politikaları
ALTER TABLE children ENABLE ROW LEVEL SECURITY;
ALTER TABLE game_scores ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Users own children" ON children FOR ALL
  USING (profile_id = auth.uid());

CREATE POLICY "Users own scores" ON game_scores FOR ALL
  USING (child_id IN (SELECT id FROM children WHERE profile_id = auth.uid()));

-- İndeksler
CREATE INDEX idx_game_scores_child ON game_scores(child_id, played_at DESC);
CREATE INDEX idx_sessions_child ON activity_sessions(child_id, started_at DESC);
```

---

## Veri Senkronizasyonu (Faz 2)

### Strateji: Offline-First + Eventual Sync

```kotlin
@Singleton
class SyncManager @Inject constructor(
    private val localDb: MovePlayDatabase,
    private val supabase: SupabaseClient,
    private val settingsRepo: SettingsRepository,
) {
    suspend fun syncToCloud() {
        val lastSync = settingsRepo.getLastSyncTimestamp()

        // Local'den Supabase'e upsert
        localDb.gameScoreDao()
            .getScoresSince(lastSync)
            .first()
            .forEach { score ->
                supabase.from("game_scores").upsert(score.toRemote())
            }

        settingsRepo.setLastSyncTimestamp(System.currentTimeMillis())
    }
}
```

---

## Veri Saklama Politikası

| Veri Türü | Saklama Süresi | Neden |
|-----------|---------------|-------|
| Oyun skorları | Süresiz (lokal) | Çocuğun ilerleme motivasyonu |
| Aktivite logları | 90 gün | Ebeveyn paneli için yeterli |
| Günlük özet | 365 gün | Uzun vadeli trend |
| Keşif koleksiyonu | Süresiz | Koleksiyon motivasyonu |
| Kamera verileri | 0 (hiç saklanmaz) | Gizlilik - COPPA/KVKK |
