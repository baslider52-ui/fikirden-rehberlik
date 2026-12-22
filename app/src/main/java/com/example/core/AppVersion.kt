package com.example.core

/**
 * Uygulama sürüm numarası yönetimi (biçim: vANA.ORTA.YAMA).
 *
 * Kurallar:
 * - İlk sürüm: v1.0.0
 * - YAMA (patch): 0..12 arası (12 sonrasında ORTA 1 artar, YAMA 0 olur)
 * - ORTA (minor): 0..21 arası (21.12 sonrasında ANA 1 artar, ORTA ve YAMA 0 olur)
 * - ANA (major): 1 ve üzeri tüm ana sürümlerde aynı kural geçerlidir.
 */
data class AppVersion(
    val major: Int,
    val minor: Int,
    val patch: Int
) : Comparable<AppVersion> {

    init {
        require(major >= MIN_MAJOR) {
            "Ana sürüm en az $MIN_MAJOR olmalıdır (girilen: $major)."
        }
        require(minor in 0..MAX_MINOR) {
            "Orta sürüm 0 ile $MAX_MINOR arasında olmalıdır (girilen: $minor)."
        }
        require(patch in 0..MAX_PATCH) {
            "Yama sürümü 0 ile $MAX_PATCH arasında olmalıdır (girilen: $patch)."
        }
    }

    /** Sürümü vANA.ORTA.YAMA biçiminde döndürür. */
    fun formatted(): String = "v$major.$minor.$patch"

    /** Bir sonraki sürüm numarasını hesaplar. */
    fun next(): AppVersion = when {
        patch < MAX_PATCH -> copy(patch = patch + 1)
        minor < MAX_MINOR -> copy(minor = minor + 1, patch = 0)
        else -> AppVersion(major = major + 1, minor = 0, patch = 0)
    }

    override fun toString(): String = formatted()

    override fun compareTo(other: AppVersion): Int {
        val majorCmp = major.compareTo(other.major)
        if (majorCmp != 0) return majorCmp
        val minorCmp = minor.compareTo(other.minor)
        if (minorCmp != 0) return minorCmp
        return patch.compareTo(other.patch)
    }

    companion object {
        const val MIN_MAJOR: Int = 1
        const val MAX_MINOR: Int = 21
        const val MAX_PATCH: Int = 12

        val INITIAL: AppVersion = AppVersion(major = 1, minor = 0, patch = 0)
        val CURRENT: AppVersion = INITIAL

        private val VERSION_REGEX = Regex("^v([1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)$")

        /**
         * "vANA.ORTA.YAMA" biçimindeki bir sürüm metnini [AppVersion] nesnesine dönüştürür.
         * Geçersiz biçim veya sınır dışı değerlerde [IllegalArgumentException] fırlatır.
         */
        fun parse(raw: String): AppVersion {
            val trimmed = raw.trim()
            val match = VERSION_REGEX.matchEntire(trimmed)
                ?: throw IllegalArgumentException(
                    "Geçersiz sürüm biçimi: '$raw'. Beklenen biçim: vANA.ORTA.YAMA"
                )
            val major = match.groupValues[1].toIntOrNull()
                ?: throw IllegalArgumentException("Ana sürüm sayısı geçersiz: '$raw'")
            val minor = match.groupValues[2].toIntOrNull()
                ?: throw IllegalArgumentException("Orta sürüm sayısı geçersiz: '$raw'")
            val patch = match.groupValues[3].toIntOrNull()
                ?: throw IllegalArgumentException("Yama sürüm sayısı geçersiz: '$raw'")
            return AppVersion(major = major, minor = minor, patch = patch)
        }

        /** Verilen sürüm metninden bir sonraki sürümü vANA.ORTA.YAMA biçiminde döndürür. */
        fun nextVersion(current: String): String = parse(current).next().formatted()
    }
}
