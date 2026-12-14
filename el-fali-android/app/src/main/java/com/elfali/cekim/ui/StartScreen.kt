package com.elfali.cekim.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.elfali.cekim.flow.UserAnswers
import com.elfali.cekim.quality.Hand

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChoiceRow(options: List<Pair<String, T>>, selected: T?, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (label, value) ->
            FilterChip(selected = selected == value, onClick = { onSelect(value) }, label = { Text(label) })
        }
    }
}

@Composable
private fun Question(title: String, hint: String? = null, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold)
        if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

@Composable
fun StartScreen(onStart: (UserAnswers) -> Unit, onBack: () -> Unit) {
    var dominant by remember { mutableStateOf<Hand?>(null) }
    var age by remember { mutableStateOf("") }
    var firmness by remember { mutableStateOf<String?>(null) }
    var warmth by remember { mutableStateOf<String?>(null) }
    var moisture by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Başlamadan önce", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Kahve)

        Question("Hangi elinizi kullanıyorsunuz?", "Yazı yazdığınız el. Çekim bu elden başlar.") {
            ChoiceRow(listOf("Sağ" to Hand.RIGHT, "Sol" to Hand.LEFT), dominant) { dominant = it }
        }
        Question("Yaşınız", "İsteğe bağlı. Çizgilerdeki zaman ölçeği için kullanılır.") {
            OutlinedTextField(
                value = age,
                onValueChange = { v -> age = v.filter { it.isDigit() }.take(3) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Question("Avucunuz ne kadar sert?", "Öbür elinizin başparmağıyla avucunuzun ortasına bastırın.") {
            ChoiceRow(listOf("Sert" to "sert", "Orta" to "orta", "Yumuşak" to "yumusak", "Bilmiyorum" to "bilinmiyor"), firmness) { firmness = it }
        }
        Question("Elleriniz genelde", "Fotoğraftan anlaşılmayan şeyler.") {
            ChoiceRow(listOf("Sıcak" to "sicak", "Ilık" to "ilik", "Soğuk" to "soguk"), warmth) { warmth = it }
            ChoiceRow(listOf("Kuru" to "kuru", "Normal" to "normal", "Nemli" to "nemli"), moisture) { moisture = it }
        }
        Question("Not", "İsteğe bağlı: yara izi, nasır, ameliyat gibi çizgi sanılabilecek şeyler.") {
            OutlinedTextField(value = note, onValueChange = { note = it.take(300) }, modifier = Modifier.fillMaxWidth())
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Gizlilik", fontWeight = FontWeight.SemiBold)
                Text(
                    "El ve parmak fotoğrafları kişisel ve biyometrik veridir. Bu uygulama fotoğrafları yalnızca bu telefonda " +
                        "saklar ve hiçbir sunucuya göndermez. El tespiti de telefonun içinde yapılır. Fotoğraflar ancak siz " +
                        "\"Gönder\"e basıp bir uygulama seçtiğinizde paylaşılır. Çekimleri ana sayfadan istediğiniz an silebilirsiniz.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = consent, onCheckedChange = { consent = it })
                    Text("Okudum, ellerimin fotoğraflanmasını kabul ediyorum.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Button(
            onClick = {
                onStart(
                    UserAnswers(
                        dominant = dominant!!,
                        age = age.toIntOrNull(),
                        firmness = firmness,
                        warmth = warmth,
                        moisture = moisture,
                        note = note.trim().ifEmpty { null },
                    ),
                )
            },
            enabled = consent && dominant != null,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("Çekime başla") }
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Geri") }
        Spacer(Modifier.height(16.dp))
    }
}
