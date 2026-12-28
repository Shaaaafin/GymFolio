package com.shafin.gymfolio

import android.app.Application
import com.shafin.gymfolio.data.GymFolioRepository
import com.shafin.gymfolio.data.WorkoutNotificationManager
import com.shafin.gymfolio.data.assets.AssetCatalogLoader
import com.shafin.gymfolio.data.db.GymFolioDatabase
import com.shafin.gymfolio.data.prefs.PreferencesRepository

class GymFolioApplication : Application() {
    val database: GymFolioDatabase by lazy { GymFolioDatabase.getInstance(this) }
    val preferences: PreferencesRepository by lazy { PreferencesRepository(this) }
    val assetCatalog: AssetCatalogLoader by lazy { AssetCatalogLoader(this) }
    val repository: GymFolioRepository by lazy { GymFolioRepository(database, assetCatalog) }
    val workoutNotifications: WorkoutNotificationManager by lazy { WorkoutNotificationManager(this) }
}
