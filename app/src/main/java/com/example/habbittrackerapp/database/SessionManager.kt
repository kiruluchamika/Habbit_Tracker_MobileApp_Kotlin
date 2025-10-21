package com.example.habbittrackerapp.database

import android.content.Context

class SessionManager(ctx: Context) {
    private val sp = ctx.getSharedPreferences("digicare_auth", Context.MODE_PRIVATE)
    fun currentUserEmail(): String? = sp.getString("user_email", null)
}
