package de.drazil.foodio.ui.settings

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import de.drazil.foodio.R
import de.drazil.foodio.ui.theme.Dimens

/**
 * Wählbare App-Sprachen. [SYSTEM] folgt der Gerätesprache – das ist der
 * Standard, solange nichts gewählt wurde (leere per-App-Locale-Liste). Eine
 * explizite Wahl setzt die per-App-Sprache über den [LocaleManager]; das
 * System persistiert sie selbst und stellt sie beim nächsten Start wieder her.
 */
enum class AppLanguage(val tag: String?, @param:StringRes val labelRes: Int) {
    SYSTEM(null, R.string.language_system),
    GERMAN("de", R.string.language_german),
    ENGLISH("en", R.string.language_english);

    companion object {
        /** Aktuell gesetzte per-App-Sprache; leere Liste bedeutet [SYSTEM]. */
        fun current(context: Context): AppLanguage {
            val locales = localeManager(context).applicationLocales
            if (locales.isEmpty) return SYSTEM
            val language = locales.get(0).language
            return entries.firstOrNull { it.tag == language } ?: SYSTEM
        }

        /** Setzt die per-App-Sprache; die Activity wird dabei neu erstellt. */
        fun apply(context: Context, language: AppLanguage) {
            localeManager(context).applicationLocales = language.tag
                ?.let(LocaleList::forLanguageTags)
                ?: LocaleList.getEmptyLocaleList()
        }

        private fun localeManager(context: Context): LocaleManager =
            context.getSystemService(LocaleManager::class.java)
    }
}

/**
 * Sprach-Auswahl als Dialog – geöffnet über den Eintrag „Sprache" im
 * Überlaufmenü (siehe SettingsMenuAction). Antippen einer Sprache übernimmt
 * sie sofort und schließt den Dialog.
 */
@Composable
fun LanguageDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val current = remember { AppLanguage.current(context) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.language_dialog_title)) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
        text = {
            Column(Modifier.fillMaxWidth()) {
                AppLanguage.entries.forEach { language ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = language == current,
                                role = Role.RadioButton,
                                onClick = {
                                    AppLanguage.apply(context, language)
                                    onDismiss()
                                },
                            )
                            .padding(vertical = Dimens.SmallGap),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = language == current, onClick = null)
                        Text(
                            text = stringResource(language.labelRes),
                            modifier = Modifier.padding(start = Dimens.SmallGap),
                        )
                    }
                }
            }
        },
    )
}
