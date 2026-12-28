package com.walhsys.foldduo

import android.content.Context
import com.walhsys.bookcore.rendezvous.RENDEZVOUS_DEFAULT_WINDOW_MINUTES
import com.walhsys.bookcore.rendezvous.RENDEZVOUS_NETWORK_SYNC
import com.walhsys.bookcore.rendezvous.RendezvousCandidate
import com.walhsys.bookcore.rendezvous.RendezvousOpenResult
import com.walhsys.bookcore.rendezvous.RendezvousPointer
import com.walhsys.bookcore.rendezvous.buildPointer
import com.walhsys.bookcore.rendezvous.deriveRendezvousSealKey
import com.walhsys.bookcore.rendezvous.deriveRendezvousTagSeed
import com.walhsys.bookcore.rendezvous.isValidRendezvousHostName
import com.walhsys.bookcore.rendezvous.openPointer
import com.walhsys.bookcore.rendezvous.rendezvousBoardTarget
import com.walhsys.bookcore.rendezvous.rendezvousTag
import com.walhsys.bookcore.rendezvous.rendezvousWindowIndex
import com.walhsys.bookcore.rendezvous.rendezvousWindowStartMs
import com.walhsys.bookcore.rendezvous.signRendezvousBoardItem
import com.walhsys.bookcore.rendezvous.verifyRendezvousBoardItem
import com.walhsys.bookcore.rendezvous.DEFAULT_POINTER_TTL_MS
import com.walhsys.bookcore.sync.SyncIdentity
import com.walhsys.bookcore.sync.syncUnb64
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * v228 (S-SYNC) — RendezvousCore adoption, the
 * Launcher's side, following the Vault's v0.5.30
 * pattern (its Rendezvous.java adapter +
 * RendezvousTransport.java, re-implemented in
 * Kotlin against the same core — no fork of any
 * byte that matters).
 *
 * FINDING ONLY — NO SYNC AUTHORITY, BY
 * CONSTRUCTION. This file derives window tags,
 * seals/opens pointers, signs board items and
 * dials candidates. It has no ingest, no merge,
 * no log: a pointer earns a connection ATTEMPT;
 * the existing signature-challenge mutual auth
 * (profile-sync) decides whether anything flows.
 * The §10 mailbox is untouched, no existing
 * transport changes, and nothing here touches
 * the sync log — no frozen sync output can move.
 *
 * Cadence law (the adoption assessment's ruled
 * condition): pointers post at the sync-window
 * cadence and NO FASTER. [RendezvousAdapter
 * .postDue] is the single gate: a post is due
 * only when the window index has advanced past
 * the last posted window.
 *
 * Window decision, named: the Launcher has no
 * window-minutes setting (the Browser carries
 * the user-facing one), so the round runs on the
 * core default — RENDEZVOUS_DEFAULT_WINDOW_MINUTES
 * (30) — the same epoch-aligned windows sync
 * already agrees from the clock alone.
 */
object RendezvousAdapter {
    const val NETWORK: String = RENDEZVOUS_NETWORK_SYNC
    const val WINDOW_MINUTES: Int =
        RENDEZVOUS_DEFAULT_WINDOW_MINUTES

    /** The fleet sync host port (§9/§10 device
     *  sync server port) — the port a peer's host
     *  listens on and the port this device's
     *  candidates advertise. */
    const val HOST_PORT: Int = 47821

    fun windowIndex(nowMs: Long): Long =
        rendezvousWindowIndex(nowMs, WINDOW_MINUTES)

    fun windowStartMs(windowIndex: Long): Long =
        rendezvousWindowStartMs(windowIndex,
            WINDOW_MINUTES)

    /** The cadence gate: due only in a LATER
     *  window than the last post. Same window (or
     *  a clock step back) is never due. */
    fun postDue(lastPostedWindow: Long,
                currentWindow: Long): Boolean =
        currentWindow > lastPostedWindow

    fun tagSeed(pairSecret: ByteArray,
                window: Long): ByteArray =
        deriveRendezvousTagSeed(pairSecret, NETWORK,
            window)

    fun tag(pairSecret: ByteArray,
            window: Long): ByteArray =
        rendezvousTag(pairSecret, NETWORK, window)

    fun boardTarget(tag: ByteArray): ByteArray =
        rendezvousBoardTarget(tag)

    fun sealKey(pairSecret: ByteArray,
                window: Long): ByteArray =
        deriveRendezvousSealKey(pairSecret, NETWORK,
            window)

    /** One pair's board post for one window: the
     *  sealed board value, its BEP44 item
     *  signature and the lookup target. seq = the
     *  window index (core construction step 3). */
    class BoardPost(val window: Long,
                    val tag: ByteArray,
                    val value: ByteArray,
                    val signature: ByteArray,
                    val target: ByteArray)

    fun buildPost(pairSecret: ByteArray,
                  own: SyncIdentity,
                  sign: (ByteArray) -> ByteArray,
                  candidates: List<RendezvousCandidate>,
                  nowMs: Long,
                  random: SecureRandom = SecureRandom()):
            BoardPost? {
        val w = windowIndex(nowMs)
        val value = buildPointer(own, sign, pairSecret,
            NETWORK, w, candidates, nowMs,
            DEFAULT_POINTER_TTL_MS, random)
            ?: return null
        val tg = tag(pairSecret, w)
        // The core's signRendezvousBoardItem takes
        // the PAIR SECRET (it derives the window
        // tag seed itself) — passing the seed here
        // would sign under a different key than
        // verifyRendezvousBoardItem checks against
        // the tag. (The exact bug the Vault's own
        // tests caught in its adoption; pinned in
        // V228Test here too.)
        val signature = signRendezvousBoardItem(
            pairSecret, NETWORK, w, value)
        return BoardPost(w, tg, value, signature,
            boardTarget(tg))
    }

    /** Verify a fetched board item's Ed25519
     *  signature BEFORE opening it. */
    fun verifyItem(tag: ByteArray, window: Long,
                   value: ByteArray,
                   signature: ByteArray): Boolean =
        try {
            verifyRendezvousBoardItem(tag, window,
                value, signature)
        } catch (e: Exception) { false }

    /** Open a peer's pointer: seal, strict parse,
     *  poster is the expected peer, inner
     *  signature, window/tag match, ±1 window
     *  skew, expiry — all core-side
     *  (openPointer). Null on any failure, never
     *  a partial pointer. */
    fun openPosted(pairSecret: ByteArray,
                   expectedPeer: SyncIdentity,
                   value: ByteArray,
                   foundWindow: Long,
                   nowMs: Long): RendezvousPointer? =
        try {
            val res = openPointer(value, pairSecret,
                NETWORK, expectedPeer, foundWindow,
                nowMs, WINDOW_MINUTES)
            if (res is RendezvousOpenResult.Ok)
                res.pointer else null
        } catch (e: Exception) { null }

    /** A candidate for one of THIS device's
     *  addresses at the sync host port. IP
     *  literals become ipv4/ipv6 candidates;
     *  name-shaped values become hostname
     *  candidates. Invalid input yields null
     *  (never a bad candidate). */
    fun candidate(hostOrIp: String?,
                  port: Int): RendezvousCandidate? {
        if (hostOrIp.isNullOrBlank() ||
                port !in 1..65535) return null
        try {
            val ia = InetAddress.getByName(hostOrIp)
            // getByName resolves names too; only
            // treat the input as an IP literal when
            // it parses as one textually.
            val literal =
                hostOrIp.matches(
                    Regex("[0-9a-fA-F:./%]+")) &&
                    (hostOrIp.contains(".") ||
                        hostOrIp.contains(":"))
            if (literal) {
                val raw = ia.address
                if (raw.size == 4)
                    return RendezvousCandidate
                        .ipv4(raw, port)
                if (raw.size == 16)
                    return RendezvousCandidate
                        .ipv6(raw, port)
                return null
            }
        } catch (e: Exception) { }
        if (isValidRendezvousHostName(hostOrIp))
            return RendezvousCandidate
                .hostname(hostOrIp, port)
        return null
    }

    fun homeAnchor(name: String?, port: Int):
            RendezvousCandidate? {
        if (name == null || port !in 1..65535 ||
                !isValidRendezvousHostName(name))
            return null
        return RendezvousCandidate.homeAnchor(name,
            port)
    }

    /** Candidate addresses as dialable
     *  "host:port" strings, in the pointer's
     *  priority order. */
    fun dialTargets(pointer: RendezvousPointer?):
            List<String> {
        val out = mutableListOf<String>()
        if (pointer == null) return out
        for (cd in pointer.candidates) {
            try {
                val host: String? =
                    if (cd.address != null &&
                            cd.address.isNotEmpty())
                        InetAddress.getByAddress(
                            cd.address).hostAddress
                    else cd.hostName
                if (!host.isNullOrBlank())
                    out.add("$host:${cd.port}")
            } catch (e: Exception) { }
        }
        return out
    }

    // ---------- bencode (minimal, BEP 5 wire form)
    fun benc(o: Any?): ByteArray {
        val out = ByteArrayOutputStream()
        bencInto(o, out)
        return out.toByteArray()
    }

    private fun bencInto(o: Any?,
                         out: ByteArrayOutputStream) {
        when (o) {
            is ByteArray -> {
                out.write(o.size.toString()
                    .toByteArray(Charsets.UTF_8))
                out.write(':'.code); out.write(o)
            }
            is String -> bencInto(
                o.toByteArray(Charsets.UTF_8), out)
            is Number -> {
                out.write('i'.code)
                out.write(o.toLong().toString()
                    .toByteArray(Charsets.UTF_8))
                out.write('e'.code)
            }
            is List<*> -> {
                out.write('l'.code)
                for (e in o) bencInto(e, out)
                out.write('e'.code)
            }
            is Map<*, *> -> {
                out.write('d'.code)
                val keys = o.keys.map { it as String }
                    .sorted()
                for (k in keys) {
                    bencInto(k, out)
                    bencInto(o[k], out)
                }
                out.write('e'.code)
            }
            else -> throw IllegalArgumentException(
                "unbencodable: $o")
        }
    }

    /** BEP 5 decoder: byte strings come back as
     *  ByteArray, integers as Long, lists/maps as
     *  List/Map<String, Any?>. */
    class BDec(val data: ByteArray) {
        var pos: Int = 0
        fun parse(): Any? {
            if (pos >= data.size)
                throw Exception("eof")
            val c = data[pos]
            if (c == 'i'.code.toByte()) {
                pos++
                var e = pos
                while (e < data.size &&
                    data[e] != 'e'.code.toByte()) e++
                val v = String(data, pos, e - pos,
                    Charsets.UTF_8).toLong()
                pos = e + 1
                return v
            }
            if (c == 'l'.code.toByte()) {
                pos++
                val out = mutableListOf<Any?>()
                while (pos < data.size &&
                    data[pos] != 'e'.code.toByte())
                    out.add(parse())
                pos++
                return out
            }
            if (c == 'd'.code.toByte()) {
                pos++
                val out =
                    LinkedHashMap<String, Any?>()
                while (pos < data.size &&
                    data[pos] != 'e'.code.toByte()) {
                    val k = parse() as ByteArray
                    out[String(k, Charsets.UTF_8)] =
                        parse()
                }
                pos++
                return out
            }
            var colon = pos
            while (colon < data.size &&
                data[colon] != ':'.code.toByte())
                colon++
            val len = String(data, pos, colon - pos,
                Charsets.UTF_8).toInt()
            pos = colon + 1
            val v = data.copyOfRange(pos, pos + len)
            pos += len
            return v
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun asMap(o: Any?): Map<String, Any?>? =
        o as? Map<String, Any?>

    fun asBytes(o: Any?): ByteArray? =
        o as? ByteArray

    fun hex(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }
}

/**
 * v228 (S-SYNC) — the platform half of the
 * rendezvous adoption: a minimal mainline DHT
 * (BEP 5) client carrying BEP 44 mutable items,
 * and the hole-punch dial. The CORE owns every
 * byte that matters (tag derivation, seal,
 * pointer codec, item signature —
 * [RendezvousAdapter]); this object owns only
 * sockets. Mirrors the Vault's
 * RendezvousTransport.java.
 *
 * Round shape (kickSameDeviceSync calls [round]
 * once per sync run, after the join): for each
 * PAIRED cross-device peer (pairedDevices with
 * source == "paired" — same-device auto-app
 * peers are found by the same-device machinery,
 * not by a pointer board), derive the pair
 * secret from the agree keys via the existing
 * ECDH path, and —
 *  - POST: only when postDue says the window
 *    advanced past the last posted window
 *    (window cadence, NO faster);
 *  - LOOKUP: fetch the peer's item for the
 *    current window, verify the board signature,
 *    open the pointer through the core, and DIAL
 *    its candidates in priority order (an
 *    outbound TCP connect to the peer's sync
 *    host port — the hole-punch attempt; a
 *    connect that lands records the endpoint in
 *    syncPeerEndpoints, the store the sync
 *    transports consume).
 * Every failure is swallowed: rendezvous is an
 * extra way to find a peer, never a dependency.
 * Nothing here touches the sync log, so no
 * frozen sync output can change.
 *
 * HONEST LIMIT (inherited from the core
 * handover): no live DHT traffic was exercised
 * from the build environment; real-world DHT
 * behaviour and NAT hole-punch rates are device
 * questions. Barney's device pass is the verdict.
 */
object RendezvousTransport {
    private val BOOTSTRAP = listOf(
        "router.bittorrent.com:6881",
        "dht.transmissionbt.com:6881",
        "router.utorrent.com:6881")
    private const val QUERY_TIMEOUT_MS = 2500
    private const val MAX_NODES = 8

    private class Node(val host: String,
                       val port: Int) {
        var id: ByteArray? = null
    }

    private fun ownDhtId(own: SyncIdentity):
            ByteArray =
        try {
            // A DHT node id is a routing
            // identifier, not a credential: derived
            // from the device fingerprint so it is
            // stable across runs.
            val h = MessageDigest.getInstance("SHA-1")
                .digest(("book-rendezvous-node:" +
                    own.fingerprint)
                    .toByteArray(Charsets.UTF_8))
            h.copyOf(20)
        } catch (e: Exception) {
            ByteArray(20).also {
                SecureRandom().nextBytes(it) }
        }

    /** One KRPC round-trip; null on any failure. */
    private fun krpc(sock: DatagramSocket,
                     node: Node, q: String,
                     args: Map<String, Any?>,
                     ownId: ByteArray):
            Map<String, Any?>? {
        try {
            val a = LinkedHashMap<String, Any?>(args)
            a["id"] = ownId
            val msg = LinkedHashMap<String, Any?>()
            msg["t"] = byteArrayOf(0x62, 0x6b) // "bk"
            msg["y"] = "q"; msg["q"] = q; msg["a"] = a
            val payload = RendezvousAdapter.benc(msg)
            val addr = InetAddress.getByName(node.host)
            sock.send(DatagramPacket(payload,
                payload.size, addr, node.port))
            val buf = ByteArray(8192)
            val pkt = DatagramPacket(buf, buf.size)
            sock.receive(pkt)
            val resp = RendezvousAdapter.asMap(
                RendezvousAdapter.BDec(
                    pkt.data.copyOf(pkt.length))
                    .parse())
                ?: return null
            return RendezvousAdapter
                .asMap(resp["r"])
        } catch (e: Exception) { return null }
    }

    private fun unpackNodes(compact: ByteArray?):
            List<Node> {
        val out = mutableListOf<Node>()
        if (compact == null) return out
        var i = 0
        while (i + 26 <= compact.size) {
            val id = compact.copyOfRange(i, i + 20)
            val host = "${compact[i + 20].toInt() and 0xFF}." +
                "${compact[i + 21].toInt() and 0xFF}." +
                "${compact[i + 22].toInt() and 0xFF}." +
                "${compact[i + 23].toInt() and 0xFF}"
            val port =
                ((compact[i + 24].toInt() and 0xFF)
                    shl 8) or
                    (compact[i + 25].toInt() and 0xFF)
            val n = Node(host, port); n.id = id
            out.add(n)
            i += 26
        }
        return out
    }

    /** find_node toward the target; returns the
     *  closest nodes heard from (bounded). */
    private fun findNodes(sock: DatagramSocket,
                          ownId: ByteArray,
                          target: ByteArray):
            List<Node> {
        val found = mutableListOf<Node>()
        for (b in BOOTSTRAP) {
            val hp = b.split(":")
            val boot = Node(hp[0], hp[1].toInt())
            val args = LinkedHashMap<String, Any?>()
            args["target"] = target
            val r = krpc(sock, boot, "find_node",
                args, ownId)
            if (r != null) found.addAll(unpackNodes(
                RendezvousAdapter.asBytes(r["nodes"])))
            if (found.size >= MAX_NODES) break
        }
        return if (found.size > MAX_NODES)
            found.subList(0, MAX_NODES) else found
    }

    fun localAddresses(): List<String> {
        val out = mutableListOf<String>()
        try {
            val ifs = NetworkInterface
                .getNetworkInterfaces()
            while (ifs.hasMoreElements()) {
                val ni = ifs.nextElement()
                if (!ni.isUp || ni.isLoopback)
                    continue
                val addrs = ni.inetAddresses
                while (addrs.hasMoreElements()) {
                    val a = addrs.nextElement()
                    if (a.isLoopbackAddress) continue
                    val h = a.hostAddress
                    if (h != null && !h.contains("%"))
                        out.add(h)
                    if (out.size >= 4) return out
                }
            }
        } catch (e: Exception) { }
        return out
    }

    private fun lastPostedWindow(store: BookSyncStore,
                                 fingerprint: String):
            Long {
        for (line in store.rendezvousPosted.lines()) {
            val i = line.lastIndexOf('|')
            if (i > 0 && line.substring(0, i) ==
                    fingerprint)
                return line.substring(i + 1)
                    .toLongOrNull() ?: -1L
        }
        return -1L
    }

    private fun putLastPostedWindow(
        store: BookSyncStore, fingerprint: String,
        window: Long) {
        val lines = store.rendezvousPosted.lines()
            .filter { it.isNotBlank() &&
                !it.startsWith("$fingerprint|") }
            .toMutableList()
        lines.add("$fingerprint|$window")
        store.rendezvousPosted =
            lines.joinToString("\n")
    }

    /** Merge a discovered endpoint into
     *  syncPeerEndpoints ("fingerprint=host:port"
     *  entries joined by ';' — the Vault's exact
     *  shape). */
    fun mergeEndpoint(store: BookSyncStore,
                      fingerprint: String,
                      hostPort: String) {
        val entry = "$fingerprint=$hostPort"
        val parts = store.peerEndpoints.split(";")
            .filter { it.isNotBlank() &&
                !it.startsWith("$fingerprint=") }
            .toMutableList()
        parts.add(entry)
        store.peerEndpoints = parts.joinToString(";")
    }

    /** The hole-punch dial: an outbound TCP
     *  connect to the peer's sync host port. A
     *  connect that lands both opens the NAT
     *  pinhole and proves the path. */
    fun dial(hostPort: String): Boolean =
        try {
            val hp = hostPort.split(":")
            Socket().use { s ->
                s.connect(InetSocketAddress(hp[0],
                    hp[1].toInt()), 5_000)
                s.isConnected
            }
        } catch (e: Exception) { false }

    /** BEP 44 put via the closest nodes: get for
     *  a token, then put with the item key +
     *  signature. */
    private fun dhtPut(sock: DatagramSocket,
                       ownId: ByteArray,
                       post: RendezvousAdapter
                           .BoardPost): Boolean {
        val nodes = findNodes(sock, ownId, post.target)
        var any = false
        for (n in nodes) {
            try {
                val gargs =
                    LinkedHashMap<String, Any?>()
                gargs["target"] = post.target
                val r = krpc(sock, n, "get", gargs,
                    ownId) ?: continue
                val tok = RendezvousAdapter
                    .asBytes(r["token"]) ?: continue
                val item =
                    LinkedHashMap<String, Any?>()
                item["v"] = post.value
                item["seq"] = post.window
                item["k"] = post.tag
                item["sig"] = post.signature
                val pargs =
                    LinkedHashMap<String, Any?>()
                pargs["token"] = tok
                pargs["item"] = item
                val pr = krpc(sock, n, "put", pargs,
                    ownId)
                if (pr != null) any = true
            } catch (e: Exception) { }
        }
        return any
    }

    /** BEP 44 get: returns {value, signature}
     *  from the first node answering with a
     *  value, else null. */
    private fun dhtGet(sock: DatagramSocket,
                       ownId: ByteArray,
                       target: ByteArray):
            Array<ByteArray>? {
        val nodes = findNodes(sock, ownId, target)
        for (n in nodes) {
            try {
                val args =
                    LinkedHashMap<String, Any?>()
                args["target"] = target
                val r = krpc(sock, n, "get", args,
                    ownId) ?: continue
                val v = RendezvousAdapter
                    .asBytes(r["v"])
                val sig = RendezvousAdapter
                    .asBytes(r["sig"])
                if (v != null && sig != null)
                    return arrayOf(v, sig)
            } catch (e: Exception) { }
        }
        return null
    }

    /** One rendezvous round for every paired
     *  cross-device peer. Best-effort; stores a
     *  plain status line in the store when there
     *  is anything to report. Never throws. */
    fun round(ctx: Context, store: BookSyncStore) {
        var posted = 0
        var found = 0
        try {
            if (!store.syncEnabled ||
                    !store.autoEnabled) return
            val paired = parsePairedDevices(
                store.pairedDevices)
                .filter { it.source == "paired" }
            if (paired.isEmpty()) return
            val own = ensureSyncIdentity(store)
            val now = System.currentTimeMillis()
            val window =
                RendezvousAdapter.windowIndex(now)
            val ownId = ownDhtId(own)
            DatagramSocket().use { sock ->
                sock.soTimeout = QUERY_TIMEOUT_MS
                for (peer in paired) {
                    try {
                        // The pair secret: the
                        // existing ECDH agree path
                        // against the peer's pinned
                        // agree key.
                        val secret = keystoreAgree(
                            syncUnb64(peer.identity
                                .agreePublicKeyB64))
                        val fp = peer.identity
                            .fingerprint
                        // POST at window cadence,
                        // no faster.
                        if (RendezvousAdapter.postDue(
                                lastPostedWindow(store,
                                    fp), window)) {
                            val cands =
                                mutableListOf<
                                    RendezvousCandidate>()
                            for (addr in
                                localAddresses()) {
                                val cd =
                                    RendezvousAdapter
                                        .candidate(addr,
                                            RendezvousAdapter
                                                .HOST_PORT)
                                if (cd != null)
                                    cands.add(cd)
                            }
                            if (cands.isNotEmpty()) {
                                val post =
                                    RendezvousAdapter
                                        .buildPost(
                                            secret, own,
                                            { keystoreSign(it) },
                                            cands, now)
                                if (post != null &&
                                    dhtPut(sock, ownId,
                                        post)) {
                                    putLastPostedWindow(
                                        store, fp,
                                        window)
                                    posted++
                                }
                            }
                        }
                        // LOOKUP the peer's pointer
                        // for this window and dial
                        // its candidates.
                        val peerTag =
                            RendezvousAdapter.tag(
                                secret, window)
                        val item = dhtGet(sock, ownId,
                            RendezvousAdapter
                                .boardTarget(peerTag))
                        if (item != null &&
                            RendezvousAdapter
                                .verifyItem(peerTag,
                                    window, item[0],
                                    item[1])) {
                            val ptr =
                                RendezvousAdapter
                                    .openPosted(secret,
                                        peer.identity,
                                        item[0], window,
                                        now)
                            if (ptr != null) {
                                for (t in
                                    RendezvousAdapter
                                        .dialTargets(
                                            ptr)) {
                                    if (dial(t)) {
                                        mergeEndpoint(
                                            store, fp, t)
                                        found++
                                        break
                                    }
                                }
                            }
                        }
                    } catch (e: Exception) { }
                }
            }
        } catch (e: Exception) { }
        if (posted > 0 || found > 0)
            store.rendezvousStatus =
                "Rendezvous: posted $posted " +
                    "pointer(s), found $found " +
                    "device(s)."
    }
}
