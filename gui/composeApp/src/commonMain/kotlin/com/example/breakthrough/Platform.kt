package com.example.breakthrough

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform