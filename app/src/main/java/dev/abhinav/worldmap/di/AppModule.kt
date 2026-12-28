package dev.abhinav.worldmap.di

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import dev.abhinav.worldmap.data.SettingsRepository
import dev.abhinav.worldmap.data.Speaker
import dev.abhinav.worldmap.data.WorldRepository
import dev.abhinav.worldmap.domain.QuizGenerator
import dev.abhinav.worldmap.ui.app.AppViewModel
import dev.abhinav.worldmap.ui.countries.CountriesViewModel
import dev.abhinav.worldmap.ui.map.MapViewModel
import dev.abhinav.worldmap.ui.quiz.QuizViewModel
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

val appModule = module {
    single {
        val assets = androidContext().assets
        WorldRepository(Dispatchers.IO) { name ->
            assets.open(name).bufferedReader().use { it.readText() }
        }
    }
    single { SettingsRepository(androidContext().settingsDataStore) }
    single { Speaker(androidContext()) }
    single<Random> { Random.Default }
    single { QuizGenerator(get()) }

    viewModel { AppViewModel(get()) }
    viewModel { MapViewModel(get(), get(), get(), get()) }
    viewModel { CountriesViewModel(get(), get(), get()) }
    viewModel { QuizViewModel(get(), get(), get(), get()) }
}
