package com.riftwise.app.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.riftwise.app.data.model.ChampionRole
import com.riftwise.app.data.model.DamageType
import com.riftwise.app.data.model.Lane

@Composable
@ReadOnlyComposable
fun tr(es: String, en: String): String = es

@Composable @ReadOnlyComposable fun Lane.label(): String = labelES

@Composable @ReadOnlyComposable fun ChampionRole.label(): String = labelES

@Composable @ReadOnlyComposable fun DamageType.label(): String = labelES
