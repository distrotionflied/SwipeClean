package com.example.swipeclean

/**
 * Singleton สำหรับส่งรายการไฟล์ที่จะลบระหว่าง Activity
 * (หลีกเลี่ยง passing large Parcelable list via Intent)
 */
object TrashHolder {
    private val _items = mutableListOf<MediaItem>()

    fun set(list: List<MediaItem>) {
        _items.clear()
        _items.addAll(list)
    }

    fun getAll(): List<MediaItem> = _items.toList()

    fun clear() = _items.clear()
}
