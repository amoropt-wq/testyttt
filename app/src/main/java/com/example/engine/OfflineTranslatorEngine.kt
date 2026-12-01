package com.example.engine

data class SupportedLocale(
    val code: String,
    val label: String,
    val nativeName: String
)

object OfflineTranslatorEngine {

    val supportedLocales = listOf(
        SupportedLocale("id", "Indonesia", "Bahasa Indonesia"),
        SupportedLocale("en", "Inggris", "English"),
        SupportedLocale("ja", "Jepang", "日本語"),
        SupportedLocale("es", "Spanyol", "Español"),
        SupportedLocale("ar", "Arab", "العربية"),
        SupportedLocale("fr", "Prancis", "Français")
    )

    private data class PhraseEntry(
        val id: String,
        val en: String,
        val ja: String,
        val es: String,
        val ar: String,
        val fr: String
    )

    private val dictionary = listOf(
        PhraseEntry("Masuk", "Sign In", "ログイン", "Iniciar sesión", "تسجيل الدخول", "Connexion"),
        PhraseEntry("Daftar", "Register", "新規登録", "Registrarse", "إنشاء حساب", "S'inscrire"),
        PhraseEntry("Keluar", "Sign Out", "ログアウト", "Cerrar sesión", "تسجيل الخروج", "Déconnexion"),
        PhraseEntry("Beranda", "Home", "ホーム", "Inicio", "الرئيسية", "Accueil"),
        PhraseEntry("Pengaturan", "Settings", "設定", "Ajustes", "الإعدادات", "Paramètres"),
        PhraseEntry("Cari", "Search", "検索", "Buscar", "بحث", "Rechercher"),
        PhraseEntry("Simpan", "Save", "保存", "Guardar", "حفظ", "Enregistrer"),
        PhraseEntry("Batal", "Cancel", "キャンセル", "Cancelar", "إلغاء", "Annuler"),
        PhraseEntry("Hapus", "Delete", "削除", "Eliminar", "حذف", "Supprimer"),
        PhraseEntry("Bagikan", "Share", "共有", "Compartir", "مشاركة", "Partager"),
        PhraseEntry("Profil", "Profile", "プロフィール", "Perfil", "الملف الشخصي", "Profil"),
        PhraseEntry("Notifikasi", "Notifications", "通知", "Notificaciones", "الإشعارات", "Notifications"),
        PhraseEntry("Selamat Datang", "Welcome", "ようこそ", "Bienvenido", "أهلاً بك", "Bienvenue"),
        PhraseEntry("Lanjutkan", "Continue", "続ける", "Continuar", "متابعة", "Continuer"),
        PhraseEntry("Kembali", "Back", "戻る", "Atrás", "رجوع", "Retour"),
        PhraseEntry("Selesai", "Done", "完了", "Listo", "تم", "Terminé"),
        PhraseEntry("Ekspor", "Export", "書き出し", "Exportar", "تصدير", "Exporter"),
        PhraseEntry("Impor", "Import", "読み込み", "Importar", "استيراد", "Importer"),
        PhraseEntry("Edit", "Edit", "編集", "Editar", "تعديل", "Modifier"),
        PhraseEntry("Pratinjau", "Preview", "プレビュー", "Vista previa", "معاينة", "Aperçu"),
        PhraseEntry("Mode Gelap", "Dark Mode", "ダークモード", "Modo oscuro", "الوضع الداكن", "Mode sombre"),
        PhraseEntry("Bahasa", "Language", "言語", "Idioma", "اللغة", "Langue"),
        PhraseEntry("Keranjang", "Cart", "カート", "Carrito", "السلة", "Panier"),
        PhraseEntry("Bayar Sekarang", "Pay Now", "今すぐ支払う", "Pagar ahora", "ادفع الآن", "Payer"),
        PhraseEntry("Riwayat", "History", "履歴", "Historial", "السجل", "Historique"),
        PhraseEntry("Favorit", "Favorites", "お気に入り", "Favoritos", "المفضلة", "Favoris"),
        PhraseEntry("Putar", "Play", "再生", "Reproducir", "تشغيل", "Lire"),
        PhraseEntry("Jeda", "Pause", "一時停止", "Pausar", "إيقاف مؤقت", "Pause"),
        PhraseEntry("Baru", "New", "新規", "Nuevo", "جديد", "Nouveau"),
        PhraseEntry("Unggah", "Upload", "アップロード", "Subir", "رفع", "Téléverser"),
        PhraseEntry("Unduh", "Download", "ダウンロード", "Descargar", "تنزيل", "Télécharger"),
        PhraseEntry("Versi", "Version", "バージョン", "Versión", "الإصدار", "Version"),
        PhraseEntry("Tentang", "About", "アプリについて", "Acerca de", "حول", "À propos"),
        PhraseEntry("Bantuan", "Help", "ヘルプ", "Ayuda", "مساعدة", "Aide"),
        PhraseEntry("Mulai", "Get Started", "始める", "Comenzar", "ابدأ الآن", "Commencer"),
        PhraseEntry("Pesanan", "Orders", "注文", "Pedidos", "الطلبات", "Commandes"),
        PhraseEntry("Total Belanja", "Order Total", "合計金額", "Total del pedido", "إجمالي الطلب", "Total"),
        PhraseEntry("Galeri", "Gallery", "ギャラリー", "Galería", "المعرض", "Galerie"),
        PhraseEntry("Filter", "Filters", "フィルター", "Filtros", "الفلاتر", "Filtres"),
        PhraseEntry("Skor Tertinggi", "High Score", "ハイスコア", "Puntuación máxima", "أعلى نتيجة", "Meilleur score"),
        PhraseEntry("Mainkan", "Play Game", "プレイ", "Jugar", "العب الآن", "Jouer")
    )

    fun translateText(source: String, targetLocale: String): String {
        val trimmed = source.trim()
        if (trimmed.isEmpty()) return source

        // 1. Exact phrase match against any known language column
        val exactMatch = dictionary.firstOrNull { entry ->
            entry.id.equals(trimmed, ignoreCase = true) ||
                entry.en.equals(trimmed, ignoreCase = true) ||
                entry.ja.equals(trimmed, ignoreCase = true) ||
                entry.es.equals(trimmed, ignoreCase = true) ||
                entry.ar.equals(trimmed, ignoreCase = true) ||
                entry.fr.equals(trimmed, ignoreCase = true)
        }
        if (exactMatch != null) {
            return pickColumn(exactMatch, targetLocale)
        }

        // 2. Smart token replacement for multi-word UI labels
        var result = trimmed
        var replacedAny = false
        for (entry in dictionary.sortedByDescending { it.en.length + it.id.length }) {
            val replacement = pickColumn(entry, targetLocale)
            val candidates = listOf(entry.id, entry.en, entry.es, entry.fr)
            for (cand in candidates) {
                if (cand.length >= 3 && result.contains(cand, ignoreCase = true)) {
                    result = result.replace(Regex("\\b${Regex.escape(cand)}\\b", RegexOption.IGNORE_CASE), replacement)
                    replacedAny = true
                }
            }
        }
        if (replacedAny) return result

        // 3. Preserve app names / proper nouns cleanly when no dictionary match exists
        return source
    }

    private fun pickColumn(entry: PhraseEntry, locale: String): String {
        return when (locale.lowercase()) {
            "id" -> entry.id
            "en" -> entry.en
            "ja" -> entry.ja
            "es" -> entry.es
            "ar" -> entry.ar
            "fr" -> entry.fr
            else -> entry.en
        }
    }
}
