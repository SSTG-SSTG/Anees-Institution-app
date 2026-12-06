package com.sstg.aneesinstitution.data

data class UserEntity(
    val username: String,
    val password: String,
    val role: String // "owner" or "staff"
)
