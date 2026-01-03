package com.example.mycalc.data

import kotlinx.serialization.Serializable

@Serializable
data class VaultFile(val name: String, val path: String, val category: String)