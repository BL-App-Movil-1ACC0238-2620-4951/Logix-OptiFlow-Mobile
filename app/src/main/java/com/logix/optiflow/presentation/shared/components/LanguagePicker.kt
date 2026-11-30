package com.logix.optiflow.presentation.shared.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.logix.optiflow.R
import com.logix.optiflow.i18n.AppText
import com.logix.optiflow.i18n.tr
import com.logix.optiflow.presentation.theme.DeepNavy
import com.logix.optiflow.presentation.theme.Electric
import com.logix.optiflow.presentation.theme.Slate500
import com.logix.optiflow.presentation.theme.White

/** Nombre del idioma elegido, para mostrarlo en el acceso y en Configuración. */
fun currentLanguageName(): String =
    if (AppText.languageTag == AppText.SPANISH) tr(R.string.spanishLatinAmerica) else tr(R.string.englishUnitedStates)

/** Diálogo para elegir inglés o español; al elegir otro idioma la app se reinicia con él. */
@Composable
fun LanguagePickerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val options = listOf(AppText.ENGLISH to tr(R.string.englishUnitedStates), AppText.SPANISH to tr(R.string.spanishLatinAmerica))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Txt(tr(R.string.language), 18, weight = FontWeight.Bold, color = DeepNavy) },
        text = {
            Column {
                options.forEach { (tag, name) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .tap { AppText.change(context, tag) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = tag == AppText.languageTag,
                            onClick = { AppText.change(context, tag) },
                            colors = RadioButtonDefaults.colors(selectedColor = Electric),
                        )
                        Txt(name, 15, color = DeepNavy)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Txt(tr(R.string.cancel), 14, color = Slate500) }
        },
        containerColor = White,
    )
}
