# Karakter sesleri (ElevenLabs, model eleven_v4, ham çıktı, işlem yok)

| Karakter | Kim | Ses (ElevenLabs) | voice_id | Durum |
|---|---|---|---|---|
| Lila | 16 yaşındaki kız, ana karakter | Fena - Girly, Young and Sassy | BlgEcC0TfWpBak7FmvHW | ONAYLI |
| Mark | Baba | Chris - Charming, Down-to-Earth | iP95p4xoKVk53GoZ742B | ONAYLI |
| Anna | Anne | Ava - Casual Girl Next Door | acEJdA1FtEuGPjGmYhtp | ONAYLI |
| Max | 9 yaşındaki kardeş | Seedance sesi → klon | - | PLAN: Max'in birkaç repliği konuştuğu 15 sn'lik bir Seedance ses örneği klibi üretilir, temiz ses (10+ sn) kesilir, ElevenLabs Instant Voice Clone ile klonlanır (bağlayıcıda klon aracı yok: kullanıcı ElevenLabs sitesinden yükler, voice_id verir). ElevenLabs reddederse zorlamadan Higgsfield klonu veya Seedance sesi kullanılır |
| Ms. Rivera | Resim öğretmeni (kadın) | Frankie - Friendly Instructor | 7li2FesTkwg1glJviKzT | ONAYLI |

Kullanım: her klibin replikleri onaylı seslerle üretilir, Higgsfield'a yüklenir ve Seedance'e audio_references olarak verilir (dudak senkronu için). Kurguda Seedance konuşma sesi çıkarılıp aynı ElevenLabs dosyası konur.
ElevenLabs flow: "Tüm Renkleriyle - karakter sesleri".
