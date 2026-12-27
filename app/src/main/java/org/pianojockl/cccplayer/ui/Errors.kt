package org.pianojockl.cccplayer.ui

fun Throwable.userMessage(prefix: String): String {
    val detail = message?.takeIf { it.isNotBlank() }
    return if (detail != null) "$prefix ($detail)." else "$prefix. Bitte Internetverbindung prüfen."
}
