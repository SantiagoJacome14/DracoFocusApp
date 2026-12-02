package co.edu.unab.dracofocusapp.core.di

import android.content.Context
import androidx.room.Room
import co.edu.unab.dracofocusapp.auth.TokenManager
import co.edu.unab.dracofocusapp.data.local.DracoDatabase
import co.edu.unab.dracofocusapp.data.local.datastore.AvancesCacheDataStore
import co.edu.unab.dracofocusapp.data.local.datastore.PomodoroDataStore
import co.edu.unab.dracofocusapp.data.remote.ApiService
import co.edu.unab.dracofocusapp.data.remote.RetrofitInstance
import co.edu.unab.dracofocusapp.data.repo.LessonProgressRepository
import co.edu.unab.dracofocusapp.data.repo.LessonRepository
import co.edu.unab.dracofocusapp.domain.rewards.RewardManager
import co.edu.unab.dracofocusapp.domain.util.Clock
import co.edu.unab.dracofocusapp.domain.util.SystemClock

/**
 * Contenedor centralizado de dependencias de la app.
 * Permite inicializar de forma ordenada los módulos de datos, red y dominio,
 * y facilita reemplazar implementaciones en pruebas sin acoplarse al Application.
 */
class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext

    val clock: Clock = SystemClock()

    val pomodoroDataStore: PomodoroDataStore by lazy {
        PomodoroDataStore(appContext)
    }

    val avancesCacheDataStore: AvancesCacheDataStore by lazy {
        AvancesCacheDataStore(appContext)
    }

    val database: DracoDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            DracoDatabase::class.java,
            "draco_focus.db",
        )
            .addMigrations(DracoDatabase.MIGRATION_5_6)
            // Red de seguridad SOLO para saltos de versión sin migración registrada.
            .fallbackToDestructiveMigration()
            .build()
    }

    val tokenManager: TokenManager by lazy {
        TokenManager(appContext)
    }

    val apiService: ApiService by lazy {
        RetrofitInstance.getApiService(tokenManager)
    }

    val lessonRepository: LessonRepository by lazy {
        LessonRepository(database, apiService)
    }

    val lessonProgressRepository: LessonProgressRepository by lazy {
        LessonProgressRepository(database, apiService, lessonRepository)
    }

    val rewardManager: RewardManager by lazy {
        RewardManager(lessonProgressRepository)
    }
}
