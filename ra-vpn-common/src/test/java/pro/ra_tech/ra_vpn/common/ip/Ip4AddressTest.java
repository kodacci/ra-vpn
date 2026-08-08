package pro.ra_tech.ra_vpn.common.ip;

import lombok.val;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.UnknownHostException;

class Ip4AddressTest {
    @Test
    void shouldCreateIp4AddressFromByteArray() {
        val bytes = new byte[]{ (byte) 192, (byte) 168, (byte) 0, (byte) 1 };
        val addr = Ip4Address.of(bytes, 0);

        Assertions.assertEquals("192.168.0.1", addr.toString());
    }

    @Test
    void shouldConvertToInetAddress() throws UnknownHostException {
        val bytes = new byte[]{ (byte) 192, (byte) 168, (byte) 0, (byte) 1 };
        val addr = Ip4Address.of(bytes, 0);

        Assertions.assertEquals(InetAddress.getByName("192.168.0.1"), addr.toInetAddress());
    }
}
