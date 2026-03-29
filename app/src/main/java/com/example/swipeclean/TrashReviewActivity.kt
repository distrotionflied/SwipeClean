package com.example.swipeclean

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import com.example.swipeclean.databinding.ActivityTrashReviewBinding

class TrashReviewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTrashReviewBinding
    private lateinit var adapter: TrashAdapter
    private val repo by lazy { MediaRepository(this) }

    companion object {
        const val EXTRA_DELETED_COUNT = "deleted_count"
    }

    // Android 11+ system delete dialog
    private val deleteLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            finishWithSuccess()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTrashReviewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val items = TrashHolder.getAll()
        if (items.isEmpty()) { finish(); return }

        adapter = TrashAdapter(items) { count -> updateUI(count) }

        binding.recyclerView.layoutManager = GridLayoutManager(this, 3)
        binding.recyclerView.adapter = adapter

        updateUI(adapter.getSelectedCount())

        binding.btnBack.setOnClickListener { finish() }

        binding.btnSelectAll.setOnClickListener {
            // ยังไม่ implement toggle-all แค่ hint ให้รู้ว่ามีปุ่มนี้
            // (สามารถขยายได้ถ้าต้องการ)
        }

        binding.btnConfirmDelete.setOnClickListener { confirmDelete() }
    }

    private fun updateUI(selectedCount: Int) {
        val total = adapter.itemCount
        binding.tvTitle.text = "เลือกไฟล์ที่ต้องการลบ ($selectedCount / $total)"
        binding.btnConfirmDelete.text =
            if (selectedCount > 0) "🗑 ยืนยันลบ $selectedCount ไฟล์" else "กรุณาเลือกไฟล์"
        binding.btnConfirmDelete.isEnabled = selectedCount > 0
    }

    private fun confirmDelete() {
        val toDelete = adapter.getSelectedItems()
        if (toDelete.isEmpty()) return

        binding.progressDelete.visibility = View.VISIBLE
        binding.btnConfirmDelete.isEnabled = false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pi = repo.createDeleteRequest(toDelete)
            if (pi != null) {
                deleteLauncher.launch(IntentSenderRequest.Builder(pi).build())
            } else {
                binding.progressDelete.visibility = View.GONE
            }
        } else {
            repo.deleteDirectly(toDelete)
            finishWithSuccess()
        }
    }

    private fun finishWithSuccess() {
        val intent = android.content.Intent()
        intent.putExtra(EXTRA_DELETED_COUNT, adapter.getSelectedCount())
        setResult(Activity.RESULT_OK, intent)
        finish()
    }
}
