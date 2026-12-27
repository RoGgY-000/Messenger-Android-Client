package com.example.messenger.web.dto

import com.google.gson.annotations.SerializedName

data class ValidationErrorResponse(
    @SerializedName("title") val title: String,
    @SerializedName("status") val status: Int,
    @SerializedName("errors") val errors: Map<String, List<String>>?
)
