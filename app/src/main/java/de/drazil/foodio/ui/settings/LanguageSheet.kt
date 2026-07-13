package de.drazil.foodio.ui.settings

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
 * Sprach-Auswahl als Bottom-Sheet – geöffnet über den Eintrag „Sprache" im
 * Überlaufmenü (siehe SettingsMenuAction), gleicher Aufbau wie das
 * [SettingsSheet]. Antippen einer Sprache übernimmt sie sofort und schließt
 * das Sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val current = remember { AppLanguage.current(context) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(bottom = Dimens.SectionGap),
            verticalArrangement = Arrangement.spacedBy(Dimens.SmallGap),
        ) {
            Text(
                text = stringResource(R.string.language_dialog_title),
                style = MaterialTheme.typography.titleLarge,
            )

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

            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    }
}
