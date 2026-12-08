package com.example.dressingtable.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val unit: String,
    val trackingType: Int = 0,      // 0=按状态管理, 1=按数量管理
    val openShelfLifeDays: Int = 0  // 开封后保质期（天），0表示不适用
)
