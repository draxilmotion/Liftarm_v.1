package com.draxilmotion.liftarm.ui.tools

import android.content.Context
import androidx.compose.ui.res.stringResource
import com.draxilmotion.liftarm.R
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.util.Log
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

private class GpuPart(
    val positions: FloatBuffer,
    val normals: FloatBuffer,
    val indices: ShortBuffer,
    val indexCount: Int,
    val color: FloatArray,
    val matrix: FloatArray
) {
    val buffers = IntArray(3)
}

private fun uploadToGpu(part: GpuPart) {
    GLES20.glGenBuffers(3, part.buffers, 0)
    part.positions.position(0)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, part.buffers[0])
    GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, part.positions.capacity() * 4, part.positions, GLES20.GL_STATIC_DRAW)
    part.normals.position(0)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, part.buffers[1])
    GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, part.normals.capacity() * 4, part.normals, GLES20.GL_STATIC_DRAW)
    part.indices.position(0)
    GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, part.buffers[2])
    GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, part.indices.capacity() * 2, part.indices, GLES20.GL_STATIC_DRAW)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
}

private fun floatBufferOf(values: FloatArray): FloatBuffer {
    val buffer = ByteBuffer.allocateDirect(values.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    buffer.put(values)
    buffer.position(0)
    return buffer
}

private fun shortBufferOf(values: ShortArray): ShortBuffer {
    val buffer = ByteBuffer.allocateDirect(values.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
    buffer.put(values)
    buffer.position(0)
    return buffer
}

private const val DEFAULT_PITCH = 25f

private const val AUTO_ROTATE_DEGREES_PER_SECOND = 18f

private const val MIN_FRAME_NANOS = 16_000_000L

class ModelRenderer(private val model: GlbModel, private val background: FloatArray) : GLSurfaceView.Renderer {
    @Volatile var yaw = 35f
    @Volatile var pitch = DEFAULT_PITCH
    @Volatile var zoom = 1f
    @Volatile var autoRotate = true

    private var program = 0
    private var aPos = 0
    private var aNormal = 0
    private var uMvp = 0
    private var uMv = 0
    private var uColor = 0
    private var aspect = 1f
    private var gpuParts: List<GpuPart> = emptyList()

    private val proj = FloatArray(16)
    private val view = FloatArray(16)
    private val rot = FloatArray(16)
    private val norm = FloatArray(16)
    private val viewRot = FloatArray(16)
    private val viewRotNorm = FloatArray(16)
    private val mv = FloatArray(16)
    private val mvp = FloatArray(16)

    private val vertexShader = """
        attribute vec3 aPos;
        attribute vec3 aNormal;
        uniform mat4 uMvp;
        uniform mat4 uMv;
        varying vec3 vNormal;
        void main() {
            vNormal = normalize((uMv * vec4(aNormal, 0.0)).xyz);
            gl_Position = uMvp * vec4(aPos, 1.0);
        }
    """.trimIndent()

    private val fragmentShader = """
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif
        uniform vec4 uColor;
        varying vec3 vNormal;
        void main() {
            vec3 n = normalize(vNormal);
            vec3 key = normalize(vec3(0.4, 0.7, 0.6));
            vec3 fill = normalize(vec3(-0.6, -0.2, 0.3));
            float light = 0.30 + 0.62 * max(dot(n, key), 0.0) + 0.20 * max(dot(n, fill), 0.0);
            light = min(light, 1.0);
            vec3 base = pow(max(uColor.rgb, vec3(0.0001)), vec3(1.0 / 2.2));
            gl_FragColor = vec4(base * light, 1.0);
        }
    """.trimIndent()

    private fun compile(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("ModelRenderer", "Shader error: " + GLES20.glGetShaderInfoLog(shader))
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(background[0], background[1], background[2], 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        val vs = compile(GLES20.GL_VERTEX_SHADER, vertexShader)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, fragmentShader)
        program = 0
        if (vs != 0 && fs != 0) {
            val p = GLES20.glCreateProgram()
            GLES20.glAttachShader(p, vs)
            GLES20.glAttachShader(p, fs)
            GLES20.glLinkProgram(p)
            val status = IntArray(1)
            GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, status, 0)
            if (status[0] != 0) {
                program = p
            } else {
                Log.e("ModelRenderer", "Link error: " + GLES20.glGetProgramInfoLog(p))
            }
        }
        if (program != 0) {
            aPos = GLES20.glGetAttribLocation(program, "aPos")
            aNormal = GLES20.glGetAttribLocation(program, "aNormal")
            uMvp = GLES20.glGetUniformLocation(program, "uMvp")
            uMv = GLES20.glGetUniformLocation(program, "uMv")
            uColor = GLES20.glGetUniformLocation(program, "uColor")
        }
        gpuParts = model.parts.map { part ->
            GpuPart(floatBufferOf(part.positions), floatBufferOf(part.normals), shortBufferOf(part.indices), part.indices.size, part.color, part.matrix)
        }
        gpuParts.forEach { uploadToGpu(it) }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspect = if (height == 0) 1f else width.toFloat() / height.toFloat()
    }

    private var lastFrameNanos = 0L

    override fun onDrawFrame(gl: GL10?) {
        if (lastFrameNanos != 0L) {
            val spareMs = (MIN_FRAME_NANOS - (System.nanoTime() - lastFrameNanos)) / 1_000_000L
            if (spareMs > 0L) {
                try {
                    Thread.sleep(spareMs)
                } catch (e: InterruptedException) {
                }
            }
        }
        val frameStart = System.nanoTime()

        val seconds = if (lastFrameNanos == 0L) 0f else ((frameStart - lastFrameNanos) / 1_000_000_000f).coerceAtMost(0.1f)
        lastFrameNanos = frameStart

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        if (program == 0) return
        if (autoRotate) yaw += AUTO_ROTATE_DEGREES_PER_SECOND * seconds

        Matrix.perspectiveM(proj, 0, 38f, aspect, 0.1f, 60f)
        val distance = 3.4f / minOf(1f, aspect) / zoom
        Matrix.setIdentityM(view, 0)
        Matrix.translateM(view, 0, 0f, 0f, -distance)
        Matrix.setIdentityM(rot, 0)
        Matrix.rotateM(rot, 0, pitch, 1f, 0f, 0f)
        Matrix.rotateM(rot, 0, yaw, 0f, 1f, 0f)
        val scale = 1f / model.radius
        Matrix.setIdentityM(norm, 0)
        Matrix.scaleM(norm, 0, scale, scale, scale)
        Matrix.translateM(norm, 0, -model.center[0], -model.center[1], -model.center[2])
        Matrix.multiplyMM(viewRot, 0, view, 0, rot, 0)
        Matrix.multiplyMM(viewRotNorm, 0, viewRot, 0, norm, 0)

        GLES20.glUseProgram(program)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glEnableVertexAttribArray(aNormal)
        for (part in gpuParts) {
            Matrix.multiplyMM(mv, 0, viewRotNorm, 0, part.matrix, 0)
            Matrix.multiplyMM(mvp, 0, proj, 0, mv, 0)
            GLES20.glUniformMatrix4fv(uMvp, 1, false, mvp, 0)
            GLES20.glUniformMatrix4fv(uMv, 1, false, mv, 0)
            GLES20.glUniform4f(uColor, part.color[0], part.color[1], part.color[2], 1f)
            if (part.buffers[0] != 0) {
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, part.buffers[0])
                GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 12, 0)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, part.buffers[1])
                GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, 12, 0)
                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, part.buffers[2])
                GLES20.glDrawElements(GLES20.GL_TRIANGLES, part.indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
            } else {
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
                GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 12, part.positions)
                GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, 12, part.normals)
                GLES20.glDrawElements(GLES20.GL_TRIANGLES, part.indexCount, GLES20.GL_UNSIGNED_SHORT, part.indices)
            }
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aNormal)
    }
}

class ModelGlView(context: Context, model: GlbModel, background: FloatArray) : GLSurfaceView(context) {
    private val renderer = ModelRenderer(model, background)

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    private fun stopAutoRotate() {
        if (renderer.autoRotate) {
            renderer.autoRotate = false
            renderMode = RENDERMODE_WHEN_DIRTY
        }
    }

    fun applyGesture(dx: Float, dy: Float, zoom: Float, widthPx: Int) {
        stopAutoRotate()
        if (zoom == 1f) {
            val degreesPerPixel = 150f / widthPx.coerceAtLeast(1)
            renderer.yaw += dx * degreesPerPixel
            renderer.pitch = (renderer.pitch + dy * degreesPerPixel).coerceIn(-89f, 89f)
        } else {
            renderer.zoom = (renderer.zoom * zoom).coerceIn(0.4f, 5f)
        }
        requestRender()
    }

    fun resetView() {
        renderer.yaw = 35f
        renderer.pitch = DEFAULT_PITCH
        renderer.zoom = 1f
        requestRender()
    }
}

@Composable
fun ModelViewer(model: GlbModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current

    val surface = com.draxilmotion.liftarm.ui.theme.LiftTheme.colors.card.toArgb()
    val glView = remember(model) {
        ModelGlView(
            context,
            model,
            floatArrayOf(
                android.graphics.Color.red(surface) / 255f,
                android.graphics.Color.green(surface) / 255f,
                android.graphics.Color.blue(surface) / 255f,
                1f
            )
        )
    }
    DisposableEffect(glView) {
        onDispose { glView.onPause() }
    }
    Box(
        modifier = modifier.pointerInput(glView) {
            detectTransformGestures { _, pan, zoom, _ ->
                glView.applyGesture(pan.x, pan.y, zoom, size.width)
            }
        }
    ) {
        AndroidView(factory = { glView }, modifier = Modifier.fillMaxSize())
        com.draxilmotion.liftarm.ui.design.RoundIconButton(
            com.draxilmotion.liftarm.ui.design.LiftIcons.Refresh,
            contentDescription = stringResource(R.string.model_reset_view),
            onClick = { glView.resetView() },
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            size = 36.dp
        )
    }
}
