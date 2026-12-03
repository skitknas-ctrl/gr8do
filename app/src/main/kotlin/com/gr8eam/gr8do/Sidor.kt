package com.gr8eam.gr8do

import android.net.Uri

/**
 * Vilka adresser appen får visa. Appen är ett skal runt Gr8Do (https://gr8eam.com/gr8do/) och den gemensamma
 * gr8eam-inloggningen (https://gr8eam.com/auth/…). Allt annat – övriga gr8eam.com, användaradministrationen och
 * andra webbplatser – öppnas i telefonens webbläsare.
 */
object Sidor {
    const val START = "https://gr8eam.com/gr8do/"

    enum class Slag { I_APPEN, ANNAN_SIDA, UTANFOR, OKAND }

    private val VARDAR = setOf("gr8eam.com", "www.gr8eam.com")

    /** Mappar på gr8eam.com som visas i appen. */
    private val MAPPAR = setOf("gr8do", "auth")

    fun sort(uri: Uri): Slag {
        val scheme = uri.scheme?.lowercase() ?: return Slag.OKAND
        if (scheme != "https" && scheme != "http") {
            // mailto:, tel: och liknande lämnas till telefonen; javascript:, data:, file: m.m. laddas aldrig
            return if (scheme == "mailto" || scheme == "tel") Slag.UTANFOR else Slag.OKAND
        }
        val host = uri.host?.lowercase() ?: return Slag.OKAND
        if (host !in VARDAR) return Slag.UTANFOR
        if (scheme != "https") return Slag.ANNAN_SIDA
        val segments = uri.pathSegments
        if (segments.isEmpty()) return Slag.ANNAN_SIDA
        val first = segments[0].lowercase()
        if (first !in MAPPAR) return Slag.ANNAN_SIDA
        // användaradministrationen hör inte hemma i appen
        if (first == "auth" && segments.size > 1 && segments[1].lowercase() == "admin") return Slag.ANNAN_SIDA
        return Slag.I_APPEN
    }
}
