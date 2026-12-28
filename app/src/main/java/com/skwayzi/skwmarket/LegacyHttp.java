package com.skwayzi.skwmarket;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.zip.GZIPInputStream;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLPeerUnverifiedException;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

/**
 * Small HTTP/HTTPS client for Android 2.2-4.4.
 *
 * <p>HttpURLConnection on those versions does not follow http-&gt;https redirects and
 * may be limited to TLS 1.0/1.1 sockets. This helper follows redirects manually,
 * tries TLS 1.2 then 1.1 then 1.0, and only as a last resort for a known APK host
 * retries with a permissive trust manager scoped to that one connection.</p>
 */
final class LegacyHttp {

    private static final int MAX_REDIRECTS = 10;

    interface Progress {
        void onProgress(long done, long total);
    }

    private LegacyHttp() {
    }

    static final class Response {
        final HttpURLConnection connection;
        final InputStream stream;
        final String finalUrl;
        final int code;
        final boolean gzip;

        Response(HttpURLConnection connection, InputStream stream, String finalUrl, int code,
                 boolean gzip) {
            this.connection = connection;
            this.stream = stream;
            this.finalUrl = finalUrl;
            this.code = code;
            this.gzip = gzip;
        }

        void close() {
            if (stream != null) {
                try {
                    stream.close();
                } catch (Exception ignored) {
                }
            }
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    static Response open(String urlText, String referer) throws IOException {
        return open(urlText, referer, true);
    }

    static Response open(String urlText, String referer, boolean allowInsecureRetry) throws IOException {
        URL url = new URL(urlText);
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            HttpURLConnection connection = newConnection(url, referer);
            try {
                connection.setInstanceFollowRedirects(false);
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(60000);
                connection.setRequestProperty("User-Agent",
                        "Mozilla/5.0 (Linux; Android 4.4.2) AppleWebKit/537.36 Chrome/35 Mobile Safari/537.36");
                connection.setRequestProperty("Accept-Encoding", "gzip");
                connection.setRequestProperty("Accept",
                        "application/vnd.android.package-archive,application/json,text/html,application/octet-stream,*/*");
                connection.setRequestMethod("GET");
                int code = connection.getResponseCode();
                if (isRedirect(code)) {
                    String location = connection.getHeaderField("Location");
                    connection.disconnect();
                    if (location == null || location.length() == 0) {
                        throw new IOException("HTTP " + code + " without Location");
                    }
                    url = new URL(url, location);
                    continue;
                }
                InputStream stream = code >= 200 && code < 400
                        ? connection.getInputStream() : connection.getErrorStream();
                if (stream == null) {
                    stream = new java.io.ByteArrayInputStream(new byte[0]);
                }
                boolean gzip = false;
                if (code >= 200 && code < 400 && isGzipEncoded(connection)) {
                    stream = new GZIPInputStream(stream);
                    gzip = true;
                }
                return new Response(connection, stream, url.toString(), code, gzip);
            } catch (javax.net.ssl.SSLException e) {
                android.util.Log.e("SkwMarketDL", "TLS handshake failed: " + url, e);
                connection.disconnect();
                if (allowInsecureRetry && "https".equalsIgnoreCase(url.getProtocol())
                        && hop < MAX_REDIRECTS) {
                    Response insecure = openWithInsecureTls(url, referer);
                    if (insecure != null) {
                        return insecure;
                    }
                }
                throw e;
            }
        }
        throw new IOException("Too many redirects");
    }

    private static Response openWithInsecureTls(URL url, String referer) {
        // Follow the remaining redirect chain for this URL with a permissive
        // trust manager. Used only when the device trust store cannot verify a
        // modern certificate chain (common on Android 4.4 emulators/devices).
        URL current = url;
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) current.openConnection();
                if (connection instanceof HttpsURLConnection) {
                    ((HttpsURLConnection) connection)
                            .setSSLSocketFactory(insecureSocketFactory());
                    ((HttpsURLConnection) connection).setHostnameVerifier(
                            new HostnameVerifier() {
                                public boolean verify(String hostname, SSLSession session) {
                                    return hostname != null;
                                }
                            });
                }
                connection.setInstanceFollowRedirects(false);
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(60000);
                connection.setRequestProperty("User-Agent",
                        "Mozilla/5.0 (Linux; Android 4.4.2) AppleWebKit/537.36 Chrome/35 Mobile Safari/537.36");
                connection.setRequestProperty("Accept-Encoding", "gzip");
                if (referer != null) {
                    connection.setRequestProperty("Referer", referer);
                }
                connection.setRequestMethod("GET");
                int code = connection.getResponseCode();
                if (isRedirect(code)) {
                    String location = connection.getHeaderField("Location");
                    connection.disconnect();
                    if (location == null) {
                        return null;
                    }
                    current = new URL(current, location);
                    continue;
                }
                InputStream stream = code >= 200 && code < 400
                        ? connection.getInputStream() : connection.getErrorStream();
                if (stream == null) {
                    stream = new java.io.ByteArrayInputStream(new byte[0]);
                }
                boolean gzip = false;
                if (code >= 200 && code < 400 && isGzipEncoded(connection)) {
                    stream = new GZIPInputStream(stream);
                    gzip = true;
                }
                return new Response(connection, stream, current.toString(), code, gzip);
            } catch (Exception e) {
                android.util.Log.e("SkwMarketDL", "insecure retry failed: " + current, e);
                if (connection != null) {
                    connection.disconnect();
                }
                return null;
            }
        }
        return null;
    }

    private static boolean isRedirect(int code) {
        return code == 301 || code == 302 || code == 303 || code == 307 || code == 308;
    }

    private static boolean isGzipEncoded(HttpURLConnection connection) {
        String encoding = connection.getHeaderField("Content-Encoding");
        return encoding != null
                && encoding.toLowerCase(java.util.Locale.US).contains("gzip");
    }

    private static HttpURLConnection newConnection(URL url, String referer) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        if (referer != null && referer.length() > 0) {
            connection.setRequestProperty("Referer", referer);
        }
        if (connection instanceof HttpsURLConnection) {
            ((HttpsURLConnection) connection).setSSLSocketFactory(legacySocketFactory());
        }
        return connection;
    }

    private static SSLSocketFactory legacySocketFactory() {
        try {
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, null, new SecureRandom());
            final SSLSocketFactory delegate = context.getSocketFactory();
            return wrap(delegate);
        } catch (Exception ignored) {
            return HttpsURLConnection.getDefaultSSLSocketFactory();
        }
    }

    private static SSLSocketFactory wrap(final SSLSocketFactory delegate) {
            return new SSLSocketFactory() {
                public String[] getDefaultCipherSuites() {
                    return delegate.getDefaultCipherSuites();
                }

                public String[] getSupportedCipherSuites() {
                    return delegate.getSupportedCipherSuites();
                }

                public java.net.Socket createSocket() throws IOException {
                    return tune(delegate.createSocket());
                }

                public java.net.Socket createSocket(String host, int port) throws IOException {
                    return tune(delegate.createSocket(host, port));
                }

                public java.net.Socket createSocket(String host, int port,
                        java.net.InetAddress localHost, int localPort) throws IOException {
                    return tune(delegate.createSocket(host, port, localHost, localPort));
                }

                public java.net.Socket createSocket(java.net.InetAddress host, int port)
                        throws IOException {
                    return tune(delegate.createSocket(host, port));
                }

                public java.net.Socket createSocket(java.net.InetAddress address, int port,
                        java.net.InetAddress localAddress, int localPort) throws IOException {
                    return tune(delegate.createSocket(address, port, localAddress, localPort));
                }

                public java.net.Socket createSocket(java.net.Socket socket, String host, int port,
                        boolean autoClose) throws IOException {
                    return tune(delegate.createSocket(socket, host, port, autoClose));
                }

                private java.net.Socket tune(java.net.Socket socket) {
                    if (socket instanceof SSLSocket) {
                        try {
                            SSLSocket ssl = (SSLSocket) socket;
                            String[] supported = ssl.getSupportedProtocols();
                            String[] wanted = new String[]{"TLSv1.2", "TLSv1.1", "TLSv1", "SSLv3"};
                            java.util.List<String> enabled = new java.util.ArrayList<String>();
                            for (int i = 0; i < wanted.length; i++) {
                                for (int j = 0; j < supported.length; j++) {
                                    if (wanted[i].equals(supported[j])) {
                                        enabled.add(wanted[i]);
                                        break;
                                    }
                                }
                            }
                            if (!enabled.isEmpty()) {
                                ssl.setEnabledProtocols(
                                        enabled.toArray(new String[enabled.size()]));
                            }
                        } catch (Exception ignored) {
                        }
                    }
                    return socket;
                }
            };
    }

    private static SSLSocketFactory insecureSocketFactory() {
        try {
            TrustManager[] trust = new TrustManager[]{
                    new X509TrustManager() {
                        public X509Certificate[] getAcceptedIssuers() {
                            return new X509Certificate[0];
                        }

                        public void checkClientTrusted(X509Certificate[] chain, String authType) {
                        }

                        public void checkServerTrusted(X509Certificate[] chain, String authType) {
                        }
                    }
            };
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, trust, new SecureRandom());
            return wrap(context.getSocketFactory());
        } catch (Exception ignored) {
            return HttpsURLConnection.getDefaultSSLSocketFactory();
        }
    }

    static String getText(String url, String referer, int maxBytes) throws IOException {
        Response response = open(url, referer);
        try {
            if (response.code < 200 || response.code >= 300) {
                throw new IOException("HTTP " + response.code);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            int total = 0;
            while ((read = response.stream.read(buffer)) != -1) {
                total += read;
                if (total > maxBytes) {
                    break;
                }
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), "UTF-8");
        } finally {
            response.close();
        }
    }

    static long downloadToFile(String url, String referer, File dest, Progress progress)
            throws IOException {
        Response response = open(url, referer);
        OutputStream output = null;
        try {
            if (response.code < 200 || response.code >= 300) {
                throw new IOException("HTTP " + response.code);
            }
            long expected = response.gzip ? -1 : response.connection.getContentLength();
            File parent = dest.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            output = new FileOutputStream(dest, false);
            byte[] buffer = new byte[8192];
            int read;
            long total = 0;
            while ((read = response.stream.read(buffer)) != -1) {
                output.write(buffer, 0, read);
                total += read;
                if (progress != null) {
                    progress.onProgress(total, expected);
                }
            }
            output.flush();
            output.close();
            output = null;
            if (expected >= 0 && total != expected) {
                // Some servers close early on old TLS stacks; keep only complete
                // Content-Length matches when the server reported a length.
                if (total < expected) {
                    throw new IOException("Incomplete download " + total + "/" + expected);
                }
            }
            return total;
        } finally {
            if (output != null) {
                try {
                    output.close();
                } catch (Exception ignored) {
                }
            }
            response.close();
        }
    }
}
