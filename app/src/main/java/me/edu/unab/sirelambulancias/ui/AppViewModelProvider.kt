package me.edu.unab.sirelambulancias.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import me.edu.unab.sirelambulancias.CrueApp
import me.edu.unab.sirelambulancias.ui.buzon.BuzonViewModel
import me.edu.unab.sirelambulancias.ui.traslado.TrasladoViewModel

object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { BuzonViewModel(crueApp().container.repository) }
        initializer {
            TrasladoViewModel(
                savedStateHandle = createSavedStateHandle(),
                repository = crueApp().container.repository,
                locationClient = crueApp().container.locationClient,
            )
        }
    }
}

private fun CreationExtras.crueApp(): CrueApp =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as CrueApp
