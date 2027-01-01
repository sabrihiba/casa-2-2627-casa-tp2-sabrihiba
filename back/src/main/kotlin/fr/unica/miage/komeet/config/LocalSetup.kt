package fr.unica.miage.komeet.config

import kotlin.system.exitProcess

fun main() {
    try {
        val config = AppConfig.load(setup = true)
        println("Configuration locale prête.")
        println(if (config.geminiApiKey == null) "MEETME_GEMINI_ABSENT" else "MEETME_GEMINI_CONFIGURE")
    } catch (error: IllegalArgumentException) {
        System.err.println(error.message)
        exitProcess(1)
    }
}
