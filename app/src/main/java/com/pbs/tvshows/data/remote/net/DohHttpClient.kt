package com.pbs.tvshows.data.remote.net

import java.net.InetAddress
import java.util.concurrent.TimeUnit
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.dnsoverhttps.DnsOverHttps
import okhttp3.dnsoverhttps.DnsOverHttps.Builder

/** Builds OkHttpClients with DNS via Cloudflare DoH (1.1.1.1). Call [newClient] once per concern; hold as singleton. */
object DohHttpClient {

    private val BOOTSTRAP_DNS_HOSTS = listOf(
        InetAddress.getByName("1.1.1.1"),
        InetAddress.getByName("1.0.0.1"),
    )
    
    private const val DOH_URL = "https://cloudflare-dns.com/dns-query"

    fun newClient(tag: String = "doh"): OkHttpClient {
        val bootstrap = OkHttpClient.Builder().dns(Dns.SYSTEM).build()
        val doh = Builder()
            .client(bootstrap)
            .url(DOH_URL.toHttpUrl())
            .bootstrapDnsHosts(BOOTSTRAP_DNS_HOSTS)
            .build()
        return bootstrap.newBuilder()
            .dns(doh)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
