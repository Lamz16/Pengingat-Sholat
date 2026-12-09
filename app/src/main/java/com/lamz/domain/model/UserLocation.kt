package com.lamz.domain.model

data class UserLocation(
    val province: String,
    val city: String,
) {
    val displayLabel: String
        get() = "$city, $province"
}
