package com.elfali.cekim.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.elfali.cekim.data.SessionSummary
import com.elfali.cekim.flow.SessionViewModel

@Composable
fun HomeScreen(vm: SessionViewModel, launch: (Intent) -> Unit) {
    var sharing by remember { mutableStateOf<SessionSummary?>(null) }
    var deleting by remember { mutableStateOf<SessionSummary?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Spacer(Modifier.height(24.dp))
            Text("El Çekim", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Kahve)
            Spacer(Modifier.height(6.dp))
            Text(
                "El okuması için iki elinizi adım adım, doğru açı ve ışıkla çeker. Uygulama her adımda eli " +
                    "kontrol eder; el kadraja düzgün oturup sabit durunca fotoğrafı kendisi çeker.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = vm::openStart, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Yeni çekim başlat")
            }
            Spacer(Modifier.height(8.dp))
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(14.dp)) {
                    Text("İyi çekim için", fontWeight = FontWeight.SemiBold)
                    Text(
                        "• Gün ışığı alan bir pencerenin yanı en iyisi; doğrudan güneş olmasın.\n" +
                            "• Flaş kullanılmaz. Ellerinizi yıkayın, krem sürmeyin, yüzük ve saat çıkarın.\n" +
                            "• Telefonu tutan elinizle çekin; ses tuşu da deklanşör olarak çalışır.\n" +
                            "• Tüm çekim 5–10 dakika sürer. İsteğe bağlı adımları atlayabilirsiniz.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            if (vm.lastCrash != null) {
                Spacer(Modifier.height(8.dp))
                Card(colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFFFFE3DF))) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Uygulama geçen sefer beklenmedik şekilde kapandı.", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Hata kaydını bana gönderirseniz düzeltirim. Kayıtta fotoğraf yok; yalnızca telefon modeli ve hatanın yeri var.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { vm.crashReportIntent()?.let(launch) }) { Text("Hata kaydını gönder") }
                            TextButton(onClick = vm::clearCrash) { Text("Kapat") }
                        }
                    }
                }
            }
            if (vm.sessions.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text("Kayıtlı çekimler", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
        }
        items(vm.sessions, key = { it.id }) { s ->
            Card {
                Column(Modifier.padding(14.dp)) {
                    Text(s.label, fontWeight = FontWeight.SemiBold)
                    val hand = when (s.dominant) { "sag" -> "baskın el sağ"; "sol" -> "baskın el sol"; else -> "" }
                    Text(
                        "${s.photos} fotoğraf · ${"%.0f".format(s.bytes / 1_000_000.0)} MB · $hand" +
                            if (s.finished) "" else " · yarım kaldı",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { sharing = s }, enabled = s.photos > 0) { Text("Gönder / kaydet") }
                        TextButton(onClick = { deleting = s }) { Text("Sil", color = Kirmizi) }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(12.dp))
            Text(
                "Fotoğraflar yalnızca bu telefonda, uygulamanın kendi klasöründe durur. Siz \"Gönder\" demedikçe " +
                    "hiçbir yere gitmez. Uygulama silinince onlar da silinir.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    sharing?.let { s -> ShareDialog(vm, s.dir, onDismiss = { sharing = null }, launch = launch) }
    deleting?.let { s ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Çekim silinsin mi?") },
            text = { Text("${s.label} tarihli ${s.photos} fotoğraf kalıcı olarak silinecek.") },
            confirmButton = { TextButton(onClick = { vm.deleteSession(s.dir); deleting = null }) { Text("Sil", color = Kirmizi) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Vazgeç") } },
        )
    }
}

/** Send (share sheet) or save a session as a zip, full or light. */
@Composable
fun ShareDialog(vm: SessionViewModel, dir: java.io.File, onDismiss: () -> Unit, launch: (Intent) -> Unit) {
    var light by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Çekimi gönder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Fotoğraflar ve ölçümler tek bir zip dosyasında toplanır.", style = MaterialTheme.typography.bodyMedium)
                ChoiceRow(
                    listOf(
                        "Tümü (${vm.sizeText(dir, false)})" to false,
                        "Hafif (${vm.sizeText(dir, true)})" to true,
                    ),
                    selected = light,
                    onSelect = { light = it },
                )
                Text(
                    "Hafif paket her adımın en net karesini (avuç içinden üç kare) alır. Mümkünse \"Tümü\"nü gönderin: " +
                        "kareler birleştirilince ince çizgiler daha iyi görünür.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (vm.store.canSaveToDownloads) {
                    TextButton(onClick = { vm.saveToDownloads(dir, light); onDismiss() }) { Text("Telefona kaydet (İndirilenler)") }
                }
            }
        },
        confirmButton = { Button(onClick = { vm.share(dir, light, launch); onDismiss() }) { Text("Gönder…") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Kapat") } },
    )
}
