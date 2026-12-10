# Final kurgu v1 (10 Ara 2026)
- Çıktı: TUM_RENKLERIYLE_final.mp4 (6:02, 1280x720, 24 fps, -14.5 LUFS, tepe -1.3 dB). Dosya büyük (~99 MB) olduğu için repoda değil; build_video.py + mix.py ile yeniden üretilir.
- Yapı: 11.8 sn soğuk açılış (8 çarpıcı an, beyaz flaş + vuruş efektleri) → "IN FULL COLOR" başlık (boom) → 15 klip → son kare donma → mesaj kartı → THE END.
- Kesmeler: k01 boş merdiven, k07 ikinci kavanoz, k10 bulanık çekim, k11 abartılı Max yakın planı, k12 defter inserti obj_oldbook push-in ile değişti, k13 sessiz bekleme, k14 tekrar eden geniş plan.
- Renk: k07, k08, k09, k10, k12, k13 kanal kazançları (NOT.md'lerdeki değerler).
- Müzik (ElevenLabs eleven_music_v2_5, enstrümantal, flow "Tüm Renkleriyle - müzik ve efekt"): M0 açılış nabzı · M1 sabah/okul ukulele-pop · M2 akşam yemeği gerilimi · M3 gizli boyama montajı (drop k08 başına hizalı) · M4 yakalanma + büyük kavga (taiko, doruk kavgada) · M5 kutu/gerçek/garaj piyano · M6 şafak + açılış finali (nakarat imza sahnesinde başlıyor). Müzik diyalogla sidechain duck ediliyor.
- Efektler: S1 whoosh (sahne geçişleri), S2 boom (başlık, kavga başlangıcı, fotoğraf bulunuşu, THE END), S3 riser (başlığa), S4 hit (açılış kesmeleri), S5 reverse swell (k09 ve k15 öncesi).
- QC: açılış ve garaj replikleri müzik altında transkriptle doğrulandı.
- Açık notlar: açılıştaki k08 anı (Rivera boş duvar önünde) ve k11 anı (boş kutu) zayıf; v2'de daha dinamik anlarla değiştirilebilir. Replikler henüz ElevenLabs dosyalarıyla değiştirilmedi (Seedance sesi kullanılıyor).

## v1.1 — ağız/ses senkron düzeltmesi
- Hata: segmentler -c copy ile birleştirilirken her parçada ses görüntüden 20-100 ms kısa kalıyordu; kayma birikip film sonunda 1,2 sn'ye çıkıyordu (ses önde).
- Düzeltme (build_video.py cut()): başlangıç kare ızgarasına yuvarlanıyor, görüntü tam kare sayısıyla (-frames:v), ses apad+atrim ile tam aynı süreye sabitleniyor. Ölçüm: toplam birikim 8 ms.
- Doğrulama: "Help me finish it" beklenen 289.63 / ölçülen 289.68; "Same time next year" beklenen 338.60 / ölçülen 338.54.
