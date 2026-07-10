package de.drazil.foodio.data.prefs

import android.content.Context
import android.content.SharedPreferences
import de.drazil.foodio.data.remote.Difficulty
import de.drazil.foodio.data.remote.Diet
import de.drazil.foodio.data.remote.MaxTime
import de.drazil.foodio.data.remote.MinRating
import de.drazil.foodio.data.remote.Nutrition

/**
 * Persistiert die Filter-Auswahl des Kochportals (Quellenauswahl + Filter) über
 * App-Neustarts hinweg via [SharedPreferences].
 *
 * Bewusst **keine** ObjectBox-Nutzung: Es sind reine UI-Präferenzen, keine
 * Domänendaten – die DB bleibt laut docs/architecture.md dem Repository
 * vorbehalten. Enums werden über ihren `name` gespeichert und tolerant
 * zurückgelesen (fehlt/unbekannt → Default), damit spätere Enum-Änderungen keine
 * Migration erzwingen (vgl. das String-Prinzip bei `MeasurementUnit`).
 */
class PortalFilterStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /**
     * Gespeicherte Quellenauswahl oder `null`, falls noch nie etwas gespeichert
     * wurde – dann soll der Aufrufer die Standardauswahl (alle aktivierten
     * Quellen) verwenden. Die von [SharedPreferences] gelieferte Menge wird
     * kopiert (sie darf laut Android-Doku nicht verändert werden).
     */
    fun loadSelectedSources(): Set<String>? =
        if (prefs.contains(KEY_SOURCES)) prefs.getStringSet(KEY_SOURCES, emptySet()).orEmpty().toSet()
        else null

    fun loadDiet(): Diet = prefs.readEnum(KEY_DIET, Diet.ANY)
    fun loadMinRating(): MinRating = prefs.readEnum(KEY_RATING, MinRating.ANY)
    fun loadMaxTime(): MaxTime = prefs.readEnum(KEY_TIME, MaxTime.ANY)
    fun loadDifficulty(): Difficulty = prefs.readEnum(KEY_DIFFICULTY, Difficulty.ANY)
    fun loadNutrition(): Nutrition = prefs.readEnum(KEY_NUTRITION, Nutrition.ANY)

    /** Speichert die komplette Filter-Auswahl in einem Rutsch. */
    fun save(
        selectedSources: Set<String>,
        diet: Diet,
        minRating: MinRating,
        maxTime: MaxTime,
        difficulty: Difficulty,
        nutrition: Nutrition,
    ) {
        prefs.edit()
            .putStringSet(KEY_SOURCES, selectedSources)
            .putString(KEY_DIET, diet.name)
            .putString(KEY_RATING, minRating.name)
            .putString(KEY_TIME, maxTime.name)
            .putString(KEY_DIFFICULTY, difficulty.name)
            .putString(KEY_NUTRITION, nutrition.name)
            .apply()
    }

    private inline fun <reified E : Enum<E>> SharedPreferences.readEnum(key: String, default: E): E {
        val name = getString(key, null) ?: return default
        return runCatching { enumValueOf<E>(name) }.getOrDefault(default)
    }

    companion object {
        private const val PREFS = "portal_filters"
        private const val KEY_SOURCES = "selected_sources"
        private const val KEY_DIET = "diet"
        private const val KEY_RATING = "min_rating"
        private const val KEY_TIME = "max_time"
        private const val KEY_DIFFICULTY = "difficulty"
        private const val KEY_NUTRITION = "nutrition"
    }
}
