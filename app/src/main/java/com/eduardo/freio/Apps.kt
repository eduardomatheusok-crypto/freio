package com.eduardo.freio

object Apps {
    /** Apps que podem ser monitorados (pacote -> nome). */
    val KNOWN = linkedMapOf(
        "com.instagram.android" to "Instagram",
        "com.zhiliaoapp.musically" to "TikTok",
        "com.ss.android.ugc.trill" to "TikTok (versão alternativa)",
        "com.kwai.video" to "Kwai",
        "com.google.android.youtube" to "YouTube",
        "com.twitter.android" to "X / Twitter",
        "com.facebook.katana" to "Facebook",
        "com.reddit.frontpage" to "Reddit",
        "com.whatsapp" to "WhatsApp",
        "com.whatsapp.w4b" to "WhatsApp Business",
        "com.linkedin.android" to "LinkedIn",
    )

    /** Apps adicionados depois da primeira versão: entram ligados uma vez, por migração. */
    val ADDED_V2 = setOf("com.whatsapp", "com.whatsapp.w4b", "com.linkedin.android")

    /** Ligados por padrão. YouTube fica de fora (estudo), mas o Shorts é bloqueado à parte. */
    val DEFAULT_TARGETS = setOf(
        "com.instagram.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.kwai.video",
        "com.whatsapp",
        "com.whatsapp.w4b",
        "com.linkedin.android",
    )

    /**
     * IDs de tela de Reels / Shorts. Esses IDs podem mudar quando os apps atualizam.
     * Veja no README como descobrir os novos com `adb shell uiautomator dump`.
     */
    val SHORT_FORM_IDS = mapOf(
        "com.instagram.android" to listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/clips_viewer_container",
            "com.instagram.android:id/clips_video_container",
            "com.instagram.android:id/clips_ufi_component",
        ),
        "com.google.android.youtube" to listOf(
            "com.google.android.youtube:id/reel_recycler",
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/reel_watch_player",
            "com.google.android.youtube:id/shorts_container",
        ),
    )

    /** Telas protegidas no "modo blindado" (configurações e desinstalação). */
    val GUARDED = setOf(
        "com.android.settings",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
    )

    fun label(pkg: String) = KNOWN[pkg] ?: pkg
}

object Events {
    const val PICKUP = "PICKUP"                 // desbloqueou o celular
    const val ATTEMPT = "ATTEMPT"               // tentou abrir um app monitorado
    const val GAVE_UP = "GAVE_UP"               // clicou "deixa pra lá"
    const val OPENED = "OPENED"                 // abriu mesmo assim (extra = motivo)
    const val LIMIT_HIT = "LIMIT_HIT"           // estourou o limite da sessão
    const val BLOCKED_ATTEMPT = "BLOCKED_ATTEMPT" // tentou abrir durante o bloqueio
    const val SHORTS_BLOCKED = "SHORTS_BLOCKED" // caiu em Reels/Shorts e foi tirado
}
