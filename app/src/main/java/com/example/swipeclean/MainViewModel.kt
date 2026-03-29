package com.example.swipeclean

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = MediaRepository(application)

    val mediaQueue   = MutableLiveData<ArrayDeque<MediaItem>>(ArrayDeque())
    val trashedList  = mutableListOf<MediaItem>()
    val keptCount    = MutableLiveData(0)
    val trashedCount = MutableLiveData(0)
    val isLoading    = MutableLiveData(false)

    fun loadMedia() {
        isLoading.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val items = repo.loadAllMedia()
            mediaQueue.postValue(ArrayDeque(items))
            isLoading.postValue(false)
        }
    }

    fun peekCurrent(): MediaItem? = mediaQueue.value?.firstOrNull()

    fun keepCurrent() {
        val q = mediaQueue.value ?: return
        if (q.isEmpty()) return
        q.removeFirst()
        mediaQueue.value = q
        keptCount.value = (keptCount.value ?: 0) + 1
    }

    fun trashCurrent() {
        val q = mediaQueue.value ?: return
        if (q.isEmpty()) return
        val item = q.removeFirst()
        trashedList.add(item)
        mediaQueue.value = q
        trashedCount.value = (trashedCount.value ?: 0) + 1
    }

    /** ยกเลิกการเลือกลบไฟล์ (จาก TrashReview) */
    fun untrashItem(item: MediaItem) {
        trashedList.remove(item)
        trashedCount.value = trashedList.size
    }

    /** เรียกหลังจากลบสำเร็จ — ล้างรายการและ reload */
    fun onDeleteSuccess() {
        trashedList.clear()
        trashedCount.value = 0
        keptCount.value = 0
        loadMedia()          // reload เพื่อไม่ให้ไฟล์ที่ลบไปแล้วโผล่อีก
    }

    fun isDone(): Boolean = mediaQueue.value?.isEmpty() == true

    fun createDeleteRequest() = repo.createDeleteRequest(trashedList)

    fun deleteDirectly() = repo.deleteDirectly(trashedList)
}
