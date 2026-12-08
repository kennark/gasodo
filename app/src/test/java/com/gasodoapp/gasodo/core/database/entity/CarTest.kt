package com.gasodoapp.gasodo.core.database.entity

import com.gasodoapp.gasodo.core.enums.FuelType
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

class CarTest {

    @Test
    fun `constructor with all parameters sets correct values`() {
        val id = UUID.randomUUID()
        val name = "Family Wagon"
        val make = "Volvo"
        val model = "V70"
        val fuelType = FuelType.DIESEL
        val purchaseDate = LocalDate.of(2021, 4, 30)
        val vin = "YV1BW123456789012"
        val licensePlate = "123 ABC"

        val car = Car(id, name, make, model, fuelType, purchaseDate, vin, licensePlate)

        assertThat(car.id).isEqualTo(id)
        assertThat(car.name).isEqualTo(name)
        assertThat(car.make).isEqualTo(make)
        assertThat(car.model).isEqualTo(model)
        assertThat(car.fuelType).isEqualTo(fuelType)
        assertThat(car.purchaseDate).isEqualTo(purchaseDate)
        assertThat(car.vin).isEqualTo(vin)
        assertThat(car.licensePlate).isEqualTo(licensePlate)
    }

    @Test
    fun `constructor with nullable fields handles null values`() {
        val car = Car(
            name = "Unknown Car",
            make = null,
            model = null,
            fuelType = null,
            purchaseDate = null,
            vin = null,
            licensePlate = null
        )

        assertThat(car.make).isNull()
        assertThat(car.model).isNull()
        assertThat(car.fuelType).isNull()
        assertThat(car.purchaseDate).isNull()
        assertThat(car.vin).isNull()
        assertThat(car.licensePlate).isNull()
    }

    @Test
    fun `equality works for identical cars`() {
        val id = UUID.randomUUID()
        val car1 = Car(id, "Commuter", "Toyota", "Corolla", FuelType.PETROL, null, null, null)
        val car2 = Car(id, "Commuter", "Toyota", "Corolla", FuelType.PETROL, null, null, null)

        assertThat(car2).isEqualTo(car1)
    }

    @Test
    fun `different cars are not equal`() {
        val car1 = Car(name = "Car A", make = "Toyota")
        val car2 = Car(name = "Car B", make = "Volvo")

        assertThat(car2).isNotEqualTo(car1)
    }

    @Test
    fun `default id is generated for each instance`() {
        val car1 = Car(name = "x")
        val car2 = Car(name = "x")

        assertThat(car1.id).isNotEqualTo(car2.id)
    }
}
