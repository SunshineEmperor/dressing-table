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
    val expiryDate: String,          // 未开封到期日
    val productionDate: String,
    val shelfLifeMonths: Int,
    val expiryInputType: Int,
    val photoPath: String,
    val createdAt: Long,

    // ↓ v3 新增
    val status: Int = STATUS_SEALED, // 仅「按状态管理」使用
    val openedDate: String = ""      // 开封日期 yyyy-MM-dd，空=未开封
) {
    companion object {
        const val STATUS_SEALED = 0   // 未开封
        const val STATUS_OPENED = 1   // 已开封
        const val STATUS_USED_UP = 2  // 已用完
    }
}
