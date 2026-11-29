
package com.example.jaqui.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import com.example.jaqui.model.Palabra
import org.json.JSONArray
import org.json.JSONObject

data class Usuario(
    val nombre: String,
    val password: String
)

data class SesionUsuario(
    val nombre: String,
    val correo: String
)

private val Context.dataStore by preferencesDataStore(
    name = "jaqui_preferencias"
)

class JaquiDataStore(private val context: Context) {

    companion object {
        private val INDICE_TARJETA =
            intPreferencesKey("indice_tarjeta")
        private val USUARIOS =
            stringPreferencesKey("usuarios")
        private val PALABRAS =
            stringPreferencesKey("palabras_cache")
        private val SESION_NOMBRE =
            stringPreferencesKey("sesion_nombre")
        private val SESION_CORREO =
            stringPreferencesKey("sesion_correo")
    }

    val indiceTarjeta: Flow<Int> =
        context.dataStore.data.map { preferencias ->
            preferencias[INDICE_TARJETA] ?: 0
        }

    val sesion: Flow<SesionUsuario?> =
        context.dataStore.data.map { preferencias ->
            val nombre = preferencias[SESION_NOMBRE]
            val correo = preferencias[SESION_CORREO]
            if (nombre.isNullOrBlank() || correo.isNullOrBlank()) null
            else SesionUsuario(nombre = nombre, correo = correo)
        }

    suspend fun guardarIndiceTarjeta(indice: Int) {
        context.dataStore.edit { preferencias ->
            preferencias[INDICE_TARJETA] = indice
        }
    }

    suspend fun obtenerUsuarios(): Map<String, Usuario> {
        val json = context.dataStore.data.first()[USUARIOS]
        return parsearUsuarios(json)
    }

    suspend fun usuarioExiste(correo: String): Boolean {
        return obtenerUsuarios().containsKey(correo)
    }

    suspend fun guardarUsuario(
        nombre: String,
        correo: String,
        password: String
    ) {
        context.dataStore.edit { preferencias ->
            val usuarios = parsearUsuarios(preferencias[USUARIOS]).toMutableMap()
            usuarios[correo] = Usuario(nombre = nombre, password = password)
            preferencias[USUARIOS] = serializarUsuarios(usuarios)
        }
    }

    suspend fun verificarCredenciales(
        correo: String,
        password: String
    ): Boolean {
        val usuario = obtenerUsuarios()[correo]
        return usuario != null && usuario.password == password
    }

    suspend fun obtenerNombreUsuario(correo: String): String? {
        return obtenerUsuarios()[correo]?.nombre
    }

    suspend fun guardarSesion(nombre: String, correo: String) {
        context.dataStore.edit { preferencias ->
            preferencias[SESION_NOMBRE] = nombre
            preferencias[SESION_CORREO] = correo
        }
    }

    suspend fun cerrarSesion() {
        context.dataStore.edit { preferencias ->
            preferencias.remove(SESION_NOMBRE)
            preferencias.remove(SESION_CORREO)
        }
    }

    suspend fun guardarPalabras(palabras: List<Palabra>) {
        context.dataStore.edit { preferencias ->
            preferencias[PALABRAS] = serializarPalabras(palabras)
        }
    }

    suspend fun obtenerPalabrasCache(): List<Palabra> {
        val json = context.dataStore.data.first()[PALABRAS]
        return parsearPalabras(json)
    }

    private fun parsearPalabras(json: String?): List<Palabra> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arreglo = JSONArray(json)
            (0 until arreglo.length()).map { i ->
                val objeto = arreglo.getJSONObject(i)
                Palabra(
                    imagen = objeto.optString("imagen"),
                    turco = objeto.optString("turco"),
                    espanol = objeto.optString("espanol")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun serializarPalabras(palabras: List<Palabra>): String {
        val arreglo = JSONArray()
        palabras.forEach { palabra ->
            arreglo.put(
                JSONObject().apply {
                    put("imagen", palabra.imagen)
                    put("turco", palabra.turco)
                    put("espanol", palabra.espanol)
                }
            )
        }
        return arreglo.toString()
    }

    private fun parsearUsuarios(json: String?): Map<String, Usuario> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val objeto = JSONObject(json)
            val usuarios = mutableMapOf<String, Usuario>()
            val correos = objeto.keys()
            while (correos.hasNext()) {
                val correo = correos.next()
                val datos = objeto.getJSONObject(correo)
                usuarios[correo] = Usuario(
                    nombre = datos.optString("nombre"),
                    password = datos.optString("password")
                )
            }
            usuarios
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun serializarUsuarios(usuarios: Map<String, Usuario>): String {
        val objeto = JSONObject()
        usuarios.forEach { (correo, usuario) ->
            objeto.put(
                correo,
                JSONObject().apply {
                    put("nombre", usuario.nombre)
                    put("password", usuario.password)
                }
            )
        }
        return objeto.toString()
    }
}
