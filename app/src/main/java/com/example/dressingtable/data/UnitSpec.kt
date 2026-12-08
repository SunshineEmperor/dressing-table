package com.example.dressingtable.data

object UnitSpec {
    // 购买单位 → 该单位下合法的规格单位列表
    private val map: Map<String, List<String>> = mapOf(
        "瓶" to listOf("ml", "g"),
        "支" to listOf("ml", "g"),
        "管" to listOf("ml", "g"),
        "盒" to listOf("片", "条", "枚", "颗", "支"),
        "袋" to listOf("片", "条", "枚", "颗", "g"),
        "块" to listOf("g"),
        "套" to listOf("件"),
        "片" to listOf("ml", "g"),   // 浸液式面膜可能带毫升
        "条" to listOf("g"),         // 安条/条状皂
        "枚" to listOf(),            // 美妆蛋等，本身即计数，无二级规格
        "颗" to listOf(),
        "次" to listOf(),
        "ml" to listOf(),
        "g"  to listOf()
    )

    fun specUnitsFor(purchaseUnit: String): List<String> =
        map[purchaseUnit] ?: emptyList()

    /** 是否需要在录入时额外选规格单位 */
    fun needsSpecPicker(purchaseUnit: String): Boolean =
        (map[purchaseUnit]?.size ?: 0) > 1
}
