package com.mge.radiohorizon.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.mge.radiohorizon.ui.screens.RadioStation

@Entity(tableName = "listening_history")
data class HistoryEntity(
    @PrimaryKey val stationuuid: String,
    val name: String,
    val tags: String,
    val urlRaw: String,
    val lat: Float?,
    val lng: Float?,
    val language: String?,
    val country: String?,
    val timestamp: Long = System.currentTimeMillis()
)

fun HistoryEntity.toRadioStation() = RadioStation(
    stationuuid = stationuuid,
    name = name,
    tags = tags,
    urlRaw = urlRaw,
    lat = lat,
    lng = lng,
    language = language,
    country = country
)

fun RadioStation.toHistoryEntity() = HistoryEntity(
    stationuuid = stationuuid,
    name = name,
    tags = tags,
    urlRaw = urlRaw,
    lat = lat,
    lng = lng,
    language = language,
    country = country,
    timestamp = System.currentTimeMillis()
)
