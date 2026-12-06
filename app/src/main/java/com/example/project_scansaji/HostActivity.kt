package com.example.project_scansaji

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import androidx.core.view.WindowCompat
import android.view.View
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/** Layar utama staf: empat tab (Pesanan, Menu, Meja & QR, Akun) dan pemantau pesanan baru (badge, bunyi, snackbar). */
class HostActivity : AppCompatActivity() {
    companion object {
        private const val CHANNEL_ORDERS = "scansaji_new_orders"
        private const val NOTIFICATION_ID_ORDERS = 2001
    }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* izin dapat ditolak; aplikasi tetap berjalan */ }

    private lateinit var nav: BottomNavigationView
    private lateinit var progress: ProgressBar
    private var newOrdersListener: ListenerRegistration? = null
    private var accessOk = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_host)
        findViewById<View>(R.id.root).applySystemBarsPadding()
        // Ikon status bar gelap di mode terang, putih di mode gelap.
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.isAppearanceLightStatusBars = !ThemeManager.isDark(this)
        nav = findViewById(R.id.bottomNav)
        progress = findViewById(R.id.progressBar)

        val user = FirebaseAuth.getInstance().currentUser
        if (user == null || user.isAnonymous) {
            backToLogin()
            return
        }

        // Pemeriksaan ulang akses. Pengamanan sebenarnya tetap ada di Firestore rules.
        RoleRouter.fetchProfile(
            onSuccess = { profile ->
                if (isFinishing || isDestroyed) return@fetchProfile
                if (profile == null || !profile.canAccess) {
                    FirebaseAuth.getInstance().signOut()
                    backToLogin()
                } else {
                    setupNavigation(savedInstanceState == null)
                }
            },
            onError = { e ->
                if (isFinishing || isDestroyed) return@fetchProfile
                Toast.makeText(this, Errors.message(this, e), Toast.LENGTH_LONG).show()
                backToLogin()
            }
        )
    }

    private fun setupNavigation(firstLaunch: Boolean) {
        accessOk = true
        createNotificationChannel()
        requestNotificationPermissionIfNeeded()
        watchNewOrders()
        progress.visibility = View.GONE
        nav.visibility = View.VISIBLE
        nav.setOnItemSelectedListener { menuItem ->
            val fragment: Fragment = when (menuItem.itemId) {
                R.id.nav_orders -> OrdersFragment()
                R.id.nav_menu -> MenuFragment()
                R.id.nav_tables -> TablesFragment()
                else -> AccountFragment()
            }
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit()
            true
        }
        if (firstLaunch) nav.selectedItemId = R.id.nav_orders
    }

    override fun onStart() {
        super.onStart()
        if (accessOk && newOrdersListener == null) watchNewOrders()
    }

    override fun onStop() {
        super.onStop()
        newOrdersListener?.remove()
        newOrdersListener = null
    }

    /**
     * Memantau pesanan berstatus "baru" selama aplikasi terbuka. Badge pada tab Pesanan menunjukkan
     * jumlahnya; pesanan yang masuk setelah pemantauan dimulai memunculkan bunyi dan snackbar.
     */
    private fun watchNewOrders() {
        if (newOrdersListener != null) return
        var known: Set<String>? = null
        newOrdersListener = FirebaseFirestore.getInstance().collection("orders")
            .whereEqualTo("status", OrderStatus.NEW)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null || isFinishing || isDestroyed) return@addSnapshotListener
                // Pesanan online baru dihitung setelah lunas; pesanan kasir langsung dihitung.
                val confirmed = snap.documents.map { Order.from(it) }.filter { it.isConfirmed }
                updateOrdersBadge(confirmed.size)
                val previous = known
                known = confirmed.map { it.id }.toSet()
                if (previous == null) return@addSnapshotListener // snapshot pertama: hanya badge, tanpa bunyi
                val fresh = confirmed.filter { it.id !in previous }
                if (fresh.isNotEmpty()) alertNewOrders(fresh)
            }
    }

    /** Badge jumlah pesanan baru pada tab Pesanan; disembunyikan bila tidak ada. */
    private fun updateOrdersBadge(count: Int) {
        if (count > 0) {
            nav.getOrCreateBadge(R.id.nav_orders).apply {
                isVisible = true
                number = count
            }
        } else {
            nav.removeBadge(R.id.nav_orders)
        }
    }

    private fun alertNewOrders(orders: List<Order>) {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(applicationContext, uri)?.play()
        } catch (_: Exception) {
            // Bunyi gagal tidak boleh mengganggu aplikasi.
        }
        val text = if (orders.size == 1) {
            getString(R.string.new_order_alert, orders[0].tableNumber, orders[0].customerName)
        } else {
            getString(R.string.new_orders_alert, orders.size)
        }
        showNewOrderNotification(text)
        Snackbar.make(findViewById(R.id.root), text, Snackbar.LENGTH_LONG)
            .setAnchorView(nav)
            .setAction(R.string.alert_view) { nav.selectedItemId = R.id.nav_orders }
            .show()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ORDERS,
                getString(R.string.notification_channel_orders),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.notification_channel_orders_description)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun showNewOrderNotification(message: String) {
        // Android 13+ mensyaratkan izin runtime. Jika ditolak, snackbar dan bunyi tetap berjalan.
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val openIntent = Intent(this, HostActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ORDERS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(getString(R.string.notification_new_order_title))
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID_ORDERS, notification)
        } catch (_: SecurityException) {
            // Jika izin berubah/dicabut saat runtime, jangan hentikan aplikasi.
        }
    }

    private fun backToLogin() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
