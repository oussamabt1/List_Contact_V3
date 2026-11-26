package com.example.contacts

/** Modèle de données : l'affichage dépend uniquement de cet objet (immuable). */
data class Contact(
    val id: Int,
    val nom: String,
    val prenom: String,
    val telephone: String,
    val email: String = "",
    /** Chemin d'un fichier image interne à l'application (null = pas de photo). */
    val photoPath: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
) {
    val hasCoordinates: Boolean get() = latitude != null && longitude != null
    val displayName: String get() = "$prenom $nom".trim()
}
