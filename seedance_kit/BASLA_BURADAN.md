# Seedance Hatasız Üretim Paketi — Başla Buradan

Bu klasör, Seedance 2.5 testlerinde öğrenilen her şeyi başka bir Claude sohbetinin **sıfırdan** anlayıp
aynı yöntemle çalışabileceği şekilde toplar: kurallar ve sebepleri, denenmiş promptlar (iyi ve kötü örnekler),
çalışan kontrol/onarım araçları ve kurgu tarifleri.

| Dosya | Ne işe yarar |
|---|---|
| `SKILL.md` | Ana rehber. Yeni sohbetin baştan sona okuması gereken tek belge. |
| `prompts/` | Testlerde aynen gönderilmiş 8 video ve 4 görsel promptu, her birinin başında sonuç notu |
| `scripts/` | Başlangıç karesi üretimi, kontrol (donma, renk, replik), hizalama, ses seviyesi araçları |
| `references/test_gunlugu.md` | 5 testin ayrıntılı günlüğü, 42 ders |
| `references/arastirma_ozeti.md` | Testlerden önceki kaynak taraması ve linkler |

## Yeni sohbete nasıl verilir

### En kolayı — tek dosya
Repo kökündeki `SEEDANCE_HEPSI_BIR_ARADA.md` dosyasını yeni sohbete ekle, "Bu dosyadaki talimatları uygula" yaz.
İçinde rehber, tüm promptlar, betiklerin kodu ve test günlüğü var; başındaki talimatlar yeni sohbete ne yapacağını söyler.
Senin ayrıca yapacağın tek şey, istediğinde Argo anahtarını vermek (ve Higgsfield bağlantısının açık olması).

### Yol 1 — Claude Code (bulut veya bilgisayar), bu repo bağlıyken (en iyisi)
Yeni oturumu `esrefkaraarslan/claude1` reposu ile aç, ilk mesaj olarak aşağıdaki **hazır mesajı** yapıştır.
Betikler doğrudan çalışır. Higgsfield bağlayıcısı (connector) o oturumda da açık olmalı.

### Yol 2 — Skill olarak yükle (her sohbette otomatik kullanılır)
`seedance_kit.zip` dosyasını Claude ayarlarındaki Skills bölümünden yükle. `SKILL.md`'nin başındaki
ad/açıklama sayesinde Seedance işlerinde kendiliğinden devreye girer.

### Yol 3 — Normal sohbet (dosya ekleyerek)
`SKILL.md` dosyasını (ve istersen `prompts/` klasöründeki örnekleri) sohbete ekle, aşağıdaki mesajı yapıştır.
Bu yolda betikleri çalıştıramayabilir; kurallar ve promptlar yine geçerlidir.

## Hazır ilk mesaj (kopyala-yapıştır)

```
Seedance 2.5 ile Higgsfield üzerinden video üreteceğiz. Daha önceki bir sohbette 5 test yaparak hatasız üretim
yöntemini öğrendik ve hepsini seedance_kit klasörüne koyduk.

1) Önce seedance_kit/SKILL.md dosyasını baştan sona oku. Bu belge bizim kurallarımız; kaynak rehberlerle
   çelişirse SKILL.md geçerli. Sonra prompts/ klasöründeki örneklere (özellikle 05, 06_HATALI, 07_DOGRU, 08)
   ve references/test_gunlugu.md'ye göz at.
2) Okuduktan sonra bana kendi cümlelerinle şunları özetle ki doğru anladığından emin olayım:
   - üretim hattının adımları,
   - oyunculukta donmayı ve saçma tepkileri önleyen kurallar,
   - bir hata bulunca neye göre kurguda düzeltip neye göre yeniden ürettiğin,
   - kalite kontrolde hangi betiği ne için çalıştırdığın.
3) Çalışma şeklimiz:
   - Klip başına TEK başlangıç karesi (Argo gpt-image-2.6-sunburst). Argo anahtarını senden ayrıca vereceğim;
     onu hiçbir dosyaya, prompta veya commit'e yazma, sadece komutta ortam değişkeni olarak kullan.
   - Higgsfield'da seedance_2_5, 720p, 9:16, generate_audio açık, ücretsiz hak (use_unlim: true). Unlim modda
     aynı anda tek iş çalışır; işleri sıralı yap.
   - Her klibi kare kare kontrol et (analyze.sh, motion.py, color.py, transcribe.py, sheet.sh), hataları
     SKILL.md §9'daki karar ağacıyla çöz, finali bana gönder.
   - Benimle Türkçe konuş; Seedance ve görsel promptlarını İngilizce yaz.
   - Yeni bir şey öğrenirsen SKILL.md'ye ekle (sebebiyle birlikte) ve bana söyle.
```

## Notlar
- Argo API anahtarı bu pakette YOK (güvenlik). Yeni sohbete ayrıca ver; mümkünse anahtarı yenile (rotate), çünkü
  eski anahtar bir sohbet geçmişinde düz metin olarak duruyor.
- Ücretsiz Seedance hakkı 2026-12-10 12:35 UTC'de bitiyor (bu hesap için); sonrasında 720p 5 sn ≈ 35 kredi.
- Test videoları repo kökünde: `seedance_test1_*.mp4` … `seedance_test5_*_final.mp4`.
