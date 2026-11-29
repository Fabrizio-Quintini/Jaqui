
package com.example.jaqui.viewmodel

import android.app.Application
import androidx.core.util.PatternsCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.jaqui.data.local.JaquiDataStore
import com.example.jaqui.model.LoginErrores
import com.example.jaqui.model.LoginUiState
import com.example.jaqui.repository.AuthRepository
import com.example.jaqui.repository.AuthRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LoginViewModel @JvmOverloads constructor(
    application: Application,
    private val repositorio: AuthRepository = AuthRepositoryImpl(
        JaquiDataStore(application)
    )
) : AndroidViewModel(application) {

    private val _estado = MutableStateFlow(LoginUiState())
    val estado: StateFlow<LoginUiState> = _estado.asStateFlow()

    fun onCorreoChange(correo: String) {
        _estado.value = _estado.value.copy(
            correo = correo,
            errores = _estado.value.errores.copy(
                correo = null,
                general = null
            )
        )
    }

    fun onPasswordChange(password: String) {
        _estado.value = _estado.value.copy(
            password = password,
            errores = _estado.value.errores.copy(
                password = null,
                general = null
            )
        )
    }

    fun iniciarSesion(onExitoso: () -> Unit) {
        if (!validarFormulario()) return

        val correo = _estado.value.correo.trim().lowercase()
        val password = _estado.value.password

        viewModelScope.launch {
            repositorio.verificarCredenciales(correo, password)
                .onSuccess {
                    _estado.value = _estado.value.copy(
                        errores = LoginErrores()
                    )
                    onExitoso()
                }
                .onFailure { error ->
                    _estado.value = _estado.value.copy(
                        errores = _estado.value.errores.copy(
                            general = error.message
                                ?: "No se pudo iniciar sesión."
                        )
                    )
                }
        }
    }

    private fun validarFormulario(): Boolean {
        val actual = _estado.value

        var errorCorreo: String? = null
        var errorPassword: String? = null

        if (actual.correo.isBlank()) {
            errorCorreo = "El correo es obligatorio"
        } else if (
            !PatternsCompat.EMAIL_ADDRESS.matcher(
                actual.correo.trim()
            ).matches()
        ) {
            errorCorreo = "Correo inválido"
        }

        if (actual.password.isBlank()) {
            errorPassword = "La contraseña es obligatoria"
        }

        _estado.value = actual.copy(
            errores = LoginErrores(
                correo = errorCorreo,
                password = errorPassword
            )
        )

        return errorCorreo == null && errorPassword == null
    }
}
