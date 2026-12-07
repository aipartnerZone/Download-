package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DownloadEntity::class, ConnectedPlatformEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
    abstract fun platformDao(): PlatformDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "download_zone.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        val defaultSupportedPlatforms: List<ConnectedPlatformEntity> = listOf(
            ConnectedPlatformEntity(
                id = "youtube",
                name = "YouTube",
                category = "Video Platform",
                hostPattern = "youtube.com",
                shortDescription = "Connect to save videos you own or open-licensed creator exports shared directly to Download Zone.",
                permissionExplanation = "Uses Android Share Sheet & authorized direct links only. Never bypasses DRM or private restrictions.",
                authorizedMethodNote = "Only supports user-owned or permitted direct media downloads.",
                isConnected = true,
                accountLabel = "Share Sheet Ready",
                connectedAt = System.currentTimeMillis()
            ),
            ConnectedPlatformEntity(
                id = "instagram",
                name = "Instagram",
                category = "Social Media",
                hostPattern = "instagram.com",
                shortDescription = "Quickly receive shared links for your own reels and authorized creator clips.",
                permissionExplanation = "No account login or private scraping. Only processes links you explicitly share.",
                authorizedMethodNote = "Respects creator privacy and platform download permissions."
            ),
            ConnectedPlatformEntity(
                id = "facebook",
                name = "Facebook",
                category = "Social Media",
                hostPattern = "facebook.com",
                shortDescription = "Save authorized videos and personal media exports shared via Share Intent.",
                permissionExplanation = "Zero background access. Only active when you paste or share a link.",
                authorizedMethodNote = "Only downloads permitted direct media streams."
            ),
            ConnectedPlatformEntity(
                id = "tiktok",
                name = "TikTok",
                category = "Short Video",
                hostPattern = "tiktok.com",
                shortDescription = "Save your own creator clips and download-enabled short videos cleanly.",
                permissionExplanation = "Uses official Share Sheet handoff with zero invasive device permissions.",
                authorizedMethodNote = "Respects creator download toggles and access rules.",
                isConnected = true,
                accountLabel = "Share Sheet Ready",
                connectedAt = System.currentTimeMillis()
            ),
            ConnectedPlatformEntity(
                id = "whatsapp",
                name = "WhatsApp",
                category = "Messaging",
                hostPattern = "whatsapp.com",
                shortDescription = "Organize authorized video links and shared clips directly inside Download Zone.",
                permissionExplanation = "Never reads private messages or contacts. Only receives items you explicitly share.",
                authorizedMethodNote = "Works strictly via Android's official Share Intent."
            ),
            ConnectedPlatformEntity(
                id = "twitter",
                name = "Twitter / X",
                category = "Social Media",
                hostPattern = "x.com",
                shortDescription = "Handle direct authorized video links shared from your X feed.",
                permissionExplanation = "Read-only link handoff. No credentials or unnecessary permissions requested.",
                authorizedMethodNote = "Validates direct HTTPS video files before saving."
            ),
            ConnectedPlatformEntity(
                id = "telegram",
                name = "Telegram",
                category = "Messaging",
                hostPattern = "t.me",
                shortDescription = "Receive authorized direct video URLs shared from your Telegram channels.",
                permissionExplanation = "No chat access requested. Works exclusively on links you paste or share.",
                authorizedMethodNote = "Supports resumable HTTPS direct video files."
            ),
            ConnectedPlatformEntity(
                id = "pinterest",
                name = "Pinterest",
                category = "Inspiration",
                hostPattern = "pinterest.com",
                shortDescription = "Save creator-permitted video pins and direct creative references locally.",
                permissionExplanation = "Zero unnecessary permissions. Only inspects the exact HTTPS URL you choose.",
                authorizedMethodNote = "Strictly honors content ownership and direct access."
            )
        )
    }
}
