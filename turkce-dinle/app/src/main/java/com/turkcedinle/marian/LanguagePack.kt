package com.turkcedinle.marian

import com.turkcedinle.core.Part

/**
 * Mozilla'nın iki dil arasındaki çeviri modeli ve sözlüğü. Firefox'un kendi çevirisinde
 * kullandığı açık kaynak (MPL 2.0) modellerdir. Dillerin çoğundan Türkçeye doğrudan model
 * olmadığı için önce İngilizceye, oradan Türkçeye çevrilir.
 */
class LanguagePack private constructor(val from: String, val to: String, run: String, val model: Part, val vocabulary: Part) {
    val url = "$HOST/models/$from-$to/$run/exported"
    val parts = listOf(model, vocabulary)
    val bytes = parts.sumOf { it.bytes }

    companion object {
        private const val HOST =
            "https://storage.googleapis.com/moz-fx-translations-data--303e-prod-translations-data"

        /** Dil çifti, eğitimin adı, modelin boyutu ve özeti, sözlüğün boyutu ve özeti. */
        private val all = """
            en-tr spring-2024_LiFGeNrEQpKdNlziG2qP_A 13159314 52d10136b1a4804879989aa9ee146e83ced75aa0ce2d371b4e582473ed6b9020 395473 01e55973e65a34c5efbdce3968857d4e53998b4bef131c5125a19f8e44d8f87c
            es-en retrain_hr_HbNjJ60BTwmVTbhfFxuduA 23288494 54247f1e057180bca1d404dfd5c12836f65bc96cef7af98e59e55acb8bd093b1 409312 1658b529b8858cf2e1e8cef2c4e2d69654d77b5f714ac52205864b336dfeb3ee
            fr-en retrain_hr_EFgIftH_RrCyzl5gjemVNg 23175075 06b1eeedd3944260d00a393d12ec7192490c5b7c930b97212faf4d5f5c90a2ee 409706 8d15b219ffd32327b4cabf0d94a05a4fecb8923a4f386badbcbe5e86ede453a7
            it-en retrain_hr_d1nPDwVeSD6t-HdtWA4xNg 23301774 0bc7221c2730723ac4477e8aa1d1d5bd0b9c3450cb8d006a6f86fe5da9129c27 407598 df05fae498f519a828eb388cd08ec1b7205a8bcaf2405a5feb9f5e30c49a0977
            pt-en retrain_hr_drxrs5bGSsOWvfK9lyZISw 22700409 f2d2bb46d452cef561d35504bd198fa6c6ffc47187ee987406a2ac05d9c3935f 408686 28c9eb4fb13f8eb661f6bb098560a1bf368d25ff890275028ea9d4f3f97b0416
            nl-en retrain_hr_JbTCb42HREGvK8d6aOCjFQ 22647743 ed02d0f965fa78335a7ef326337267c04c5c444a7261ab4cdeb82fcfbb67d617 410222 12c2bb8bf4d7b39cba7dc1b3eb16232ea29f1325e963eb9a29d7cc886c306599
            de-en retrain_hr2_WZOW24i4QJmIib61LeHfwg 22403755 38b245bcfc23f6d61fd98a187436ea1320a38f41896df411b103df3e83f51681 413879 88dcd7fdbf20dc60837ce837244d0d55b20f7079f2cbd2ba8e63530632028310
            ru-en next26_RSpwfHrcSUC_rKTnhOEXzw 22805722 1dc70ffc7dce84d46ad13b8c1908c46f0dfbf4e2ed1daaffb8b8b04315e00aa3 441622 20f7d8032b12a7c1bba99784fca60ccf1d49e782f3cad8791e8cf0c2063b334c
            ar-en retrain_base-memory_X9fDxFreTOCslPKzb1CXTg 23224456 31e032a402a8463a1e19c8e355529f73c0732926b22b1eadc8bade39ecc23a80 416700 c379c52857c2f0886ae52a255ac770e5992524782ee20bb0966deca079e9595f
            hi-en h1-2025_IcUQD-GbSJWB6WV08oDoEw 12752013 d30d257188bec64fceeb37483a6be8c54f1246583ad4e4f99dda174b630afeb3 430096 7554161ff543abf09200b4feec83328259b0acb0e58003d834ad43bac47f6124
            vi-en spring-2024_Nc0SHbrgQaiFt4_FmKBXOA 12914609 30239a051e58cbc0f8e256b46b9234a2a59b714bb09c091897f92786942e9861 375643 cb532c07aeeb22e22f1319b0cff91659e7e8a8bbfd67b18f1eb513d277368474
            uk-en spring-2024_WEPBsc-zQWSDn34b5KFscw 12677432 7cbdd1d664b22e757320ba47f79c7f658d3a581383e1f73868fce83b3fcad3d1 415266 7dbbba94effd24a118ade251686c0cea991217c29123362b36f56ea5f2de6362
            pl-en retrain_hr_HLLa6ZwsSomB0kyBr7Iz6w 22630393 7f37aa5e065581c02fbd5fd4f3862a714944e223055edafe23095a68f3a49a76 413194 90f3d5a707eb8b221ab4139de6146e4741ab3196fbadf4562b03d727a0f8b822
            sv-en spring-2024_ObaRXwXeSW6HA_-J5_dE-g 12847259 5a5351596bc22c517908628924ac63bec5f81e7225c62bf6e42bb7c66cb41987 397625 75c1784afa8d4b94d2f6ce064fb2facc2044c3cedfc0fbe25acd85f32b06589e
            cs-en retrain_hr_EwWhUov8TP6D_oolATvbUA 22830296 b3a43eedf9ed1dc250ea44aaea3740c9e032a606eaae0e80ae5702f418b056f3 412691 6c35be6ead9eddbc2c2bda2a059c9cb91690314c15139b347d8e1f79a318f973
            nb-en h1-2025_YKogHXi6Q4es3P7fEWEaBw 13193689 61d94f5f3a514f6b54fa488f0de97ca8edea40509eab8bbfd3f25ba565353874 409135 0801a124577a9f303084ac70c25513bbecf9e478d81493b97c0a8186a769e196
            da-en spring-2024_U1vVpsWWT-K4L9pRfP1K1g 12525769 483abf1ae01a79f3231f22b5c0aa44b8696fa0d5527801c7588a07ae2700836e 399344 b0055ebdf5291b666c33f15ef41abba6820c09703fff7f6b1fc2726fa10ede73
            bg-en retrain_hr_WvwHu4k6TgmJ2YTvL4Mu2g 22399269 7a16f2855a4d046f77deaa16105338bc29ed42d6eebd8a26908ea7e1da60b736 434940 405926c43e22c5eaaef6316c545dfbcf4017f492366a09b2c029921c6651b05d
            fi-en retrain_hr_C7-zSzS7Tm6zkOfVP7k0Gw 22935246 76a66ef31861fa6d3abf55f960165cb6b3dbffad8fc6371e1965dd4ec33a7bf5 414280 520424fc428c6465d64a9d48c0d14cc7bc6565a172bf9edf9220f6c62219e479
            sk-en spring-2024_TD01UwWXRKacv3wnYeVKbg 12821519 5825c97bfc80435071da744ef05444119cac81f6bf80eeecd80098c741a04a4b 405122 3954450491e4470532267c6af9ae05fc9dfc1a739c7fbea0dc0ea83cc3e1eba4
            hu-en next26_ehk9UNnTTNCsQ0eZhWcNXg 22582446 d864f7fbac38f7c0e3d9472d5a66776130440f7505126dcbe2238b9ffe897e8f 421716 60fee5e35a452369e2920f6e2377d0da59df673945137af90040bfd46b3d5f6a
            ro-en spring-2024_RwH0W_MDRK2BmZA6VzAmBg 12722200 217b5a3bf0aed1a2c9c47259159a4ec09fa673bf10049d23fe15902147e66785 396717 0f7ce73533f0c8549d8498c67e2db7502654a462ed81de687ba666dc4cf64706
            et-en retrain_hr_RNXxp-Q9Q4GRExCoMAT77Q 22785077 66d74dbc32b4ed8fe867fb466a7c4b8aaf7b13f66e4a8b7180b27b931fcb69b4 414262 ae1edb16d6c7c7b9591f128038a98c4555ea3dfb9c0abfd80ee3bb4caebf8cae
            el-en spring-2024_RJucgx7LRMKB9E4oSSzdtA 12696541 3a1d8af5cdf9ab4ace92dc988f496eb5d4e5c905834aa254b688c95a0fd5863f 419174 076f2f01f855b08870083c569bd264d22e5bee3c35d30a1d16f7c42ae0bfc50f
            lt-en spring-2024_aAroslw9Ru-c5cam6SvLBg 12571257 88fa4bb09798d0f52d67f4f45a8540fdd4727bc1481cedc153dec4dc70ab892b 403960 3be489b994ec61caa9ab9a0bd5cd6d5253daacf45f0cf7dcbc2bb56a8c25391c
            lv-en spring-2024_fkUrjGNcQiWrTQ5BcYbkgg 12689153 81d5f3b41f22c1759ce1398769e7732d8eb59b6056d6c46ad915e6ace05c6e01 407237 8d4e565e5f39f6e0d5033c4b2fdfc5c1e85a5857f28859765f98ced0366a4a8d
            sl-en h1-2025_TCeLyjkQRL2YbTXrUhTlAg 23730414 ea4929781045086ea37e689fda03dfb75e77e5abaa10a43ae0f8ea252c248040 398535 2887bddbbd49efc3a26b1e787cb3fe2d343db05ec9f209413bd735e505144105
            he-en h1-2025_IZKPrf3xQaKu56F3zmH0cw 12999905 42b8846343a6bda677c20846622bdb9087a84ab37b0b50d90f3e6135b622505f 411769 780458822f46ab6471bd531223fa87ebd408140f16f3d6d6e3136c0b410bd316
            th-en new-opuscleaner-en-th_aIiNAAZbRny4ODcYGOMlEA 22974117 16b0406382e6f0f2602fea63c517519173b647ea93fb130dcfe221f94cbc3126 451231 75744883f180dbe53b5298e1b7bc3b24083ce1a3dfa54911306347f96bb897c6
            hr-en spring-2024_eIcYjCedS26HE07kVyt5Qw 13050395 b0c1857d701bca4c42d8daa8debf4fa93bbc1ab0fc5618330c351cb46c3636d5 394548 a8bd79201f937ac6a9d186d851a377b436781e5ac8b7b380de548a2683164e38
            ja-en cjk_retrain_base-memory_NLRJLD_pQFyrvgKtbie2nA 32577435 ae56ffbb5556d8e4240b2f208a7c7a2449a4b627ac9d673981ed29eaadaab79d 746616 12d693f5055525d5cc1e133c8c1b8ed787c77b9bb797400d9a14382ac69c1236
            ko-en cjk_retrain_base-memory_QgYNtG3BTzKBFSV1wl06Pg 32152814 1fa9af76c6a954fce14243d698c02edea38b74b1f3d149ca6a4d7f8f88ba1b92 706864 3b17fba7f58bde82f4ebd7ea0f51fa96fc22c8c5c20a4e905e0498f6da0ca46c
            zh-en cjk_retrain_base-memory_cNY_yaJCStGwnTeXgW8A5w 32726806 c430e24baad44b8e4f725458e2454aec8a760faefbd0a4592c80f114b051f692 738862 244ac04cd4e2126852fc6f697b2aa1e04acad4492c5ec8b37453974f33f88183
        """.trim().lines().map(::parse)

        /** Hangi dil dinlenirse dinlensin gereken paket. */
        val ENGLISH_TO_TURKISH = all.single { it.to == "tr" }

        private val toEnglish = all.filter { it.to == "en" }.associateBy { it.from }

        /** [language]'dan İngilizceye. O dil desteklenmiyorsa null. */
        fun toEnglish(language: String): LanguagePack? = toEnglish[language]

        private fun parse(line: String): LanguagePack {
            val (pair, run, modelBytes, modelHash) = line.trim().split(" ")
            val (vocabularyBytes, vocabularyHash) = line.trim().split(" ").drop(4)
            val (from, to) = pair.split("-")
            return LanguagePack(
                from, to, run,
                Part("model.$from$to.intgemm.alphas.bin.gz", modelBytes.toLong(), modelHash),
                Part("vocab.$from$to.spm.gz", vocabularyBytes.toLong(), vocabularyHash),
            )
        }
    }
}
