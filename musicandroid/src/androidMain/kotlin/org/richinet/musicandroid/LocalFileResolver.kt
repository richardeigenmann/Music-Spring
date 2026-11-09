package org.richinet.musicandroid

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.media.MediaMetadataRetriever
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class LocalFileResolver(private val context: Context) {
    private val _foundFileNames = MutableStateFlow<Set<String>>(emptySet())
    val foundFileNames = _foundFileNames.asStateFlow()

    private val uriCache = ConcurrentHashMap<String, Uri>()
    private var lastScanTime = 0L

    // Cache up to 100 extracted artwork byte arrays (or empty byteArray as negative cache marker)
    private val artworkCache = LruCache<Uri, ByteArray>(100)
    private val emptyArtworkMarker = ByteArray(0)

    fun findLocalUri(fileName: String): Uri? {
        // Basic refresh logic
        if (uriCache.isEmpty() || System.currentTimeMillis() - lastScanTime > 30000) {
            refreshCache()
        }
        return uriCache[fileName]
    }

    fun refreshCache() {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME
        )

        // Filter by the relative path to limit results
        val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ?"
        } else {
            "${MediaStore.Audio.Media.DATA} LIKE ?"
        }
        val selectionArgs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            arrayOf("%Music/Music-Spring%")
        } else {
            arrayOf("%/Music/Music-Spring/%")
        }

        val effectiveContext = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.createAttributionContext("media_playback")
        } else {
            context
        }

        try {
            effectiveContext.contentResolver.query(collection, projection, selection, selectionArgs, null)?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)

                val newCache = mutableMapOf<String, Uri>()
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val name = cursor.getString(nameColumn)
                    val uri = ContentUris.withAppendedId(collection, id)
                    newCache[name] = uri
                }
                uriCache.clear()
                uriCache.putAll(newCache)
                _foundFileNames.value = newCache.keys.toSet()
                lastScanTime = System.currentTimeMillis()
                android.util.Log.d("LocalFileResolver", "Cache refreshed: ${newCache.size} files found")
            }
        } catch (e: Exception) {
            android.util.Log.e("LocalFileResolver", "Failed to refresh cache: ${e.message}")
        }
    }

    fun clearCache() {
        uriCache.clear()
        artworkCache.evictAll()
        _foundFileNames.value = emptySet()
        lastScanTime = 0
    }

    fun getEmbeddedPicture(uri: Uri): ByteArray? {
        synchronized(artworkCache) {
            val cached = artworkCache.get(uri)
            if (cached != null) {
                return if (cached === emptyArtworkMarker) null else cached
            }
        }

        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val picture = retriever.embeddedPicture
            if (picture == null) {
                synchronized(artworkCache) {
                    artworkCache.put(uri, emptyArtworkMarker)
                }
                return null
            }

            android.util.Log.d("LocalFileResolver", "Extracted artwork from $uri: ${picture.size} bytes")

            // Downscale if over 500KB to avoid TransactionTooLargeException
            val finalPicture = if (picture.size > 500 * 1024) {
                downscaleImage(picture)
            } else {
                picture
            }

            synchronized(artworkCache) {
                artworkCache.put(uri, finalPicture)
            }
            finalPicture
        } catch (e: Exception) {
            android.util.Log.e("LocalFileResolver", "Failed to extract artwork from $uri: ${e.message}")
            synchronized(artworkCache) {
                artworkCache.put(uri, emptyArtworkMarker)
            }
            null
        } finally {
            retriever.release()
        }
    }

    private fun downscaleImage(data: ByteArray): ByteArray {
        return try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeByteArray(data, 0, data.size, options)

            // Target max dimension of 800px for lock screen
            var inSampleSize = 1
            val targetSize = 800
            if (options.outHeight > targetSize || options.outWidth > targetSize) {
                val halfHeight = options.outHeight / 2
                val halfWidth = options.outWidth / 2
                while (halfHeight / inSampleSize >= targetSize && halfWidth / inSampleSize >= targetSize) {
                    inSampleSize *= 2
                }
            }

            options.inJustDecodeBounds = false
            options.inSampleSize = inSampleSize
            val bitmap = BitmapFactory.decodeByteArray(data, 0, data.size, options) ?: return data

            val outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
            val result = outputStream.toByteArray()
            bitmap.recycle()

            android.util.Log.d("LocalFileResolver", "Downscaled artwork from ${data.size} to ${result.size} bytes (sampleSize=$inSampleSize)")
            result
        } catch (e: Exception) {
            android.util.Log.e("LocalFileResolver", "Failed to downscale artwork: ${e.message}")
            data
        }
    }
}
