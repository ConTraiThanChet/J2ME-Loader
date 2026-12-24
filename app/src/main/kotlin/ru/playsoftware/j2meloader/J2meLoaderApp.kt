package ru.playsoftware.j2meloader

import android.content.Context
import android.os.Build
import androidx.preference.PreferenceManager
import ru.playsoftware.j2meloader.data.db.AppDatabase
import ru.playsoftware.j2meloader.data.storage.BackupManager
import ru.playsoftware.j2meloader.data.storage.EmulatorStorage
import ru.playsoftware.j2meloader.data.storage.JarInstaller
import ru.playsoftware.j2meloader.data.storage.PreferencesRepository
import ru.playsoftware.j2meloader.util.Constants

/**
 * Application of the Mokia UI on top of the J2ME core: [EmulatorApplication] provides
 * the context holder and crash handling the emulator needs.
 */
class J2meLoaderApp : EmulatorApplication() {
    lateinit var storage: EmulatorStorage
        private set
    lateinit var database: AppDatabase
        private set
    lateinit var preferences: PreferencesRepository
        private set
    lateinit var installer: JarInstaller
        private set
    lateinit var backupManager: BackupManager
        private set

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        // Must run before the core reads its work dir: on legacy storage (Android 10 and older)
        // default to the app-specific external dir, which needs no storage permission.
        val sp = PreferenceManager.getDefaultSharedPreferences(this)
        // Environment.isExternalStorageLegacy() needs the attached application and throws here,
        // so decide by API level: legacy storage only exists up to Android 10.
        val legacyStorage = Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q
        if (legacyStorage && sp.getString(Constants.PREF_EMULATOR_DIR, null) == null) {
            val dir = getExternalFilesDir(null) ?: filesDir
            sp.edit().putString(Constants.PREF_EMULATOR_DIR, dir.path).commit()
        }
    }

    override fun onCreate() {
        super.onCreate()
        // Secondary processes (":midlet" emulator, crash reporter) only need the core
        if (EmulatorApplication.getProcessName().contains(':')) return
        storage = EmulatorStorage(this)
        storage.prepareWorkDir()
        database = AppDatabase.getInstance(this)
        preferences = PreferencesRepository(this)
        installer = JarInstaller(this, storage, database.appItemDao())
        backupManager = BackupManager(this, storage, database)
    }
}
