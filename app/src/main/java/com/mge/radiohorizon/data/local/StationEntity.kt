package com.mge.radiohorizon.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_stations")
data class StationEntity(
    @PrimaryKey val stationuuid: String,
    val name: String,
    val tags: String,
    val urlRaw: String,
    val lat: Float?,
    val lng: Float?,
    val language: String?,
    val country: String?
)

fun StationEntity.toRadioStation() = com.mge.radiohorizon.ui.screens.RadioStation(
    stationuuid = stationuuid,
    name = name,
    tags = tags,
    urlRaw = urlRaw,
    lat = lat,
    lng = lng,
    language = language,
    country = country
)

fun com.mge.radiohorizon.ui.screens.RadioStation.toEntity() = StationEntity(
    stationuuid = stationuuid,
    name = name,
    tags = tags,
    urlRaw = urlRaw,
    lat = lat,
    lng = lng,
    language = language,
    country = country
)
