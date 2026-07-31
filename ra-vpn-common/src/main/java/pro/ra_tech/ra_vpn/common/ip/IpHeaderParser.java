package pro.ra_tech.ra_vpn.common.ip;

import io.netty.buffer.ByteBuf;
import lombok.extern.slf4j.Slf4j;
import lombok.val;

@Slf4j
public class IpHeaderParser {
    private static final int PROTO_OFFSET = 9;
    private static final int SRC_ADDR_OFFSET = 12;
    private static final int DST_ADDR_OFFSET = 16;
    private static final int MIN_HEADER_SIZE = 20;

    public IpHeader parse(byte[] raw) {
        return parse(raw, 0);
    }

    public IpHeader parse(ByteBuf buf) {
        if (buf.readableBytes() < MIN_HEADER_SIZE) {
            throw new IllegalArgumentException("Ip packet buffer too small - invalid or damaged ip packet");
        }

        Ip4Address src = null;
        try {
            val initialOffset = buf.readerIndex();
            buf.readerIndex(initialOffset + PROTO_OFFSET);
            val proto = Protocol.of(buf.readByte() & 0xFF);
            buf.readerIndex(initialOffset + SRC_ADDR_OFFSET);
            src = Ip4Address.of(buf);
            buf.readerIndex(initialOffset + DST_ADDR_OFFSET);
            val dst = Ip4Address.of(buf);

            return new IpHeader(proto, src, dst);
        } catch (Exception ex) {
            if (src != null) {
                src.release();
            }

            throw ex;
        }
    }

    public IpHeader parse(byte[] raw, int offset) {
        if (raw.length - offset < MIN_HEADER_SIZE) {
            throw new IllegalArgumentException("Ip packet array too small - invalid or damaged ip packet");
        }

        val proto = Protocol.of(raw[offset + PROTO_OFFSET] & 0xFF);
        val src = Ip4Address.of(raw, offset + SRC_ADDR_OFFSET);
        val dst = Ip4Address.of(raw, offset + DST_ADDR_OFFSET);

        return new IpHeader(proto, src, dst);
    }
}
