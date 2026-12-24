package com.gymledger.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gymledger.app.domain.model.AppTheme
import com.gymledger.app.domain.model.EntitlementTier
import com.gymledger.app.domain.model.ExerciseLibraryState
import com.gymledger.app.domain.model.ThemePalette
import com.gymledger.app.domain.model.UserSettings
import com.gymledger.app.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.gymLedgerDataStore by preferencesDataStore(name = "gymledger_prefs")

data class PersistedTimerPrefs(
    val endEpochMs: Long? = null,
    val pausedRemainingMs: Long? = null,
    val totalDurationSec: Int = 90,
    val exerciseName: String = ""
)

data class ScheduleOverridePrefs(
    val dismissedMissedEpochDay: Long? = null,
    val shiftDays: Int = 0,
    val shiftExpiresEpochDay: Long? = null
)

class SettingsDataStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val DEFAULT_REST_SEC = intPreferencesKey("default_rest_sec")
        val AUTO_START_TIMER = booleanPreferencesKey("auto_start_timer")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATE_ENABLED = booleanPreferencesKey("vibrate_enabled")
        val THEME = stringPreferencesKey("theme")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val SHOW_RPE_RIR = booleanPreferencesKey("show_rpe_rir")
        val OVERLOAD_HINTS_ENABLED = booleanPreferencesKey("overload_hints_enabled")
        val DEFAULT_BAR_WEIGHT_KG = doublePreferencesKey("default_bar_weight_kg")
        val PLATE_INVENTORY_KG = stringPreferencesKey("plate_inventory_kg_json")
        val PLATE_INVENTORY_LB = stringPreferencesKey("plate_inventory_lb_json")

        val TIMER_END_EPOCH_MS = longPreferencesKey("active_timer_end_epoch_ms")
        val TIMER_PAUSED_REM_MS = longPreferencesKey("active_timer_paused_rem_ms")
        val TIMER_TOTAL_SEC = intPreferencesKey("active_timer_total_sec")
        val TIMER_EXERCISE_NAME = stringPreferencesKey("active_timer_exercise_name")

        val DISMISSED_MISSED_EPOCH_DAY = longPreferencesKey("dismissed_missed_epoch_day")
        val SHIFT_DAYS = intPreferencesKey("shift_days")
        val SHIFT_EXPIRES_EPOCH_DAY = longPreferencesKey("shift_expires_epoch_day")

        val SEED_VERSION = intPreferencesKey("seed_version")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val ENTITLEMENT_TIER = stringPreferencesKey("cached_entitlement_tier")
        val ENTITLEMENT_VERIFIED_AT = longPreferencesKey("entitlement_verified_at")
        val ENTITLEMENT_SKU = stringPreferencesKey("cached_entitlement_sku")
        val EXERCISE_LIBRARY_STATE_JSON = stringPreferencesKey("exercise_library_state_json")
    }

    val settingsFlow: Flow<UserSettings> = context.gymLedgerDataStore.data.map { prefs ->
        val unit = prefs[Keys.WEIGHT_UNIT]?.let { runCatching { WeightUnit.valueOf(it) }.getOrNull() } ?: WeightUnit.KG
        val theme = prefs[Keys.THEME]?.let { runCatching { AppTheme.valueOf(it) }.getOrNull() } ?: AppTheme.LIGHT
        val themePalette = prefs[Keys.THEME_PALETTE]?.let {
            runCatching { ThemePalette.valueOf(it) }.getOrNull()
        } ?: ThemePalette.DAYLIGHT_SLATE
        val platesKg = prefs[Keys.PLATE_INVENTORY_KG]?.let {
            runCatching { json.decodeFromString<List<Double>>(it) }.getOrNull()
        } ?: listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
        val platesLb = prefs[Keys.PLATE_INVENTORY_LB]?.let {
            runCatching { json.decodeFromString<List<Double>>(it) }.getOrNull()
        } ?: listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5)
        UserSettings(
            weightUnit = unit,
            defaultRestSec = (prefs[Keys.DEFAULT_REST_SEC] ?: 90).coerceIn(10, 600),
            autoStartTimer = prefs[Keys.AUTO_START_TIMER] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrateEnabled = prefs[Keys.VIBRATE_ENABLED] ?: true,
            theme = theme,
            themePalette = themePalette,
            showRpeRir = prefs[Keys.SHOW_RPE_RIR] ?: false,
            overloadHintsEnabled = prefs[Keys.OVERLOAD_HINTS_ENABLED] ?: true,
            defaultBarWeightKg = prefs[Keys.DEFAULT_BAR_WEIGHT_KG] ?: 20.0,
            plateInventoryKg = platesKg,
            plateInventoryLb = platesLb
        )
    }

    suspend fun getSettings(): UserSettings = settingsFlow.first()

    suspend fun updateSettings(settings: UserSettings) {
        context.gymLedgerDataStore.edit { prefs ->
            prefs[Keys.WEIGHT_UNIT] = settings.weightUnit.name
            prefs[Keys.DEFAULT_REST_SEC] = settings.defaultRestSec.coerceIn(10, 600)
            prefs[Keys.AUTO_START_TIMER] = settings.autoStartTimer
            prefs[Keys.SOUND_ENABLED] = settings.soundEnabled
            prefs[Keys.VIBRATE_ENABLED] = settings.vibrateEnabled
            prefs[Keys.THEME] = settings.theme.name
            prefs[Keys.THEME_PALETTE] = settings.themePalette.name
            prefs[Keys.SHOW_RPE_RIR] = settings.showRpeRir
            prefs[Keys.OVERLOAD_HINTS_ENABLED] = settings.overloadHintsEnabled
            prefs[Keys.DEFAULT_BAR_WEIGHT_KG] = settings.defaultBarWeightKg
            prefs[Keys.PLATE_INVENTORY_KG] = json.encodeToString(settings.plateInventoryKg)
            prefs[Keys.PLATE_INVENTORY_LB] = json.encodeToString(settings.plateInventoryLb)
        }
    }

    val timerFlow: Flow<PersistedTimerPrefs> = context.gymLedgerDataStore.data.map { prefs ->
        PersistedTimerPrefs(
            endEpochMs = prefs[Keys.TIMER_END_EPOCH_MS],
            pausedRemainingMs = prefs[Keys.TIMER_PAUSED_REM_MS],
            totalDurationSec = prefs[Keys.TIMER_TOTAL_SEC] ?: 90,
            exerciseName = prefs[Keys.TIMER_EXERCISE_NAME] ?: ""
        )
    }

    suspend fun getTimer(): PersistedTimerPrefs = timerFlow.first()

    suspend fun saveTimer(timer: PersistedTimerPrefs) {
        context.gymLedgerDataStore.edit { prefs ->
            if (timer.endEpochMs != null) prefs[Keys.TIMER_END_EPOCH_MS] = timer.endEpochMs
            else prefs.remove(Keys.TIMER_END_EPOCH_MS)

            if (timer.pausedRemainingMs != null) prefs[Keys.TIMER_PAUSED_REM_MS] = timer.pausedRemainingMs
            else prefs.remove(Keys.TIMER_PAUSED_REM_MS)

            prefs[Keys.TIMER_TOTAL_SEC] = timer.totalDurationSec
            prefs[Keys.TIMER_EXERCISE_NAME] = timer.exerciseName
        }
    }

    val scheduleOverrideFlow: Flow<ScheduleOverridePrefs> = context.gymLedgerDataStore.data.map { prefs ->
        ScheduleOverridePrefs(
            dismissedMissedEpochDay = prefs[Keys.DISMISSED_MISSED_EPOCH_DAY],
            shiftDays = prefs[Keys.SHIFT_DAYS] ?: 0,
            shiftExpiresEpochDay = prefs[Keys.SHIFT_EXPIRES_EPOCH_DAY]
        )
    }

    suspend fun setDismissedMissedDay(epochDay: Long) {
        context.gymLedgerDataStore.edit { it[Keys.DISMISSED_MISSED_EPOCH_DAY] = epochDay }
    }

    suspend fun setWeekShift(shiftDays: Int, expiresEpochDay: Long) {
        context.gymLedgerDataStore.edit {
            it[Keys.SHIFT_DAYS] = shiftDays
            it[Keys.SHIFT_EXPIRES_EPOCH_DAY] = expiresEpochDay
        }
    }

    suspend fun clearWeekShift() {
        context.gymLedgerDataStore.edit {
            it.remove(Keys.SHIFT_DAYS)
            it.remove(Keys.SHIFT_EXPIRES_EPOCH_DAY)
        }
    }

    suspend fun getSeedVersion(): Int = context.gymLedgerDataStore.data.first()[Keys.SEED_VERSION] ?: 0

    suspend fun setSeedVersion(version: Int) {
        context.gymLedgerDataStore.edit { it[Keys.SEED_VERSION] = version }
    }

    val entitlementTierFlow: Flow<EntitlementTier> = context.gymLedgerDataStore.data.map { prefs ->
        prefs[Keys.ENTITLEMENT_TIER]?.let {
            runCatching { EntitlementTier.valueOf(it) }.getOrNull()
        } ?: EntitlementTier.FREE
    }

    suspend fun getEntitlementTier(): EntitlementTier = entitlementTierFlow.first()

    suspend fun setEntitlement(tier: EntitlementTier, sku: String?, verifiedAtMs: Long) {
        context.gymLedgerDataStore.edit {
            it[Keys.ENTITLEMENT_TIER] = tier.name
            it[Keys.ENTITLEMENT_VERIFIED_AT] = verifiedAtMs
            if (sku != null) it[Keys.ENTITLEMENT_SKU] = sku else it.remove(Keys.ENTITLEMENT_SKU)
        }
    }

    val lastBackupAtFlow: Flow<Long?> = context.gymLedgerDataStore.data.map { it[Keys.LAST_BACKUP_AT] }

    suspend fun setLastBackupAt(epochMs: Long) {
        context.gymLedgerDataStore.edit { it[Keys.LAST_BACKUP_AT] = epochMs }
    }

    val exerciseLibraryStateRawFlow: Flow<String?> =
        context.gymLedgerDataStore.data.map { it[Keys.EXERCISE_LIBRARY_STATE_JSON] }

    suspend fun getExerciseLibraryState(): ExerciseLibraryState {
        val raw = context.gymLedgerDataStore.data.first()[Keys.EXERCISE_LIBRARY_STATE_JSON]
            ?: return ExerciseLibraryState()
        return runCatching { json.decodeFromString<ExerciseLibraryState>(raw) }
            .getOrDefault(ExerciseLibraryState())
    }

    suspend fun saveExerciseLibraryState(state: ExerciseLibraryState) {
        context.gymLedgerDataStore.edit {
            it[Keys.EXERCISE_LIBRARY_STATE_JSON] = json.encodeToString(state)
        }
    }

    suspend fun clearAll() {
        context.gymLedgerDataStore.edit { it.clear() }
    }
}
