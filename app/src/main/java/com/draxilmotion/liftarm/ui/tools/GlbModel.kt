package com.draxilmotion.liftarm.ui.tools

import android.opengl.Matrix
import android.util.Log
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder

class GlbPart(
    val positions: FloatArray,
    val normals: FloatArray,
    val indices: ShortArray,
    val color: FloatArray,
    val matrix: FloatArray
)

class GlbModel(val parts: List<GlbPart>, val center: FloatArray, val radius: Float)

object GlbParser {
    private const val TAG = "GlbParser"

    fun parse(bytes: ByteArray): GlbModel? {
        return try {
            parseInternal(bytes)
        } catch (e: Exception) {
            Log.e(TAG, "Could not read the 3D model", e)
            null
        }
    }

    private class Primitive(val pos: FloatArray, val nor: FloatArray, val idx: ShortArray, val color: FloatArray)

    private fun parseInternal(bytes: ByteArray): GlbModel? {
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        if (bytes.size < 20 || buf.getInt(0) != 0x46546C67) return null

        var offset = 12
        var json: JSONObject? = null
        var binOffset = -1
        while (offset + 8 <= bytes.size) {
            val chunkLength = buf.getInt(offset)
            val chunkType = buf.getInt(offset + 4)
            val dataStart = offset + 8
            if (chunkType == 0x4E4F534A) {
                json = JSONObject(String(bytes, dataStart, chunkLength, Charsets.UTF_8))
            } else if (chunkType == 0x004E4942 && binOffset < 0) {
                binOffset = dataStart
            }
            offset = dataStart + chunkLength
        }
        val root = json ?: return null
        if (binOffset < 0) return null

        val accessors = root.getJSONArray("accessors")
        val bufferViews = root.getJSONArray("bufferViews")
        val materials = root.optJSONArray("materials")
        val meshes = root.getJSONArray("meshes")
        val nodes = root.getJSONArray("nodes")

        fun accessorFloats(index: Int, components: Int): FloatArray {
            val acc = accessors.getJSONObject(index)
            val count = acc.getInt("count")
            val view = bufferViews.getJSONObject(acc.getInt("bufferView"))
            val start = binOffset + view.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
            val declaredStride = view.optInt("byteStride", 0)
            val stride = if (declaredStride == 0) components * 4 else declaredStride
            val out = FloatArray(count * components)
            for (i in 0 until count) {
                for (c in 0 until components) {
                    out[i * components + c] = buf.getFloat(start + i * stride + c * 4)
                }
            }
            return out
        }

        fun accessorIndices(index: Int): ShortArray? {
            val acc = accessors.getJSONObject(index)
            val count = acc.getInt("count")
            val type = acc.getInt("componentType")
            val size = when (type) {
                5121 -> 1
                5123 -> 2
                5125 -> 4
                else -> return null
            }
            val view = bufferViews.getJSONObject(acc.getInt("bufferView"))
            val start = binOffset + view.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
            val declaredStride = view.optInt("byteStride", 0)
            val stride = if (declaredStride == 0) size else declaredStride
            val out = ShortArray(count)
            for (i in 0 until count) {
                val at = start + i * stride
                val value = when (size) {
                    1 -> buf.get(at).toInt() and 0xFF
                    2 -> buf.getShort(at).toInt() and 0xFFFF
                    else -> buf.getInt(at)
                }
                if (value < 0 || value > 0xFFFF) return null
                out[i] = value.toShort()
            }
            return out
        }

        fun materialColor(index: Int): FloatArray {
            val material = if (materials != null && index >= 0 && index < materials.length()) materials.getJSONObject(index) else null
            val factor = material?.optJSONObject("pbrMetallicRoughness")?.optJSONArray("baseColorFactor")
            return if (factor != null && factor.length() >= 3) {
                floatArrayOf(factor.getDouble(0).toFloat(), factor.getDouble(1).toFloat(), factor.getDouble(2).toFloat())
            } else {
                floatArrayOf(0.8f, 0.8f, 0.8f)
            }
        }

        val meshCache = HashMap<Int, List<Primitive>>()
        fun primitivesOf(meshIndex: Int): List<Primitive> {
            meshCache[meshIndex]?.let { return it }
            val result = ArrayList<Primitive>()
            val primitives = meshes.getJSONObject(meshIndex).getJSONArray("primitives")
            for (p in 0 until primitives.length()) {
                val prim = primitives.getJSONObject(p)
                if (prim.optInt("mode", 4) != 4) continue
                val attributes = prim.getJSONObject("attributes")
                if (!attributes.has("POSITION")) continue
                val positions = accessorFloats(attributes.getInt("POSITION"), 3)
                val vertexCount = positions.size / 3
                val normals = if (attributes.has("NORMAL")) {
                    accessorFloats(attributes.getInt("NORMAL"), 3)
                } else {
                    FloatArray(vertexCount * 3) { if (it % 3 == 1) 1f else 0f }
                }
                val indices = if (prim.has("indices")) {
                    accessorIndices(prim.getInt("indices"))
                } else {
                    ShortArray(vertexCount) { it.toShort() }
                }
                if (indices == null) continue
                result.add(Primitive(positions, normals, indices, materialColor(prim.optInt("material", -1))))
            }
            meshCache[meshIndex] = result
            return result
        }

        fun quaternionToMatrix(x: Float, y: Float, z: Float, w: Float): FloatArray {
            val r = FloatArray(16)
            r[0] = 1f - 2f * (y * y + z * z)
            r[1] = 2f * (x * y + z * w)
            r[2] = 2f * (x * z - y * w)
            r[4] = 2f * (x * y - z * w)
            r[5] = 1f - 2f * (x * x + z * z)
            r[6] = 2f * (y * z + x * w)
            r[8] = 2f * (x * z + y * w)
            r[9] = 2f * (y * z - x * w)
            r[10] = 1f - 2f * (x * x + y * y)
            r[15] = 1f
            return r
        }

        fun localMatrix(node: JSONObject): FloatArray {
            val m = FloatArray(16)
            val explicit = node.optJSONArray("matrix")
            if (explicit != null && explicit.length() == 16) {
                for (i in 0 until 16) m[i] = explicit.getDouble(i).toFloat()
                return m
            }
            Matrix.setIdentityM(m, 0)
            val t = node.optJSONArray("translation")
            if (t != null && t.length() == 3) {
                Matrix.translateM(m, 0, t.getDouble(0).toFloat(), t.getDouble(1).toFloat(), t.getDouble(2).toFloat())
            }
            val q = node.optJSONArray("rotation")
            if (q != null && q.length() == 4) {
                val r = quaternionToMatrix(q.getDouble(0).toFloat(), q.getDouble(1).toFloat(), q.getDouble(2).toFloat(), q.getDouble(3).toFloat())
                val product = FloatArray(16)
                Matrix.multiplyMM(product, 0, m, 0, r, 0)
                System.arraycopy(product, 0, m, 0, 16)
            }
            val s = node.optJSONArray("scale")
            if (s != null && s.length() == 3) {
                Matrix.scaleM(m, 0, s.getDouble(0).toFloat(), s.getDouble(1).toFloat(), s.getDouble(2).toFloat())
            }
            return m
        }

        val parts = ArrayList<GlbPart>()
        fun visit(index: Int, parent: FloatArray, depth: Int) {
            if (depth > 32 || index < 0 || index >= nodes.length()) return
            val node = nodes.getJSONObject(index)
            val world = FloatArray(16)
            Matrix.multiplyMM(world, 0, parent, 0, localMatrix(node), 0)
            if (node.has("mesh")) {
                for (prim in primitivesOf(node.getInt("mesh"))) {
                    parts.add(GlbPart(prim.pos, prim.nor, prim.idx, prim.color, world))
                }
            }
            val children = node.optJSONArray("children")
            if (children != null) {
                for (i in 0 until children.length()) visit(children.getInt(i), world, depth + 1)
            }
        }

        val identity = FloatArray(16)
        Matrix.setIdentityM(identity, 0)
        val scenes = root.optJSONArray("scenes")
        val sceneRoots = scenes?.optJSONObject(root.optInt("scene", 0))?.optJSONArray("nodes")
        if (sceneRoots != null) {
            for (i in 0 until sceneRoots.length()) visit(sceneRoots.getInt(i), identity, 0)
        } else {
            for (i in 0 until nodes.length()) visit(i, identity, 0)
        }
        if (parts.isEmpty()) return null

        val min = floatArrayOf(Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE)
        val max = floatArrayOf(-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE)
        for (part in parts) {
            val m = part.matrix
            var i = 0
            while (i + 2 < part.positions.size) {
                val x = part.positions[i]
                val y = part.positions[i + 1]
                val z = part.positions[i + 2]
                val wx = m[0] * x + m[4] * y + m[8] * z + m[12]
                val wy = m[1] * x + m[5] * y + m[9] * z + m[13]
                val wz = m[2] * x + m[6] * y + m[10] * z + m[14]
                if (wx < min[0]) min[0] = wx
                if (wy < min[1]) min[1] = wy
                if (wz < min[2]) min[2] = wz
                if (wx > max[0]) max[0] = wx
                if (wy > max[1]) max[1] = wy
                if (wz > max[2]) max[2] = wz
                i += 3
            }
        }
        val center = floatArrayOf((min[0] + max[0]) / 2f, (min[1] + max[1]) / 2f, (min[2] + max[2]) / 2f)
        val dx = max[0] - min[0]
        val dy = max[1] - min[1]
        val dz = max[2] - min[2]
        val radius = maxOf(0.5f * Math.sqrt((dx * dx + dy * dy + dz * dz).toDouble()).toFloat(), 1e-6f)
        return GlbModel(parts, center, radius)
    }
}
