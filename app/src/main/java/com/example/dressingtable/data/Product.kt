package com.example.dressingtable.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "products",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("categoryId")]
)
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val brand: String,
    val name: String,
    val quantity: Int,
    val specAmount: Double,
    val note: String,
    val price: Double,
    val expiryDate: String,
    val productionDate: String,
    val shelfLifeMonths: Int,
    val expiryInputType: Int,
    val photoPath: String,
    val createdAt: Long
)
