package kotlin.collections

import hu.aidstudio.promotion.ios.AccessMap

fun <K, V> LinkedHashMap(initialCapacity: Int, loadFactor: Float, accessOrder: Boolean): AccessMap<K, V> = AccessMap(initialCapacity, loadFactor, accessOrder)
