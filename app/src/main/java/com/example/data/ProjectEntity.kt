package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val appName: String,
    val packageName: String,
    val versionName: String = "1.0.0",
    val versionCode: Int = 1,
    val developerName: String = "",
    val developerEmail: String = "",
    val websiteUrl: String = "https://example.com",
    val isLocalMode: Boolean = false, // false for URL, true for local HTML files
    
    // Theme Colors (Hex strings)
    val themeColor: String = "#3F51B5",
    val statusBarColor: String = "#303F9F",
    val navigationBarColor: String = "#212121",
    
    // Config & Feature Flags
    val customUserAgent: String = "",
    val desktopMode: Boolean = false,
    val fullscreenMode: Boolean = false,
    val orientation: String = "unspecified", // unspecified, portrait, landscape
    val keepScreenOn: Boolean = false,
    val pullToRefresh: Boolean = true,
    val zoomControl: Boolean = true,
    val loadingAnimation: String = "spinner", // spinner, linear, none
    val appIconUrl: String = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=200&auto=format&fit=crop",
    val splashLogoUrl: String = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=200&auto=format&fit=crop",
    
    // HTML templates (or stored in resource file table)
    val offlinePage: String = "<html><body style='text-align:center;padding:50px;font-family:sans-serif;'><h1>Offline</h1><p>You are currently offline. Please check your internet connection.</p></body></html>",
    val errorPage: String = "<html><body style='text-align:center;padding:50px;font-family:sans-serif;'><h1>404 Error</h1><p>The requested page could not be found.</p></body></html>",
    val maintenancePage: String = "<html><body style='text-align:center;padding:50px;font-family:sans-serif;'><h1>Under Maintenance</h1><p>We are updating our app. Please check back later.</p></body></html>",
    
    // Permissions (Comma-separated or JSON list of enabled permissions)
    val permissions: String = "INTERNET,ACCESS_NETWORK_STATE",
    
    // Ad Manager Settings
    val adsEnabled: Boolean = false,
    val adBannerId: String = "ca-app-pub-3940256099942544/6300978111",
    val adInterstitialId: String = "ca-app-pub-3940256099942544/1033173712",
    val adRewardedId: String = "ca-app-pub-3940256099942544/5224354917",
    val adFrequency: Int = 5, // minutes between interstitials
    val adTestMode: Boolean = true,
    
    // Push Notification Dashboard Setup
    val pushPassword: String = "admin123",
    val pushAdminLogin: String = "admin",
    
    // Security Config
    val htmlObfuscation: Boolean = false,
    val assetEncryption: Boolean = false,
    val disableDebugging: Boolean = true,
    val disableScreenshots: Boolean = false,
    val appSignatureVerification: Boolean = false,
    
    // App Status
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastBuiltAt: Long = 0
)
