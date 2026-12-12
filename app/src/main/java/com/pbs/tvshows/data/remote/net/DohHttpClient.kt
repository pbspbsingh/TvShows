package com.pbs.tvshows.data.remote.net

import android.util.Log
import java.io.IOException
import java.net.InetAddress
import java.util.concurrent.TimeUnit
import okhttp3.Call
import okhttp3.Dns
import okhttp3.EventListener
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.dnsoverhttps.DnsOverHttps.Builder

/** Builds OkHttpClients with DNS via Cloudflare DoH (1.1.1.1). Call [newClient] once per concern; hold as singleton. */
object DohHttpClient {

    private val BOOTSTRAP_DNS_HOSTS = listOf(
        InetAddress.getByName("1.1.1.1"),
        InetAddress.getByName("1.0.0.1"),
    )

    private const val DOH_URL = "https://cloudflare-dns.com/dns-query"
    private const val USER_AGENT_HEADER = "User-Agent"
    private const val DEFAULT_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/150.0.0.0 Safari/537.36"

    fun newClient(tag: String = "doh"): OkHttpClient {
        val bootstrap = OkHttpClient.Builder().dns(Dns.SYSTEM).build()
        val doh = Builder()
            .client(bootstrap)
            .url(DOH_URL.toHttpUrl())
            .bootstrapDnsHosts(BOOTSTRAP_DNS_HOSTS)
            .build()
        return bootstrap.newBuilder()
            .dns(doh)
            .addInterceptor { chain ->
                val request = chain.request()
                val outgoing = if (request.header(USER_AGENT_HEADER) == null) {
                    request.newBuilder().header(USER_AGENT_HEADER, DEFAULT_USER_AGENT).build()
                } else {
                    request
                }
                chain.proceed(outgoing)
            }
            .eventListener(object : EventListener() {
                override fun dnsEnd(call: Call, domainName: String, inetAddressList: List<InetAddress>) {
                    Log.d("TvShowsHttp", "$tag resolved $domainName via Cloudflare DoH")
                }

                override fun callFailed(call: Call, ioe: IOException) {
                    Log.w(
                        "TvShowsHttp",
                        "$tag request to ${call.request().url.host} failed (${ioe.javaClass.simpleName})",
                    )
                }
            })
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
