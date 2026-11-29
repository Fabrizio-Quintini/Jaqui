package com.example.jaqui.model

/**
 * Vocabulario incluido en la aplicación.
 *
 * Antes estas palabras vivían en `contenido-service` y se descargaban por HTTP.
 * Ahora son la fuente principal de las tarjetas: la app funciona sin servidores
 * propios y sin internet. Se guarda una copia en DataStore al abrir tarjetas.
 */
object VocabularioTransporte {

    val palabras = listOf(
        Palabra("🚗", "Araba", "Auto"),
        Palabra("🚌", "Otobüs", "Autobús"),
        Palabra("🚆", "Tren", "Tren"),
        Palabra("✈️", "Uçak", "Avión"),
        Palabra("🚲", "Bisiklet", "Bicicleta"),
        Palabra("🚢", "Gemi", "Barco"),
        Palabra("🚕", "Taksi", "Taxi"),
        Palabra("📚", "Kitap", "Libro"),
        Palabra("🍎", "Elma", "Manzana"),
        Palabra("💧", "Su", "Agua"),
        Palabra("🐱", "Kedi", "Gato"),
        Palabra("🐶", "Köpek", "Perro"),
        Palabra("👩", "Anne", "Madre"),
        Palabra("👨", "Baba", "Padre"),
        Palabra("🏠", "Ev", "Casa"),
        Palabra("☀️", "Güneş", "Sol")
    )

    fun buscar(turco: String): Palabra? =
        palabras.firstOrNull { it.turco.equals(turco, ignoreCase = true) }
}
