package de.drazil.foodio.data.remote

import de.drazil.foodio.data.model.MeasurementUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Produktdaten zu einem gescannten Strichcode (EAN/UPC), nachgeschlagen in der
 * freien Lebensmitteldatenbank Open Food Facts.
 */
data class ScannedProduct(
    val barcode: String,
    val name: String,
    val brand: String?,
    /** Gebindegröße, sofern aus dem Mengentext parsebar (z. B. „500 g"). */
    val quantity: Double?,
    val unit: MeasurementUnit?,
    /** Unveränderter Mengentext der Datenbank (z. B. „6 x 1,5 L"). */
    val rawQuantity: String? = null,
    val imageUrl: String? = null,
    /** Kommagetrennte Kategorien, Sprach-Präfixe („en:") bereits entfernt. */
    val categories: String? = null,
    /** Nutri-Score-Buchstabe in Großschreibung (A–E), falls bewertet. */
    val nutriScore: String? = null,
    val ingredients: String? = null,
    /** Siegel/Label wie „Bio, Fairtrade". */
    val labels: String? = null,
    val stores: String? = null,
    /** Produkttyp der Datenbank („food", „beauty", „petfood", „product"), falls geliefert. */
    val productType: String? = null,
) {
    /** Anzeigename für das Namensfeld: Produktname, ggf. mit Marke ergänzt. */
    val displayName: String
        get() = if (brand != null && !name.contains(brand, ignoreCase = true)) "$name ($brand)" else name

    /** Erster Laden aus der Kommaliste [stores] – wird als Shop übernommen. */
    val primaryStore: String?
        get() = stores?.split(',')?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }

    /**
     * Beste Vermutung, ob das Produkt Non-Food ist (z. B. Spülmittel, Kosmetik):
     * primär über den [productType] der Datenbank (alles außer „food"), sonst
     * über typische Non-Food-Schlagwörter in den [categories]. Nur eine
     * Heuristik – im Bearbeiten-Panel lässt sich die Einordnung korrigieren.
     */
    val isLikelyNonFood: Boolean
        get() {
            productType?.let { return it != "food" }
            val cats = categories?.lowercase() ?: return false
            return NON_FOOD_CATEGORY_KEYWORDS.any { it in cats }
        }

    companion object {
        /** Schlagwörter (de/en), die in OFF-Kategorien auf Non-Food hindeuten. */
        private val NON_FOOD_CATEGORY_KEYWORDS = listOf(
            "non-food", "non food",
            "hygiene", "kosmetik", "cosmetic", "körperpflege", "personal care",
            "reinigung", "cleaning", "putzmittel", "waschmittel", "detergent",
            "drogerie", "haushalt", "household",
            "tiernahrung", "tierfutter", "pet food", "petfood",
        )
    }
}

/**
 * Dünner Client für die Open-Food-Facts-API (offen, kein API-Key). Schlägt
 * Produkte per Strichcode nach. Gibt `null` zurück, wenn der Code unbekannt
 * ist; wirft bei Netz-/Parse-Fehlern eine [Exception], die die UI-Schicht in
 * eine Fehlermeldung übersetzt.
 */
class OpenFoodFactsApi(
    private val client: OkHttpClient = Http.client,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {

    suspend fun lookup(barcode: String): ScannedProduct? = withContext(Dispatchers.IO) {
        val code = barcode.trim()
        if (code.isEmpty() || !code.all(Char::isDigit)) return@withContext null
        val url = "$BASE_URL/api/v2/product/$code.json" +
            "?fields=product_name,product_name_de,brands,quantity,image_front_url," +
            "categories,nutriscore_grade,ingredients_text,ingredients_text_de,labels,stores," +
            "product_type&lc=de"
        val body = client.newCall(request(url)).execute().use { resp ->
            // Unbekannter Barcode: die API antwortet mit 404 (plus status=0 im Body).
            if (resp.code == 404) return@withContext null
            if (!resp.isSuccessful) error("HTTP ${resp.code} für $url")
            resp.body?.string() ?: error("Leere Antwort für $url")
        }
        val root = json.parseToJsonElement(body).jsonObject
        if (root["status"]?.jsonPrimitive?.content == "0") return@withContext null
        val product = root["product"]?.jsonObject ?: return@withContext null
        val name = product.str("product_name_de") ?: product.str("product_name") ?: return@withContext null
        // "brands" ist eine Kommaliste; die erste Marke reicht für die Anzeige.
        val brand = product.str("brands")?.substringBefore(',')?.trim()?.takeIf { it.isNotEmpty() }
        val rawQuantity = product.str("quantity")
        val (qty, unit) = parseQuantity(rawQuantity)
        ScannedProduct(
            barcode = code,
            name = name,
            brand = brand,
            quantity = qty,
            unit = unit,
            rawQuantity = rawQuantity,
            imageUrl = product.str("image_front_url"),
            categories = product.str("categories")?.stripLanguagePrefixes(),
            nutriScore = product.str("nutriscore_grade")
                ?.takeIf { it.length == 1 && it.first() in 'a'..'e' }?.uppercase(),
            ingredients = product.str("ingredients_text_de") ?: product.str("ingredients_text"),
            labels = product.str("labels")?.stripLanguagePrefixes(),
            stores = product.str("stores"),
            productType = product.str("product_type")?.lowercase(),
        )
    }

    /** Entfernt Sprach-Präfixe („en:Getränke") aus Kommalisten der Datenbank. */
    private fun String.stripLanguagePrefixes(): String =
        split(',').joinToString(", ") { it.trim().substringAfter(':') }

    private fun kotlinx.serialization.json.JsonObject.str(key: String): String? =
        this[key]?.jsonPrimitive?.content?.trim()?.takeIf { it.isNotEmpty() }

    private fun request(url: String): Request =
        Request.Builder()
            .url(url)
            .header("User-Agent", Http.USER_AGENT)
            .header("Accept", "application/json")
            .build()

    companion object {
        private const val BASE_URL = "https://world.openfoodfacts.org"

        /** Mengentext wie „500 g", „0,75 l" oder „6 x 1,5 L" (Zahl × Gebinde). */
        private val QUANTITY_REGEX =
            Regex("""(?:(\d+)\s*[x×]\s*)?(\d+(?:[.,]\d+)?)\s*([a-zA-Z]+)""")

        /**
         * Zerlegt den freien Mengentext von Open Food Facts in Menge + Einheit.
         * Nicht parsebare Texte ergeben (null, null) – das Formular behält dann
         * seine bisherigen Werte.
         */
        fun parseQuantity(raw: String?): Pair<Double?, MeasurementUnit?> {
            val match = raw?.let { QUANTITY_REGEX.find(it) } ?: return null to null
            val (multiplier, number, unitToken) = match.destructured
            val unit = GermanUnits.parse(unitToken) ?: return null to null
            val amount = number.replace(',', '.').toDoubleOrNull() ?: return null to null
            val factor = multiplier.toIntOrNull() ?: 1
            return (amount * factor) to unit
        }
    }
}
