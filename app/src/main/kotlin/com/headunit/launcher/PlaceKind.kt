package com.headunit.launcher

/** What a search result is: a shop or other place to visit, an address, or a town, and which sign goes with it. */
object PlaceKind {
    const val SHOP = "shop"; const val ADDRESS = "address"; const val TOWN = "town"
    private val NUMBER_AT_END = Regex("^\\p{L}.*\\s\\d+\\s?[a-zA-Z]?$")

    /** [cat]: what the search service said, or blank; then it's told from the [name] and what's under it. */
    fun group(cat: String, name: String, sub: String, addressKey: String, onStreet: Boolean): String = when {
        cat.startsWith("poi") -> SHOP
        cat == ADDRESS || cat == TOWN -> cat
        addressKey.isNotEmpty() || onStreet || NUMBER_AT_END.containsMatchIn(name.trim()) -> ADDRESS
        sub.none { it.isDigit() } && sub.count { it == ',' } <= 1 -> TOWN
        else -> SHOP
    }

    /** Mapbox's feature_type. */
    fun mapbox(type: String, categories: String): String = when (type) {
        "poi", "category", "brand" -> "poi:$categories"
        "address", "street", "secondary_address", "block", "postcode" -> ADDRESS
        "" -> ""
        else -> TOWN
    }

    /** OpenStreetMap's key and value ("shop", "bakery"). */
    fun osm(key: String, value: String): String = when (key) {
        "" -> ""
        "place" -> if (value == "house") ADDRESS else TOWN
        "boundary" -> TOWN
        "highway" -> ADDRESS
        "building" -> if (value == "yes" || value == "house" || value == "residential" || value == "apartments") ADDRESS else "poi:$value"
        else -> "poi:$value"
    }

    /** Which of the app's signs suits [cat] ("poi:restaurant,food"): the name of a find button's kind, or "" for none of them. */
    fun sign(cat: String): String {
        val s = cat.substringAfter("poi:", "").lowercase()
        fun has(vararg w: String) = w.any { it in s }
        return when {
            s.isEmpty() -> ""
            has("charging", "electric_vehicle") -> "charging"
            has("gas_station", "petrol", "fuel") -> "fuel"
            has("parking") -> "parking"
            has("restaurant", "fast_food", "bistro", "food_court", "pizzeria") -> "food"
            has("cafe", "coffee", "bakery", "ice_cream", "confectionery") -> "coffee"
            has("toilet") -> "toilets"
            has("pharmac", "hospital", "doctor", "clinic", "dentist", "health") -> "doctor"
            has("school", "universit", "college", "kindergarten") -> "school"
            has("gym", "fitness", "sport", "stadium", "swimming") -> "sport"
            has("beach") -> "beach"
            has("park", "garden", "forest", "lake", "nature", "viewpoint", "peak") -> "park"
            has("car_", "automotive", "repair") -> "car"
            else -> ""
        }
    }
}
