package com.example.personalnotes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceLandmark

class FaceOverlayView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    var face: Face? = null
    var moustache: Bitmap? = null

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val face = face ?: return
        val nose = face.getLandmark(FaceLandmark.NOSE_BASE) ?: return
        val mouthLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT) ?: return
        val mouthRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT) ?: return
        val moustache = moustache ?: return

        val mouthWidth =
            mouthRight.position.x - mouthLeft.position.x

        val scale = (mouthWidth * 1.3f) / moustache.width
        val scaled =
            Bitmap.createScaledBitmap(
                moustache,
                (moustache.width * scale).toInt(),
                (moustache.height * scale).toInt(),
                true
            )

        val x = nose.position.x - scaled.width / 2
        val y = nose.position.y - scaled.height * 0.2f

        canvas.save()
        canvas.rotate(face.headEulerAngleZ, nose.position.x, nose.position.y)
        canvas.drawBitmap(scaled, x, y, null)
        canvas.restore()
    }
}
