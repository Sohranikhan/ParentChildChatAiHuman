package com.example.fullchatwithtyping

import android.app.Application
import androidx.room.Room
import com.example.fullchatwithtyping.data.AppDatabase
import com.example.fullchatwithtyping.data.ChatMessageRepository
import com.example.fullchatwithtyping.data.RealChatRepository

class App : Application() {
    lateinit var chatMessageRepository: ChatMessageRepository
    lateinit var realChatMessageRepository: RealChatRepository

    override fun onCreate() {
        super.onCreate()

        val db = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "chat-database"
        )
            .fallbackToDestructiveMigration()
            .build()

        chatMessageRepository = ChatMessageRepository(db.chatMessageDao())
        realChatMessageRepository = RealChatRepository(db.realMessageDao())
    }
}
