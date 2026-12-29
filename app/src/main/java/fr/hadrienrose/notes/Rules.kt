package fr.hadrienrose.notes

import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Les règles PURES de l'app (testées sans Android, app/src/test) : où la fenêtre peut aller et ce qu'elle peut charger,
 * le fichier confiné d'une photo, ce que demande un champ <input type="file">, le partage, les versions.
 */
object Rules {
    /** Le site de Notes : la fenêtre y va partout (c'est toute l'appli). */
    const val HOST = "notes.hadrien-rose.com"
    /**
     * Prisme, pour l'onglet « Dossiers » de Notes (20/12/2026) : la page Point dossiers (`/point`) s'affiche dans un
     * cadre de Notes. La fenêtre n'y va QUE pour `/point` et le retour du login Access (« Se connecter à Prisme ») ;
     * tout autre lien de Prisme s'ouvre dans le navigateur. Le cadre charge ce que Prisme sert.
     */
    const val PRISME = "chat.hadrien-rose.com"
    private val PRISME_NAV_EXACT = setOf("/point", "/point/", "/verrou")
    private val PRISME_NAV_PREFIXES = listOf("/point/", "/cdn-cgi/access/")
    /** Le login Cloudflare Access (code par e-mail) : autorisé dans la fenêtre. */
    private val LOGIN_HOSTS = listOf("cloudflareaccess.com")
    /** Les adresses des APK publiées (l'Updater n'en télécharge aucune autre). */
    const val RELEASES = "https://github.com/hadrien-rose/notes-android/releases/download/"

    val ZONE: ZoneId = ZoneId.of("Europe/Paris")
    const val DAY_MS = 24 * 3600 * 1000L

    private val PHOTO_RE = Regex("^photo-[0-9]{8}-[0-9]{6}(-[0-9]{1,3})?\\.jpg$")
    private val IMAGE_EXT = setOf(".png", ".jpg", ".jpeg", ".gif", ".webp", ".heic", ".heif")

    fun isSiteHost(host: String?): Boolean = host.equals(HOST, ignoreCase = true)

    fun isPrismeHost(host: String?): Boolean = host.equals(PRISME, ignoreCase = true)

    /** Une page de Prisme où la fenêtre peut aller : Point dossiers et le retour du login Access. */
    fun isPrismeNav(path: String?): Boolean {
        val p = if (path.isNullOrEmpty()) "/" else path
        if (!isCleanPath(p)) return false
        return p in PRISME_NAV_EXACT || PRISME_NAV_PREFIXES.any { p.startsWith(it) }
    }

    /** Le Retour d'Android remonte l'historique de la page sur Notes et sur Point dossiers (revenir à Notes). */
    fun canGoBackOn(pageHost: String?): Boolean = isSiteHost(pageHost) || isPrismeHost(pageHost)

    fun isLoginHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val h = host.lowercase()
        return LOGIN_HOSTS.any { h == it || h.endsWith(".$it") }
    }

    /** Un chemin propre : absolu, sans « . » ni « .. », sans point, barre ou antislash encodés, sans « // ». */
    fun isCleanPath(path: String?): Boolean {
        if (path == null || !path.startsWith("/")) return false
        val low = path.lowercase()
        if ('\\' in path || "//" in path || "%2e" in low || "%2f" in low || "%5c" in low) return false
        return path.split('/').none { it == "." || it == ".." }
    }

    /**
     * La fenêtre (ou le cadre « Dossiers ») peut-elle aller là ? Notes (tout le site), Point dossiers de Prisme et le
     * login Access ; sinon le lien s'ouvre dans le navigateur.
     */
    fun canNavigate(scheme: String?, host: String?, path: String?): Boolean {
        if (!scheme.equals("https", ignoreCase = true)) return false
        if (isLoginHost(host)) return true
        if (isPrismeHost(host)) return isPrismeNav(path)
        if (!isSiteHost(host)) return false
        return isCleanPath(if (path.isNullOrEmpty()) "/" else path)
    }

    /**
     * La page affichée (`pageHost`) peut-elle charger cette adresse ? Notes charge son propre site et, dans le cadre
     * « Dossiers », Prisme (sa CSP le dit aussi : `frame-src`) ; le login Cloudflare charge ce qu'il veut.
     */
    fun canLoad(pageHost: String?, scheme: String?, host: String?, path: String?): Boolean {
        if (!scheme.equals("https", ignoreCase = true)) return false
        if (isSiteHost(host)) return isCleanPath(if (path.isNullOrEmpty()) "/" else path)
        if (isPrismeHost(host) && (isSiteHost(pageHost) || isPrismeHost(pageHost))) return isCleanPath(if (path.isNullOrEmpty()) "/" else path)
        if (isLoginHost(host)) return true
        return isLoginHost(pageHost)
    }

    // ---------- le glissé du doigt sur Point dossiers ----------

    /**
     * Un glissé fait SUR Point dossiers (le cadre de Prisme dans l'onglet Dossiers) n'arrive pas à la page Notes : il
     * part à Prisme. L'app voit tous les gestes : elle reconnaît le glissé avec les mêmes seuils que la page (`swipe`
     * de app.js : moins de 800 ms, 70 px de côté au moins et deux fois plus que de haut, ni depuis les bords, à 24 px,
     * où Android a son geste Retour) et le passe à la page, qui décide (`notesNativeSwipe`). Mesures en dp = px CSS.
     * Rend 1 (l'onglet de droite : doigt vers la gauche), -1 (vers la droite) ou 0 (pas un glissé).
     */
    fun swipeDir(startX: Float, dx: Float, dy: Float, dtMs: Long, width: Float): Int {
        if (dtMs > 800 || startX < 24 || startX > width - 24) return 0
        if (Math.abs(dx) < 70 || Math.abs(dx) < 2 * Math.abs(dy)) return 0
        return if (dx < 0) 1 else -1
    }

    // ---------- les fichiers : <input type="file" accept=… capture=…> ----------

    fun acceptList(types: Array<String>?): List<String> =
        (types ?: emptyArray()).flatMap { it.split(',') }.map { it.trim().lowercase() }.filter { it.isNotEmpty() }

    private fun isImageType(t: String) = t.startsWith("image/") || t in IMAGE_EXT

    fun imagesOnly(accept: List<String>): Boolean = accept.isNotEmpty() && accept.all { isImageType(it) }

    /** Le champ accepte au moins une image : l'appareil photo est proposé à côté des fichiers. Rien de précisé = tout. */
    fun acceptsImages(accept: List<String>): Boolean = accept.isEmpty() || accept.any { isImageType(it) }

    fun cameraDirect(accept: List<String>, capture: Boolean): Boolean = capture && imagesOnly(accept)

    /** Le type demandé au sélecteur d'Android : les images pour un champ d'images, sinon tout (l'import Keep : un .zip). */
    fun pickerMime(accept: List<String>): String = if (imagesOnly(accept)) "image/*" else "*/*"

    fun pickResult(chosen: List<String>, photo: String?, photoBytes: Long): List<String> = when {
        chosen.isNotEmpty() -> chosen
        photo != null && photoBytes > 0 -> listOf(photo)
        else -> emptyList()
    }

    fun photoName(now: Long, k: Int = 0): String {
        val s = Instant.ofEpochMilli(now).atZone(ZONE).format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
        return if (k > 0) "photo-$s-$k.jpg" else "photo-$s.jpg"
    }

    fun photoFile(root: File, name: String?): File? {
        if (name == null || !PHOTO_RE.matches(name)) return null
        val f = File(root, name)
        val rootC = root.canonicalFile.path + File.separator
        return if (f.canonicalFile.path.startsWith(rootC)) f else null
    }

    // ---------- « Partager → Notes » ----------

    const val SHARE_TEXT_MAX = 20_000
    /** Comme le share_target de la webapp : 20 photos au plus ; 15 Mo chacune (la limite du serveur pour une photo). */
    const val SHARE_FILES_MAX = 20
    const val SHARE_FILE_BYTES = 15L * 1024 * 1024

    private fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    /**
     * Un partage SANS photo → la page /partager de la webapp, par sa forme GET (title, text ; elle les assemble comme
     * le service worker). Coupé à SHARE_TEXT_MAX caractères.
     */
    fun shareUrl(site: String, title: String?, text: String?): String {
        val parts = ArrayList<String>()
        title?.trim()?.take(500)?.takeIf { it.isNotEmpty() }?.let { parts.add("title=" + enc(it)) }
        text?.replace("\r\n", "\n")?.trim()?.take(SHARE_TEXT_MAX)?.takeIf { it.isNotEmpty() }?.let { parts.add("text=" + enc(it)) }
        return site + "/partager" + if (parts.isEmpty()) "" else "?" + parts.joinToString("&")
    }

    /** Un type d'image accepté au partage (ce que le serveur sait relire : JPEG, PNG, WebP, GIF ; la page réduit le reste). */
    fun shareMime(mime: String?): String? {
        val m = mime?.lowercase()?.substringBefore(';')?.trim() ?: return null
        return if (m.startsWith("image/") && m.length < 60) m else null
    }

    /** Le nom donné à une photo partagée : sans chemin, sans caractère douteux, 80 caractères au plus. */
    fun shareName(name: String?, k: Int, mime: String): String {
        val clean = (name ?: "").substringAfterLast('/').replace(Regex("[^A-Za-z0-9._ -]"), "_").trim().take(80)
        if (clean.isNotEmpty() && clean != "." && clean != "..") return clean
        val ext = when (mime) { "image/png" -> "png"; "image/webp" -> "webp"; "image/gif" -> "gif"; else -> "jpg" }
        return "photo-${k + 1}.$ext"
    }

    // ---------- enregistrer un fichier de la page (.md, photo, export) ----------

    /** Un nom de fichier sûr pour Téléchargements. */
    fun downloadName(name: String?): String {
        val clean = (name ?: "").substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[\\u0000-\\u001f<>:\"|?*]"), "_").trim().trimStart('.').take(120)
        return clean.ifEmpty { "notes" }
    }

    /** Le plafond d'un fichier passé par le pont (base64 en mémoire). */
    const val SAVE_MAX_BYTES = 200L * 1024 * 1024

    // ---------- les versions ----------

    fun isNewer(latestCode: Int, installedCode: Int): Boolean = latestCode > installedCode

    fun shouldPrompt(latestCode: Int, installedCode: Int, promptedCode: Int, promptedAt: Long, now: Long): Boolean =
        isNewer(latestCode, installedCode) && (promptedCode != latestCode || now - promptedAt >= DAY_MS)

    /** Une APK publiée par ce dépôt, en HTTPS, et rien d'autre. */
    fun isReleaseApk(url: String?): Boolean =
        url != null && url.startsWith(RELEASES) && url.endsWith(".apk") && isCleanPath(url.removePrefix("https://github.com"))
}
