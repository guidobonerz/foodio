package de.drazil.foodio.data.model

import io.objectbox.annotation.Backlink
import io.objectbox.annotation.Entity
import io.objectbox.annotation.Id
import io.objectbox.relation.ToMany

/**
 * Ein Rezept mit Titel, Zubereitungsschritten und einer Liste von Zutaten
 * ([RecipeIngredient]). Die Zutaten hängen über eine Rückrelation an diesem
 * Rezept (siehe docs/modules.md). Optional kann später ein Bild ergänzt werden
 * – dafür ist [imagePath] vorgesehen (nur Pfad, siehe docs/images.md).
 */
@Entity
data class Recipe(
    @Id var id: Long = 0,
    var title: String = "",
    var steps: String = "",
    /** Anzahl Portionen, auf die sich die Mengen der Zutaten beziehen. */
    var servings: Int = 4,
    /** Optionale Zusatzangaben (z. B. aus importierten Rezepten). */
    var difficulty: String? = null,
    var prepTime: String? = null,
    /** Nährwerte als Freitext (z. B. „Kalorien: 250 kcal · Fett: 10 g"). */
    var nutrition: String? = null,
    var imagePath: String? = null,
    /** Original-Link, falls das Rezept aus einem Portal übernommen wurde. */
    var sourceUrl: String? = null,
    /**
     * Eigene Bewertung (1–5 Sterne, 0 = unbewertet). Bewusst **nicht** aus
     * Portal-Bewertungen übernommen – sie wird nur lokal vom Nutzer vergeben.
     */
    var rating: Int = 0,
    var createdAt: Long = System.currentTimeMillis()
) {
    /** Zutaten dieses Rezepts (Rückrelation zu [RecipeIngredient.recipe]). */
    @Backlink(to = "recipe")
    lateinit var ingredients: ToMany<RecipeIngredient>

    /** Etappen dieses Rezepts (Rückrelation zu [RecipeStage.recipe]). */
    @Backlink(to = "recipe")
    lateinit var stages: ToMany<RecipeStage>
}
