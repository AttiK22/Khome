package com.kiptv.home

import android.app.Application
import com.kiptv.home.apps.AppsRepository
import com.kiptv.home.apps.BannerStore
import com.kiptv.home.data.Prefs
import com.kiptv.home.shelf.DirectShelf
import com.kiptv.home.shelf.ShelfImages
import com.kiptv.home.shelf.ShelfRepository
import com.kiptv.home.system.NetworkStatus

/**
 * The few long-lived objects of KHome, created once and by hand (no injection library:
 * the Home is always in memory and every dependency is weighed against that).
 */
class KHomeApp : Application() {
    lateinit var prefs: Prefs
        private set
    lateinit var apps: AppsRepository
        private set
    lateinit var banners: BannerStore
        private set
    lateinit var home: HomeModel
        private set
    lateinit var directShelf: DirectShelf
        private set
    lateinit var shelf: ShelfRepository
        private set
    lateinit var shelfImages: ShelfImages
        private set
    lateinit var network: NetworkStatus
        private set
    /** The site APK's own updates (inert in every other build). */
    lateinit var updates: com.kiptv.home.update.UpdateManager
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        banners = BannerStore(this)
        apps = AppsRepository(this).also { it.start() }
        home = HomeModel(apps, prefs)
        directShelf = DirectShelf.get(this)
        shelf = ShelfRepository(this, directShelf)
        shelfImages = ShelfImages(this)
        network = NetworkStatus(this)
        updates = com.kiptv.home.update.UpdateManager(this)
        com.kiptv.home.system.BootApp.listen(this)
    }
}
