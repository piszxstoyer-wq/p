package com.example.engine3d

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.view.TextureView

/**
 * OpenGL ES 3.0 TextureView host so 3D rendering composites natively inside Compose/HWUI
 * without a separate SurfaceView WindowManager SurfaceSyncGroup barrier.
 */
class ClashGLSurfaceView(
    context: Context,
    private val renderer: ClashGLRenderer
) : TextureView(context), TextureView.SurfaceTextureListener {

    private var renderThread: GLThread? = null

    init {
        isOpaque = true
        surfaceTextureListener = this
    }

    fun onResume() {
        renderThread?.setPaused(false)
    }

    fun onPause() {
        renderThread?.setPaused(true)
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        stopThread()
        renderThread = GLThread(surface, width, height, renderer).also { it.start() }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        renderThread?.onResize(width, height)
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        stopThread()
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    override fun onDetachedFromWindow() {
        stopThread()
        super.onDetachedFromWindow()
    }

    private fun stopThread() {
        renderThread?.requestStop()
        renderThread = null
    }

    private class GLThread(
        private val surfaceTexture: SurfaceTexture,
        initialW: Int,
        initialH: Int,
        private val renderer: ClashGLRenderer
    ) : Thread("ClashGLThread") {

        private val lock = Object()
        @Volatile private var running = true
        @Volatile private var paused = false
        private var pendingWidth = initialW.coerceAtLeast(1)
        private var pendingHeight = initialH.coerceAtLeast(1)
        private var sizeChanged = true

        private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
        private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE

        fun setPaused(isPaused: Boolean) {
            synchronized(lock) {
                paused = isPaused
                lock.notifyAll()
            }
        }

        fun onResize(w: Int, h: Int) {
            synchronized(lock) {
                pendingWidth = w.coerceAtLeast(1)
                pendingHeight = h.coerceAtLeast(1)
                sizeChanged = true
                lock.notifyAll()
            }
        }

        fun requestStop() {
            synchronized(lock) {
                running = false
                paused = false
                lock.notifyAll()
            }
            try {
                join(800)
            } catch (_: InterruptedException) {
                interrupt()
            }
        }

        override fun run() {
            if (!initEgl()) {
                releaseEgl()
                return
            }

            renderer.onSurfaceCreated(null, null)

            while (true) {
                var w: Int
                var h: Int
                var resized: Boolean
                synchronized(lock) {
                    while (running && paused) {
                        try {
                            lock.wait(250)
                        } catch (_: InterruptedException) {
                            break
                        }
                    }
                    if (!running) break
                    w = pendingWidth
                    h = pendingHeight
                    resized = sizeChanged
                    sizeChanged = false
                }

                if (resized) {
                    renderer.onSurfaceChanged(null, w, h)
                }

                renderer.onDrawFrame(null)
                if (!EGL14.eglSwapBuffers(eglDisplay, eglSurface)) {
                    val err = EGL14.eglGetError()
                    if (err == EGL14.EGL_BAD_SURFACE || err == EGL14.EGL_BAD_NATIVE_WINDOW) {
                        break
                    }
                }
            }

            releaseEgl()
        }

        private fun initEgl(): Boolean {
            eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (eglDisplay == EGL14.EGL_NO_DISPLAY) return false

            val vers = IntArray(2)
            if (!EGL14.eglInitialize(eglDisplay, vers, 0, vers, 1)) return false

            val config = chooseEglConfig(EGLExt.EGL_OPENGL_ES3_BIT_KHR)
                ?: chooseEglConfig(EGL14.EGL_OPENGL_ES2_BIT)
                ?: return false

            val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE)
            eglContext = EGL14.eglCreateContext(eglDisplay, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            if (eglContext == EGL14.EGL_NO_CONTEXT) {
                val ctx2Attribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
                eglContext = EGL14.eglCreateContext(eglDisplay, config, EGL14.EGL_NO_CONTEXT, ctx2Attribs, 0)
                if (eglContext == EGL14.EGL_NO_CONTEXT) return false
            }

            val surfAttribs = intArrayOf(EGL14.EGL_NONE)
            eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, config, surfaceTexture, surfAttribs, 0)
            if (eglSurface == EGL14.EGL_NO_SURFACE) return false

            if (!EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) return false
            EGL14.eglSwapInterval(eglDisplay, 1)
            return true
        }

        private fun chooseEglConfig(renderableType: Int): EGLConfig? {
            val attribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, renderableType,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_DEPTH_SIZE, 16,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(eglDisplay, attribs, 0, configs, 0, 1, numConfigs, 0)) {
                return null
            }
            return if (numConfigs[0] > 0) configs[0] else null
        }

        private fun releaseEgl() {
            if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (eglSurface != EGL14.EGL_NO_SURFACE) {
                    EGL14.eglDestroySurface(eglDisplay, eglSurface)
                    eglSurface = EGL14.EGL_NO_SURFACE
                }
                if (eglContext != EGL14.EGL_NO_CONTEXT) {
                    EGL14.eglDestroyContext(eglDisplay, eglContext)
                    eglContext = EGL14.EGL_NO_CONTEXT
                }
                EGL14.eglTerminate(eglDisplay)
                eglDisplay = EGL14.EGL_NO_DISPLAY
            }
        }
    }
}
