@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package io.github.gautamcoder4019k.sharekit.transfer.transport

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSNetService
import platform.Foundation.NSNetServiceBrowser
import platform.Foundation.NSNetServiceBrowserDelegateProtocol
import platform.Foundation.NSNetServiceDelegateProtocol
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.darwin.NSObject

private const val BONJOUR_TYPE = "$SERVICE_TYPE."
private const val BONJOUR_DOMAIN = "local."

class BonjourDiscovery : ServiceDiscovery {

    override fun browse(): Flow<List<ServiceRecord>> = callbackFlow {
        val found = mutableMapOf<String, ServiceRecord>()
        val pending = mutableMapOf<String, NSNetService>()

        val resolver = object : NSObject(), NSNetServiceDelegateProtocol {
            override fun netServiceDidResolveAddress(sender: NSNetService) {
                val record = sender.toRecord() ?: return
                found[sender.name] = record
                trySend(found.values.toList())
            }
        }

        val browserDelegate = object : NSObject(), NSNetServiceBrowserDelegateProtocol {
            @ObjCSignatureOverride
            override fun netServiceBrowser(browser: NSNetServiceBrowser, didFindService: NSNetService, moreComing: Boolean) {
                pending[didFindService.name] = didFindService
                didFindService.delegate = resolver
                didFindService.resolveWithTimeout(5.0)
            }

            @ObjCSignatureOverride
            override fun netServiceBrowser(browser: NSNetServiceBrowser, didRemoveService: NSNetService, moreComing: Boolean) {
                pending.remove(didRemoveService.name)?.stop()
                found.remove(didRemoveService.name)
                trySend(found.values.toList())
            }
        }

        val browser = NSNetServiceBrowser()
        browser.delegate = browserDelegate
        trySend(emptyList())
        browser.searchForServicesOfType(BONJOUR_TYPE, inDomain = BONJOUR_DOMAIN)
        awaitClose {
            browser.stop()
            browser.delegate = null
            pending.values.forEach {
                it.stop()
                it.delegate = null
            }
            resolver.hashCode()
        }
    }.flowOn(Dispatchers.Main)

    override suspend fun register(advertisement: Advertisement, port: Int): Registration = withContext(Dispatchers.Main) {
        val service = NSNetService(domain = BONJOUR_DOMAIN, type = BONJOUR_TYPE, name = advertisement.deviceId, port = port)
        val txt: Map<Any?, Any?> = advertisement.toTxt().mapValues { (_, value) -> value.toNSData() }
        service.setTXTRecordData(NSNetService.dataFromTXTRecordDictionary(txt))
        service.publish()
        Registration { withContext(Dispatchers.Main) { service.stop() } }
    }

    private fun NSNetService.toRecord(): ServiceRecord? {
        val host = hostName ?: return null
        val data = TXTRecordData() ?: return null
        val txt = NSNetService.dictionaryFromTXTRecordData(data)
            .mapNotNull { (key, value) -> (key as? String)?.let { it to ((value as? NSData)?.toUtf8() ?: "") } }
            .toMap()
        val advertisement = advertisementFromTxt(txt) ?: return null
        return ServiceRecord(advertisement, host, port.toInt())
    }
}

private fun String.toNSData(): NSData? = NSString.create(string = this).dataUsingEncoding(NSUTF8StringEncoding)

private fun NSData.toUtf8(): String? = NSString.create(data = this, encoding = NSUTF8StringEncoding)?.toString()
