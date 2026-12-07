package com.example.domain.model

enum class AppIconStyle(
  val id: String,
  val displayName: String,
  val subtitle: String,
  val aliasClassName: String,
) {
  OBSIDIAN(
    id = "obsidian",
    displayName = "Obsidian Dual",
    subtitle = "Bitget × Bitunix clásico",
    aliasClassName = "com.example.LauncherObsidian",
  ),
  CYBER_SPLIT(
    id = "split",
    displayName = "Cyber Split",
    subtitle = "Diagonal dúo contraste",
    aliasClassName = "com.example.LauncherSplit",
  ),
  AURORA_LIGHT(
    id = "light",
    displayName = "Aurora Light",
    subtitle = "Claro minimalista",
    aliasClassName = "com.example.LauncherLight",
  ),
  AMOLED_NEON(
    id = "amoled",
    displayName = "AMOLED Neón",
    subtitle = "Trazo eléctrico puro",
    aliasClassName = "com.example.LauncherAmoled",
  );

  companion object {
    val DEFAULT: AppIconStyle = OBSIDIAN

    fun fromId(id: String?): AppIconStyle = entries.firstOrNull { it.id == id } ?: DEFAULT
  }
}
