package com.pulsewatch.monitoring;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import org.springframework.stereotype.Component;

@Component
public class TargetUrlValidator {

    public URI validateAndResolve(String value) {
        final URI uri;
        try {
            uri = URI.create(value.trim());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("The configured target URL is invalid.");
        }

        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (!uri.isAbsolute() || host == null || uri.getUserInfo() != null
                || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
            throw new IllegalArgumentException("Only absolute HTTP or HTTPS URLs without embedded credentials are allowed.");
        }
        if (uri.getPort() < -1 || uri.getPort() == 0 || uri.getPort() > 65535) {
            throw new IllegalArgumentException("The target URL port is invalid.");
        }

        String normalizedHost = host.toLowerCase(java.util.Locale.ROOT);
        if (normalizedHost.equals("localhost") || normalizedHost.endsWith(".localhost")
                || normalizedHost.endsWith(".local") || normalizedHost.endsWith(".internal")) {
            throw new IllegalArgumentException("Local and internal network targets are not allowed.");
        }

        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            if (addresses.length == 0) {
                throw new IllegalArgumentException("The target host did not resolve to an address.");
            }
            for (InetAddress address : addresses) {
                if (isNonPublicAddress(address)) {
                    throw new IllegalArgumentException("The target host resolves to a private or reserved network address.");
                }
            }
        } catch (UnknownHostException exception) {
            throw new IllegalArgumentException("The target hostname could not be resolved.");
        }
        return uri;
    }

    private boolean isNonPublicAddress(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) {
            return true;
        }
        byte[] bytes = address.getAddress();
        if (address instanceof Inet4Address) {
            int first = bytes[0] & 0xff;
            int second = bytes[1] & 0xff;
            int third = bytes[2] & 0xff;
            return first == 0 || first >= 224
                    || first == 100 && second >= 64 && second <= 127
                    || first == 192 && (second == 0 || second == 2 || second == 168)
                    || first == 198 && (second == 18 || second == 19 || second == 51 && third == 100)
                    || first == 203 && second == 0 && third == 113;
        }
        if (address instanceof Inet6Address) {
            int first = bytes[0] & 0xff;
            int second = bytes[1] & 0xff;
            boolean uniqueLocal = first == 0xfc || first == 0xfd;
            boolean documentation = first == 0x20 && second == 0x01
                    && (bytes[2] & 0xff) == 0x0d && (bytes[3] & 0xff) == 0xb8;
            boolean ipv4Mapped = isIpv4Mapped(bytes);
            if (uniqueLocal || documentation) {
                return true;
            }
            if (ipv4Mapped) {
                byte[] ipv4 = new byte[] { bytes[12], bytes[13], bytes[14], bytes[15] };
                try {
                    return isNonPublicAddress(InetAddress.getByAddress(ipv4));
                } catch (UnknownHostException ignored) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isIpv4Mapped(byte[] address) {
        for (int index = 0; index < 10; index++) {
            if (address[index] != 0) {
                return false;
            }
        }
        return (address[10] & 0xff) == 0xff && (address[11] & 0xff) == 0xff;
    }
}
