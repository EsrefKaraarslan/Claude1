package com.turkcedinle.core

import java.util.Locale

/**
 * Çevrilen parçanın tek başına anlaşılır olup olmadığını Türkçesine bakarak söyler.
 *
 * Çoğu dilde yüklem başta ya da ortada, Türkçede sondadır. Bu yüzden yarım bir cümlenin
 * çevirisi yüklemsiz kalır ("bunu yapmanın yolu") ve söylenince anlamsız olur. Türkçesi
 * bir yüklemle bitiyorsa söylenebilir. Hangi dilden çevrildiği fark etmez.
 */
object Turkish {
    enum class Ending {
        /** Çekimli bir yüklem: "karar veriyoruz", "mümkün değil". */
        PREDICATE,

        /** Asıl cümlenin önüne gelen yan cümle: "özgürlüğümüz varsa", "çocukken". */
        SUBORDINATE,

        /** "için, sonra, göre" gibi bir edatla biten öbek; asıl cümlenin önüne gelebilir. */
        POSTPOSITION,

        /** Yarım: "bunu yapmanın yolu". */
        OPEN,
    }

    fun endingOf(text: String): Ending {
        val words = text.lowercase(LOCALE).split(' ').map { it.trim { c -> !c.isLetter() } }.filter { it.isNotEmpty() }
        val last = words.lastOrNull()?.substringAfterLast('\'')?.substringAfterLast('’') ?: return Ending.OPEN
        return when {
            last in PREDICATE_WORDS -> Ending.PREDICATE
            last == "ise" -> Ending.SUBORDINATE
            last in POSTPOSITIONS -> Ending.POSTPOSITION
            last in LOOKALIKES -> Ending.OPEN
            SUBORDINATE.containsMatchIn(last) -> Ending.SUBORDINATE
            PREDICATE.containsMatchIn(last) -> Ending.PREDICATE
            else -> Ending.OPEN
        }
    }

    private val LOCALE = Locale.forLanguageTag("tr")

    private val PREDICATE_WORDS = setOf(
        "var", "yok", "değil", "gerek", "lazım", "mümkün", "şart", "belli", "doğru", "yanlış", "tamam", "evet", "hayır",
        "mı", "mi", "mu", "mü", "mısın", "misin", "musun", "müsün", "mısınız", "misiniz", "musunuz", "müsünüz", "mıyız",
        "miyiz", "muyuz", "müyüz", "mıydı", "miydi", "muydu", "müydü", "idi", "imiş", "olsun", "merhaba", "teşekkürler",
        // Tarif veren videolarda sık geçen emirler. "-ın" ile biten isimler de olduğu için kural değil, liste.
        "edin", "yapın", "bakın", "gidin", "gelin", "verin", "olun", "durun", "tutun", "açın", "seçin", "geçin", "çıkın",
        "çıkarın", "bırakın", "kullanın", "karıştırın", "pişirin", "ekleyin", "bekletin", "çevirin",
        "dır", "dir", "dur", "dür", "tır", "tir", "tur", "tür", // Özel addan sonra kesmeyle ayrılan ek: Ankara'dır.
    )

    private val POSTPOSITIONS = setOf(
        "için", "sonra", "önce", "rağmen", "beri", "göre", "dolayı", "itibaren", "halde", "hâlde", "zaman", "sürece", "üzere",
    )

    /** Yüklem gibi biten ama yüklem olmayan sık kelimeler. */
    private val LOOKALIKES = setOf(
        "kendi", "kendim", "kendin", "şimdi", "kedi", "yedi", "adı", "tadı", "ordu", "yurdu", "derdi", "kaydı", "cildi",
        "kanadı", "kâğıdı", "kağıdı", "umudu", "üstü", "dostu", "vakti", "çifti", "testi", "listesi", "kadın", "aydın",
        "üstün", "adım", "yardım", "plastik", "fantastik", "istatistik", "lastik", "turistik", "mistik", "akustik", "optik",
        "geçmiş", "gümüş", "gelişmiş", "dolmuş", "yemiş", "yiyecek", "içecek", "gelecek", "giyecek", "müdür", "çadır",
        "nadir", "kadir", "temeli", "emeli", "normali", "ihmali", "namaz", "sınır", "sınırlar", "sinir", "satır", "hatır",
        "keder", "sınırı", "yüksek", "yasak", "erken", "düşünce", "maden", "neden", "sahip", "galip", "takip", "garip",
        "rakip", "tip", "merak", "yazar", "yazarlar", "alım", "sayın", "yayın", "beyin", "mayın", "kayın", "şeyin", "köyün",
    )

    /** Kişi ekleri: yapıyor-um, yapar-sınız, gelir-ler. */
    private const val PERSON = "([ıiuü]m|s[ıiuü]n|[ıiuü]z|s[ıiuü]n[ıiuü]z|l[ae]r)?"

    /** Birleşik zaman ekleri: yapıyor-du, gelecek-ti, olur-muş. */
    private const val PAST = "(([dt][ıiuü](m|n|k|n[ıiuü]z|l[ae]r)?)|m[ıiuü]ş$PERSON)?"

    /** Geniş zamanı belirgin bir ekle bitmeyen sık fiiller ve kısa geçmiş zamanlar. */
    private const val COMMON_VERBS = "(eder|olur|gider|gelir|verir|alır|yapar|ister|sever|söyler|başlar|kalır|bulur|görür|" +
        "bilir|düşer|geçer|çıkar|girer|çeker|tutar|koyar|yaşar|sağlar|bekler|sunar|taşır|kapsar|açar|sürer|biter|yeter|" +
        "döner|bakar|arar|sorar|duyar|anlar|oynar|içerir|götürür|getirir|yürür|büyür|ölür|vurur|durur|korur|oturur|artar|" +
        "azalır|gerekir|destekler|etkiler|açıklar|hazırlar|tamamlar|karşılar|hatırlar|belirler|temizler|inceler|önler|" +
        "doğrular|uygular|vurgular|dedi|oldu|aldı|etti)"

    private val PREDICATE = Regex(
        listOf(
            "yor$PERSON$PAST",
            // Geçmiş zaman: yaptı, geldi. Ünlüden sonra gelen "t" isimdir: hayatı, devleti.
            "([pçtkfhsş]t|[^pçtkfhsş]d)[ıiuü](m|n|k|n[ıiuü]z|l[ae]r)?",
            "m[ıiuü]ş(t[ıiuü]r)?$PERSON$PAST",
            "[ae]c[ae](k|ğ)(t[ıi]r)?$PERSON$PAST",
            // Ek fiil: özgürlüktür, yapmaktadır, insanlardır.
            "([pçtkfhsş]t|[^pçtkfhsş]d)[ıiuü]r(l[ae]r)?",
            "m[ae]l[ıi](y[ıi]m|y[ıi]z|s[ıi]n([ıi]z)?|l[ae]r|yd[ıi].*|d[ıi]r)?",
            "(m[ae]z$PERSON|m[ae]y[ıi]z)$PAST",
            // Geniş zaman: yapabilir, kullanılır, çalışır, gerektirir.
            "([ae]bil|[ıiuü]l|[ıiuü]n|[ae]n|[ae]ş|[ıiuü]ş|[aeıiuü]t|[dt][ıiuü]r|st[ae]r)[ıiuü]r$PERSON$PAST",
            "l[ae]rl[ae]r",
            "[ae]y?l[ıi]m",
            "[ae]y[ıi]n([ıi]z)?", // Emir: söyleyin, unutmayın.
        ).joinToString("|") { "(.$it)" }.let { "^.*($it)$|$COMMON_VERBS$PERSON$PAST$" },
    )

    private val SUBORDINATE = Regex(
        listOf(
            // Koşul: ilgileniyorsak, varsa, yapmazsanız.
            "(yor|[aeıiuü]r|m[ae]z|[ıiuü]y|m[ıiuü]ş|yok|değil|[ae]c[ae]k)(l[ae]r)?s[ae](m|n|k|n[ıi]z|l[ae]r)?",
            "(r|yor|y|ç|k)ken",
            "[ıiuü]nc[ae]",
            "[dt][ıiuü](ğ[ıiuü](m[ıiuü]z)?|kl[ae]r[ıi])nd[ae]",
            "[ae]r[ae]k",
            "[ıiuü]p",
            "m[ae]d[ae]n",
        ).joinToString("|") { "(.$it)" }.let { "^.*($it)$" },
    )

}
