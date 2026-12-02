package co.edu.unab.dracofocusapp

import android.app.Application
import co.edu.unab.dracofocusapp.auth.TokenManager
import co.edu.unab.dracofocusapp.core.di.AppContainer
import co.edu.unab.dracofocusapp.data.local.DracoDatabase
import co.edu.unab.dracofocusapp.data.local.datastore.AvancesCacheDataStore
import co.edu.unab.dracofocusapp.data.local.datastore.PomodoroDataStore
import co.edu.unab.dracofocusapp.data.remote.ApiService
import co.edu.unab.dracofocusapp.data.repo.LessonProgressRepository
import co.edu.unab.dracofocusapp.data.repo.LessonRepository
import co.edu.unab.dracofocusapp.domain.rewards.RewardManager
import co.edu.unab.dracofocusapp.domain.util.Clock
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * DracoFocusApplication: Punto de entrada de la app que expone el [AppContainer]
 * manteniendo compatibilidad con los accesos actuales.
 */
class DracoFocusApplication : Application() {

    /** XP acumulado durante la sesión (solo en esta instancia de proceso). Se reinicia al matar la app. */
    val sessionXpToday = MutableStateFlow(0)

    lateinit var container: AppContainer
        private set

    val database: DracoDatabase get() = container.database
    val lessonProgressRepository: LessonProgressRepository get() = container.lessonProgressRepository
    val lessonRepository: LessonRepository get() = container.lessonRepository
    val rewardManager: RewardManager get() = container.rewardManager
    val tokenManager: TokenManager get() = container.tokenManager
    val apiService: ApiService get() = container.apiService
    val pomodoroDataStore: PomodoroDataStore get() = container.pomodoroDataStore
    val avancesCacheDataStore: AvancesCacheDataStore get() = container.avancesCacheDataStore
    val clock: Clock get() = container.clock

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(applicationContext)
    }
}
