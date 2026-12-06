package com.example.fixtag.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.File

// the longest side a photo keeps: enough to see the problem, about 200 to 400 KB as a JPEG
private const val MAX_PHOTO_SIDE = 1600
private const val PHOTO_QUALITY = 80

// A camera photo is 3 to 8 MB. Right before its first upload it's replaced by a smaller copy: less
// mobile data, and less space on a free server, which may keep the photos in the database.
// Re-encoding also drops the camera's metadata. A photo that's already small enough is left alone,
// so a retried upload doesn't shrink it again
fun shrinkPhoto(file: File) {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)  // only reads the size
    val longest = maxOf(bounds.outWidth, bounds.outHeight)
    if (longest <= MAX_PHOTO_SIDE) return  // also when it can't be read (-1)

    // decode at the largest power-of-two reduction that still leaves at least MAX_PHOTO_SIDE,
    // far less memory than the full photo
    var sample = 1
    while (longest / (sample * 2) >= MAX_PHOTO_SIDE) sample *= 2
    val decoded = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
        ?: return

    // the camera saves how the phone was held as a tag instead of turning the pixels, and the
    // tag goes with the rest of the metadata, so the pixels get turned here
    val rotation = when (ExifInterface(file.path).getAttributeInt(
        ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    val scale = MAX_PHOTO_SIDE.toFloat() / maxOf(decoded.width, decoded.height)
    val matrix = Matrix().apply {
        postScale(scale, scale)
        postRotate(rotation)
    }
    val shrunk = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)

    // written next to it and renamed over it, so a failure halfway keeps the original
    val tmp = File(file.parentFile, "${file.name}.part")
    try {
        tmp.outputStream().use { shrunk.compress(Bitmap.CompressFormat.JPEG, PHOTO_QUALITY, it) }
        tmp.renameTo(file)
    } finally {
        tmp.delete()  // no-op after a successful rename
        decoded.recycle()
        shrunk.recycle()
    }
}
