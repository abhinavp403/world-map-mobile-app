package dev.abhinav.worldmap

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import dev.abhinav.worldmap.data.SettingsRepository
import java.io.File
import kotlinx.coroutines.CoroutineScope

/** The real repository on a real file. Opening the same file twice needs a different [scope]. */
fun testSettings(file: File, scope: CoroutineScope): SettingsRepository =
    SettingsRepository(PreferenceDataStoreFactory.create(scope = scope) { file })
