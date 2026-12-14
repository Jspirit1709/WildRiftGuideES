package com.riftwise.app.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.DamageType
import com.riftwise.app.data.model.Lane

data class Txt(val th: String, val en: String) {
  fun of(lang: AppLanguage): String = if (lang == AppLanguage.EN) en else th
}

val LocalLang = staticCompositionLocalOf { AppLanguage.TH }

@Composable
@ReadOnlyComposable
fun tr(th: String, en: String): String = if (LocalLang.current == AppLanguage.EN) en else th

@Composable @ReadOnlyComposable fun Txt.t(): String = of(LocalLang.current)

@Composable @ReadOnlyComposable fun Lane.label(): String = tr(labelTh, labelEn)

@Composable @ReadOnlyComposable fun ChampionRole.label(): String = tr(labelTh, labelEn)

@Composable @ReadOnlyComposable fun DamageType.label(): String = tr(labelTh, labelEn)
