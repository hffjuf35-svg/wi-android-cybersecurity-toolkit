package com.wi.cybersecurity.data
import android.content.Context
import android.net.ConnectivityManager
import android.net.DnsResolver
import android.os.CancellationSignal
import androidx.annotation.RequiresApi
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

@RequiresApi(29)
internal suspend fun queryAliases(context: Context, host: String): List<String>? = withTimeoutOrNull(5000) {
    suspendCancellableCoroutine<List<String>?> { cont ->
        val signal = CancellationSignal()
        cont.invokeOnCancellation { signal.cancel() }
        try {
            val network = context.getSystemService(ConnectivityManager::class.java)?.activeNetwork
            DnsResolver.getInstance().rawQuery(network, host, 1, 5, 0, context.mainExecutor, signal,
                object : DnsResolver.Callback<ByteArray> {
                    override fun onAnswer(answer: ByteArray, rcode: Int) {
                        if (cont.isActive) cont.resume(if (rcode == 0) runCatching { parseAliases(answer) }.getOrNull() else null)
                    }
                    override fun onError(error: DnsResolver.DnsException) {
                        if (cont.isActive) cont.resume(null)
                    }
                })
        } catch (e: Exception) { if (cont.isActive) cont.resume(null) }
    }
}

internal fun parseAliases(packet: ByteArray): List<String> {
    fun byte(i: Int): Int { require(i in packet.indices); return packet[i].toInt() and 255 }
    fun word(i: Int) = (byte(i) shl 8) or byte(i+1)
    fun name(start: Int): Pair<String, Int> {
        var pos=start
        var end=-1
        val labels=mutableListOf<String>()
        val visited=mutableSetOf<Int>()
        while (true) {
            require(visited.add(pos) && visited.size <= 128)
            val n=byte(pos++)
            if(n==0) return labels.joinToString(".") to (if(end<0) pos else end)
            if((n and 192) == 192) {
                val target=((n and 63) shl 8) or byte(pos++)
                if(end<0) end=pos
                pos=target
            } else {
                require(n in 1..63 && pos+n<=packet.size)
                labels.add(String(packet,pos,n,Charsets.US_ASCII))
                pos+=n
            }
        }
    }
    require(packet.size>=12)
    var pos=12
    repeat(word(4)) { pos=name(pos).second+4; require(pos<=packet.size) }
    val results=mutableListOf<String>()
    repeat(word(6)) {
        pos=name(pos).second
        val type=word(pos)
        val length=word(pos+8)
        pos+=10
        require(pos+length<=packet.size)
        if(type==5) { val decoded=name(pos); require(decoded.second<=pos+length); results.add(decoded.first) }
        pos+=length
    }
    return results.distinct()
}
