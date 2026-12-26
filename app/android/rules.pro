# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)

# For R8, which leaves out what the app does not use (TDS-9.1). Compose, Ktor, OkHttp and
# kotlinx.serialization bring their own rules.

# The source is public, and a stack trace in a bug report has to name the code
-dontobfuscate
-keepattributes SourceFile,LineNumberTable

# The MQTT client and Netty find these by their names, for the queues between threads
-keepclassmembers class org.jctools.** { *; }
-keepclassmembers class io.netty.util.internal.shaded.org.jctools.** { *; }
# These tell the leak detector of Netty the names of their own methods, and no connection starts without them
-keepclassmembers class io.netty.util.ReferenceCountUtil { *** touch(...); }
-keepclassmembers class io.netty.buffer.AbstractByteBufAllocator { *** toLeakAwareBuffer(...); }
-keepclassmembers class io.netty.buffer.AdvancedLeakAwareByteBuf {
    *** touch(...);
    *** recordLeakNonRefCountingOperation(...);
}
# Netty looks which of its methods a handler has
-keepclassmembers class * implements io.netty.channel.ChannelHandler { *; }

# Netty and the MQTT client can use these when they are there: other loggers, other TLS libraries,
# epoll of Linux, MQTT through a proxy or a WebSocket. The app needs none of them.
-dontwarn io.netty.channel.epoll.**
-dontwarn io.netty.handler.codec.http.**
-dontwarn io.netty.handler.proxy.**
-dontwarn io.netty.internal.tcnative.**
-dontwarn org.apache.log4j.**
-dontwarn org.apache.logging.log4j.**
-dontwarn org.eclipse.jetty.alpn.**
-dontwarn org.eclipse.jetty.npn.**
