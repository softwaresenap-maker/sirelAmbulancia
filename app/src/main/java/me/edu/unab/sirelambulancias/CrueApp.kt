package me.edu.unab.sirelambulancias

import android.app.Application
import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import me.edu.unab.sirelambulancias.data.CrueRepository
import me.edu.unab.sirelambulancias.data.local.AppDatabase
import me.edu.unab.sirelambulancias.data.location.LocationClient
import me.edu.unab.sirelambulancias.data.remote.CrueApi
import org.osmdroid.config.Configuration
import java.io.File

class CrueApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        // Configuración de osmdroid (mapas OpenStreetMap, no requiere API key)
        Configuration.getInstance().apply {
            load(this@CrueApp, getSharedPreferences("osmdroid", MODE_PRIVATE))
            userAgentValue = packageName
            osmdroidBasePath = File(cacheDir, "osmdroid")
            osmdroidTileCache = File(osmdroidBasePath, "tiles")
        }
    }
}

/** Contenedor manual de dependencias. */
class AppContainer(context: Context) {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val locationClient: LocationClient by lazy { LocationClient(context) }

    val repository: CrueRepository by lazy {
        CrueRepository(
            api = CrueApi.crear(),
            db = AppDatabase.crear(context),
            firestore = FirebaseFirestore.getInstance(),
            applicationScope = applicationScope,
        )
    }
}
