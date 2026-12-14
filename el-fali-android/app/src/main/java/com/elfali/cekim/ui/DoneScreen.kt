package com.elfali.cekim.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.elfali.cekim.flow.SessionViewModel
import com.elfali.cekim.flow.StepStatus

@Composable
fun DoneScreen(vm: SessionViewModel, launch: (Intent) -> Unit) {
    val dir = vm.sessionDir ?: return
    var sharing by remember { mutableStateOf(false) }
    BackHandler { vm.leaveSession() }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Çekim tamam", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Kahve)
        Text(
            "Şimdi paketi bana gönderin: \"Gönder\"e basıp sohbete yükleyebileceğiniz bir yer seçin " +
                "(ya da telefona kaydedip oradan yükleyin). Okumayı bu fotoğraflar ve ölçümlerle yapacağım.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Button(onClick = { sharing = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Gönder / kaydet") }

        Spacer(Modifier.height(6.dp))
        Text("Adımlar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        vm.plan.forEach { step ->
            val r = vm.results[step.id]
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                val (mark, color) = when (r?.status) {
                    StepStatus.DONE -> "✓" to Yesil
                    StepStatus.SKIPPED -> "–" to KahveAcik
                    null -> "…" to KahveAcik
                }
                Text(mark, color = color, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 10.dp))
                Column(Modifier.weight(1f)) {
                    Text(step.title, style = MaterialTheme.typography.bodyMedium)
                    val shots = r?.capture?.shots?.size ?: 0
                    Text(
                        if (r?.status == StepStatus.DONE) "$shots kare" else "atlandı",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = { vm.redo(step.id) }) { Text(if (r?.status == StepStatus.DONE) "Yeniden" else "Çek") }
            }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(onClick = vm::leaveSession, modifier = Modifier.fillMaxWidth()) { Text("Ana sayfa") }
        Spacer(Modifier.height(12.dp))
    }
    if (sharing) ShareDialog(vm, dir, onDismiss = { sharing = false }, launch = launch)
}
