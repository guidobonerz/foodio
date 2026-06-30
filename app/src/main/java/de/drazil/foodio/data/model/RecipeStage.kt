package de.drazil.foodio.data.model

import io.objectbox.annotation.Backlink
import io.objectbox.annotation.Entity
import io.objectbox.annotation.Id
import io.objectbox.relation.ToMany
import io.objectbox.relation.ToOne

/**
 * Eine **Etappe** eines [Recipe] – z. B. beim Brotbacken „Sauerteig ansetzen",
 * „Hauptteig kneten", „Stückgare". Eine Etappe fasst eigene Zubereitungsschritte
 * ([steps]), eine optionale Warte-/Ruhezeit ([duration], z. B. „8–12 Stunden
 * gehen lassen") und **eigene Zutaten** ([ingredients]) zusammen.
 *
 * Hybrides Modell (siehe docs/modules.md): Ein Rezept kann zusätzlich zu den
 * Etappen weiterhin Zutaten direkt am Rezept führen. Die Reihenfolge der Etappen
 * steuert [position].
 */
@Entity
data class RecipeStage(
    @Id var id: Long = 0,
    var title: String = "",
    /** Zubereitungsschritte dieser Etappe (HTML wie [Recipe.steps]). */
    var steps: String = "",
    /** Optionale Warte-/Ruhezeit als Freitext (z. B. „über Nacht", „45 Min."). */
    var duration: String? = null,
    /** Reihenfolge innerhalb des Rezepts (0-basiert). */
    var position: Int = 0,
) {
    /** Zugehöriges Rezept. Von ObjectBox verwaltet. */
    lateinit var recipe: ToOne<Recipe>

    /** Zutaten dieser Etappe (Rückrelation zu [RecipeIngredient.stage]). */
    @Backlink(to = "stage")
    lateinit var ingredients: ToMany<RecipeIngredient>
}
