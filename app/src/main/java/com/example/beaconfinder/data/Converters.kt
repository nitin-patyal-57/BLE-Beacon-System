package com.example.beaconfinder.data

import androidx.room.TypeConverter
import com.example.beaconfinder.model.BeaconType

class Converters {
    @TypeConverter
    fun fromBeaconType(type: BeaconType): String = type.name

    @TypeConverter
    fun toBeaconType(value: String): BeaconType = BeaconType.valueOf(value)
}
