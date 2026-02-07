package com.gravitywell.game.data.datasource.local.room.converters

import androidx.room.TypeConverter
import com.gravitywell.game.domain.entity.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Room type converters for enum and complex types.
 */
class GameStatusConverter {
    @TypeConverter
    fun fromGameStatus(status: GameStatus): String = status.name

    @TypeConverter
    fun toGameStatus(value: String): GameStatus = enumValueOf<GameStatus>(value)
}

class GravityDirectionConverter {
    @TypeConverter
    fun fromGravityDirection(direction: GravityDirection): String = direction.name

    @TypeConverter
    fun toGravityDirection(value: String): GravityDirection = enumValueOf<GravityDirection>(value)
}

class GravityWellTypeConverter {
    @TypeConverter
    fun fromGravityWellType(type: GravityWellType): String = type.name

    @TypeConverter
    fun toGravityWellType(value: String): GravityWellType = enumValueOf<GravityWellType>(value)
}

class ObstacleTypeConverter {
    @TypeConverter
    fun fromObstacleType(type: ObstacleType): String = type.name

    @TypeConverter
    fun toObstacleType(value: String): ObstacleType = enumValueOf<ObstacleType>(value)
}
