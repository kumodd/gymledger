package com.gymledger.app

import android.app.Application
import com.gymledger.app.data.billing.EntitlementProvider
import com.gymledger.app.data.billing.LocalPlayBillingEntitlementProvider
import com.gymledger.app.data.db.DatabaseSeeder
import com.gymledger.app.data.db.GymLedgerDatabase
import com.gymledger.app.data.prefs.SettingsDataStore
import com.gymledger.app.data.repo.AnalyticsRepository
import com.gymledger.app.data.repo.BackupRepository
import com.gymledger.app.data.repo.BodyTrackingRepository
import com.gymledger.app.data.repo.ExerciseRepository
import com.gymledger.app.data.repo.PlanRepository
import com.gymledger.app.data.repo.SessionRepository
import com.gymledger.app.service.RestTimerController
import com.gymledger.app.service.RestTimerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GymLedgerApp : Application() {
    lateinit var database: GymLedgerDatabase
        private set
    lateinit var settingsDataStore: SettingsDataStore
        private set
    lateinit var entitlementProvider: EntitlementProvider
        private set
    lateinit var exerciseRepository: ExerciseRepository
        private set
    lateinit var planRepository: PlanRepository
        private set
    lateinit var sessionRepository: SessionRepository
        private set
    lateinit var analyticsRepository: AnalyticsRepository
        private set
    lateinit var bodyTrackingRepository: BodyTrackingRepository
        private set
    lateinit var backupRepository: BackupRepository
        private set
    lateinit var restTimerController: RestTimerController
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _isSeedReady = MutableStateFlow(false)
    val isSeedReady: StateFlow<Boolean> = _isSeedReady.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        RestTimerService.ensureChannels(this)

        database = GymLedgerDatabase.create(this)
        settingsDataStore = SettingsDataStore(this)
        entitlementProvider = LocalPlayBillingEntitlementProvider(this, settingsDataStore)
        exerciseRepository = ExerciseRepository(database)
        planRepository = PlanRepository(database, entitlementProvider)
        sessionRepository = SessionRepository(database, settingsDataStore, exerciseRepository)
        analyticsRepository = AnalyticsRepository(database)
        bodyTrackingRepository = BodyTrackingRepository(database)
        backupRepository = BackupRepository(
            context = this,
            db = database,
            settingsDataStore = settingsDataStore,
            exerciseRepository = exerciseRepository,
            planRepository = planRepository,
            sessionRepository = sessionRepository,
            bodyTrackingRepository = bodyTrackingRepository
        )
        restTimerController = RestTimerController(this, settingsDataStore)

        appScope.launch {
            if (settingsDataStore.getSeedVersion() < DatabaseSeeder.CURRENT_SEED_VERSION ||
                database.exerciseDao().getAllExercises().isEmpty()
            ) {
                DatabaseSeeder.seedIfNeeded(this@GymLedgerApp, database)
                settingsDataStore.setSeedVersion(DatabaseSeeder.CURRENT_SEED_VERSION)
            }
            _isSeedReady.value = true
        }
    }
}
