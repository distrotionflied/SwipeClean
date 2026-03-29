package com.example.swipeclean

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.bumptech.glide.Glide
import com.example.swipeclean.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val vm: MainViewModel by viewModels()

    private val SWIPE_THRESHOLD = 250f
    private var touchStartX = 0f
    private var touchStartY = 0f

    private var exoPlayer: ExoPlayer? = null

    // ── Permission launcher ──────────────────────────────────────────────────
    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) vm.loadMedia()
        else showPermissionError()
    }

    // ── Trash review launcher ────────────────────────────────────────────────
    private val reviewLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val count = result.data?.getIntExtra(
                TrashReviewActivity.EXTRA_DELETED_COUNT, 0) ?: 0
            vm.onDeleteSuccess()       // clear list + reload media
            showToast("ลบ $count ไฟล์เรียบร้อยแล้ว ✅")
        }
    }

    // ── Lifecycle ────────────────────────────────────────────────────────────
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupObservers()
        setupSwipe()
        setupButtons()
        requestPermissions()
    }

    override fun onStop() {
        super.onStop()
        releasePlayer()
    }

    private fun releasePlayer() {
        exoPlayer?.release()
        exoPlayer = null
    }

    override fun onDestroy() {
        super.onDestroy()
        releasePlayer()
    }

    // ── Permissions ──────────────────────────────────────────────────────────
    private fun requestPermissions() {
        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
        else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)

        val allGranted = perms.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
        if (allGranted) vm.loadMedia() else permLauncher.launch(perms)
    }

    // ── Observers ────────────────────────────────────────────────────────────
    private fun setupObservers() {
        vm.isLoading.observe(this) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        }

        vm.mediaQueue.observe(this) {
            if (vm.isDone() && vm.isLoading.value == false) showDoneState()
            else refreshCard()
        }

        vm.keptCount.observe(this) {
            binding.tvKept.text = "✅ เก็บ: $it"
        }

        vm.trashedCount.observe(this) { count ->
            binding.tvTrashed.text = "🗑 ลบ: $count"
            // ปุ่มรีวิวแสดงทุกครั้งที่มีไฟล์ค้างอยู่ในถัง
            binding.btnReviewTrash.visibility = if (count > 0) View.VISIBLE else View.GONE
            binding.btnReviewTrash.text = "ดูไฟล์ที่จะลบ ($count)"
        }
    }

    // ── Card display ─────────────────────────────────────────────────────────
    private fun refreshCard() {
        closePlayer()                       // release video ก่อนเปลี่ยน card

        val item = vm.peekCurrent() ?: return

        binding.cardView.translationX = 0f
        binding.cardView.translationY = 0f
        binding.cardView.rotation     = 0f
        binding.cardView.alpha        = 1f
        binding.tvKeepLabel.alpha     = 0f
        binding.tvTrashLabel.alpha    = 0f
        binding.cardView.visibility   = View.VISIBLE
        binding.emptyState.visibility = View.GONE

        Glide.with(this).load(item.uri).centerCrop().into(binding.ivMedia)
        binding.ivMedia.visibility    = View.VISIBLE
        binding.ivPlayIcon.visibility = if (item.isVideo) View.VISIBLE else View.GONE
        binding.tvFileName.text = item.name
    }

    private fun showDoneState() {
        closePlayer()
        binding.cardView.visibility   = View.GONE
        binding.emptyState.visibility = View.VISIBLE
        binding.tvDoneSummary.text =
            "เก็บ ${vm.keptCount.value} ไฟล์  •  รอลบ ${vm.trashedCount.value} ไฟล์"
    }

    // ── Video Player ─────────────────────────────────────────────────────────
    private fun playVideo(item: MediaItem) {
        binding.ivMedia.visibility    = View.GONE
        binding.ivPlayIcon.visibility = View.GONE
        binding.playerView.visibility = View.VISIBLE
        binding.btnClosePlayer.visibility = View.VISIBLE

        exoPlayer?.release()
        exoPlayer = ExoPlayer.Builder(this).build().also { player ->
            binding.playerView.player = player
            player.setMediaItem(ExoMediaItem.fromUri(item.uri))
            player.prepare()
            player.play()
        }
    }

    private fun closePlayer() {
        exoPlayer?.release()
        exoPlayer = null
        if (::binding.isInitialized) {
            binding.playerView.player = null
            binding.playerView.visibility    = View.GONE
            binding.btnClosePlayer.visibility = View.GONE
            binding.ivMedia.visibility        = View.VISIBLE
        }
    }

    // ── Swipe gesture ────────────────────────────────────────────────────────
    private fun setupSwipe() {
        binding.cardView.setOnTouchListener { view, event ->
            // ถ้า player กำลังเล่นอยู่ ไม่ต้อง swipe
            if (binding.playerView.visibility == View.VISIBLE) return@setOnTouchListener false

            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    touchStartX = event.rawX - view.translationX
                    touchStartY = event.rawY - view.translationY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - touchStartX
                    val dy = event.rawY - touchStartY
                    view.translationX = dx
                    view.translationY = dy
                    view.rotation     = dx / 20f
                    val ratio = (dx / SWIPE_THRESHOLD).coerceIn(-1f, 1f)
                    if (ratio > 0) {
                        binding.tvKeepLabel.visibility = View.VISIBLE
                        binding.tvKeepLabel.alpha      = ratio
                        binding.tvTrashLabel.alpha     = 0f
                    } else {
                        binding.tvTrashLabel.visibility = View.VISIBLE
                        binding.tvTrashLabel.alpha      = -ratio
                        binding.tvKeepLabel.alpha       = 0f
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val dx = view.translationX
                    when {
                        dx >  SWIPE_THRESHOLD -> animateOut(keep = true)
                        dx < -SWIPE_THRESHOLD -> animateOut(keep = false)
                        else -> snapBack()
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun animateOut(keep: Boolean) {
        val targetX = if (keep) 1500f else -1500f
        binding.cardView.animate()
            .translationX(targetX).rotation(if (keep) 35f else -35f).alpha(0f)
            .setDuration(280)
            .withEndAction { if (keep) vm.keepCurrent() else vm.trashCurrent() }
            .start()
    }

    private fun snapBack() {
        binding.cardView.animate()
            .translationX(0f).translationY(0f).rotation(0f).setDuration(180)
            .withEndAction {
                binding.tvKeepLabel.alpha  = 0f
                binding.tvTrashLabel.alpha = 0f
            }.start()
    }

    // ── Buttons ──────────────────────────────────────────────────────────────
    private fun setupButtons() {
        binding.btnKeep.setOnClickListener  { animateOut(keep = true) }
        binding.btnTrash.setOnClickListener { animateOut(keep = false) }

        // ปุ่มเล่นวิดีโอ
        binding.ivPlayIcon.setOnClickListener {
            vm.peekCurrent()?.let { if (it.isVideo) playVideo(it) }
        }

        // ปุ่มปิดวิดีโอ
        binding.btnClosePlayer.setOnClickListener { closePlayer() }

        // ปุ่มเปิดหน้ารีวิวไฟล์ที่จะลบ
        binding.btnReviewTrash.setOnClickListener { openTrashReview() }
    }

    private fun openTrashReview() {
        if (vm.trashedList.isEmpty()) return
        TrashHolder.set(vm.trashedList)
        reviewLauncher.launch(Intent(this, TrashReviewActivity::class.java))
    }

    // ── Helpers ──────────────────────────────────────────────────────────────
    private fun showPermissionError() {
        binding.progressBar.visibility = View.GONE
        binding.tvKept.text = "⚠️ ไม่ได้รับสิทธิ์เข้าถึง Gallery"
    }

    private fun showToast(msg: String) =
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show()
}
