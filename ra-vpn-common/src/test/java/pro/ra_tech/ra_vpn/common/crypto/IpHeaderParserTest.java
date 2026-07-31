package pro.ra_tech.ra_vpn.common.crypto;

import io.netty.buffer.Unpooled;
import lombok.val;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import pro.ra_tech.ra_vpn.common.ip.IpHeaderParser;
import pro.ra_tech.ra_vpn.common.ip.Protocol;

import java.net.InetAddress;
import java.net.UnknownHostException;

class IpHeaderParserTest {
    @Test
    void testParseIpHeader() throws UnknownHostException {
        val buf = Unpooled.buffer(20);

        buf.writerIndex(9);
        buf.writeByte(1);
        buf.writerIndex(12);

        buf.writeByte(1);
        buf.writeByte(1);
        buf.writeByte(1);
        buf.writeByte(1);

        buf.writeByte(2);
        buf.writeByte(2);
        buf.writeByte(2);
        buf.writeByte(2);

        val parser = new IpHeaderParser();
        buf.resetReaderIndex();
        val header = parser.parse(buf);

        Assertions.assertEquals(header.srcAddress().toInetAddress(), InetAddress.ofLiteral("1.1.1.1"));
        Assertions.assertEquals(header.dstAddress().toInetAddress(), InetAddress.ofLiteral("2.2.2.2"));
        Assertions.assertEquals(Protocol.ICMP, header.proto());
    }
}
