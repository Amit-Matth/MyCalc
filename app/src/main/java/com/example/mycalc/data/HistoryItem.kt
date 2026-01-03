package com.example.mycalc.data

import kotlinx.serialization.Serializable

@Serializable
data class HistoryItem(val expression: String, val result: String)