package com.lamz.domain.model

enum class BuildEnv {
    DEV,
    QA,
    RELEASE;

    val isDev: Boolean get() = this == DEV
    val isQa: Boolean get() = this == QA
    val isRelease: Boolean get() = this == RELEASE
    val isNonProd: Boolean get() = this != RELEASE

    companion object {
        fun fromRaw(raw: String?): BuildEnv =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RELEASE
    }
}
