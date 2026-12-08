package com.gasodoapp.gasodo.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.gasodoapp.gasodo.core.database.BaseColumns
import com.gasodoapp.gasodo.core.enums.PaymentMethod
import java.math.BigDecimal
import java.util.UUID

/**
 * Room entity for maintenance/service events.
 */
@Entity(
    tableName = "maintenance_events",
    foreignKeys = [
        ForeignKey(
            entity = SavedLocation::class,
            parentColumns = ["id"],
            childColumns = ["saved_location_id"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = Car::class,
            parentColumns = ["id"],
            childColumns = ["car_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("saved_location_id"), Index("car_id")]
)
data class MaintenanceEvent(
    @PrimaryKey @ColumnInfo("event_id") var id: UUID = UUID.randomUUID(),
    @Embedded val base: BaseColumns,

    @ColumnInfo("total_cost") val totalCost: BigDecimal?,
    @ColumnInfo("payment_method") val paymentMethod: PaymentMethod?
)
