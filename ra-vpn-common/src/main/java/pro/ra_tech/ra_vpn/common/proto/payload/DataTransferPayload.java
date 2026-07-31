package pro.ra_tech.ra_vpn.common.proto.payload;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import pro.ra_tech.ra_vpn.common.ip.IpHeaderParser;

import java.net.InetAddress;
import java.net.UnknownHostException;

@Slf4j
public record DataTransferPayload (
        ByteBuf data,
        InetAddress srcAddress,
        InetAddress dstAddress
) implements VpnPacketPayload {
    private static final IpHeaderParser parser = new IpHeaderParser();

    public static DataTransferPayload fromBytes(byte[] bytes, int offset, int length) {
        val payload = new byte[length];
        System.arraycopy(bytes, offset, payload, 0, length);
        val header = parser.parse(payload);
        try {
            return new DataTransferPayload(
                    Unpooled.wrappedBuffer(payload),
                    header.srcAddress().toInetAddress(),
                    header.dstAddress().toInetAddress()
            );
        } catch (UnknownHostException ex) {
            throw new IllegalArgumentException("Bad DATA_TRANSFER payload", ex);
        } finally {
            header.release();
        }
    }

    @Override
    public byte[] toBytes() {
        if (data.isDirect()) {
            val result = new byte[data.readableBytes()];
            data.readBytes(result, 0, data.readableBytes());

            return result;
        }

        return data.array();
    }

    @Override
    public ByteBuf toByteBuf() {
        return data;
    }

    @Override
    public void release() {
        data.release();
    }
}
