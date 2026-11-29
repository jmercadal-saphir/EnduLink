package com.oscar.endulink.ride

object UrlEncoding {
    private const val UNRESERVED = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"
    private val HEX = "0123456789ABCDEF".toCharArray()

    /** Percent-encoding UTF-8 para valores de query (espacios como %20). */
    fun encodeQueryValue(value: String): String {
        val sb = StringBuilder(value.length * 2)
        for (b in value.encodeToByteArray()) {
            val c = (b.toInt() and 0xFF).toChar()
            if (b >= 0 && UNRESERVED.indexOf(c) >= 0) {
                sb.append(c)
            } else {
                val v = b.toInt() and 0xFF
                sb.append('%').append(HEX[v shr 4]).append(HEX[v and 0x0F])
            }
        }
        return sb.toString()
    }
}
