package com.crunchy.cero.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ExchangeRates")
data class ExchangeRate(
    @PrimaryKey val currency: String,
    val perEur: Double,
    val fetchedAt: Long,
)
