package com.example.jaqui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/**
 * Crea los ViewModels que necesitan [Application] de forma explícita.
 *
 * AndroidViewModelFactory busca por reflexión un constructor (Application).
 * TarjetasViewModel tiene un segundo parámetro opcional, por lo que Kotlin no
 * genera ese constructor y la factory por defecto falla. Esta factory evita
 * depender de la reflexión y funciona igual en debug y en release.
 */
class JaquiViewModelFactory(
    private val application: Application
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TarjetasViewModel::class.java)) {
            return TarjetasViewModel(application) as T
        }
        if (modelClass.isAssignableFrom(SessionViewModel::class.java)) {
            return SessionViewModel(application) as T
        }
        if (modelClass.isAssignableFrom(QuizViewModel::class.java)) {
            return QuizViewModel(application) as T
        }
        if (modelClass.isAssignableFrom(MemoriaViewModel::class.java)) {
            return MemoriaViewModel(application) as T
        }
        if (modelClass.isAssignableFrom(PronunciacionViewModel::class.java)) {
            return PronunciacionViewModel(application) as T
        }
        throw IllegalArgumentException("ViewModel no soportado: ${modelClass.name}")
    }
}
