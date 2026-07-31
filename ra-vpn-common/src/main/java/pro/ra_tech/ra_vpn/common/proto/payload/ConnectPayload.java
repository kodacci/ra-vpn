package pro.ra_tech.ra_vpn.common.proto.payload;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.PooledByteBufAllocator;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.experimental.Accessors;
import lombok.experimental.FieldDefaults;
import lombok.val;
import pro.ra_tech.ra_vpn.common.bin.BinHelper;

import java.net.InetAddress;
import java.nio.charset.StandardCharsets;

import static pro.ra_tech.ra_vpn.common.Constants.MAX_CLIENT_ID_LENGTH;
import static pro.ra_tech.ra_vpn.common.Constants.MAX_PACKET_SIZE;

@AllArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@Getter
@Accessors(fluent = true)
@EqualsAndHashCode(callSuper = false)
public class ConnectPayload implements VpnPacketPayload {
    protected static final int PAYLOAD_LENGTH = MAX_CLIENT_ID_LENGTH + 8;
    protected static final Parser<ConnectPayload> parser = new ConnParser();

    private final ByteBuf buf = PooledByteBufAllocator.DEFAULT.buffer(PAYLOAD_LENGTH, MAX_PACKET_SIZE);

    String clientId;
    InetAddress srcAddress;
    InetAddress dstAddress;

    protected abstract static class Parser <T extends ConnectPayload> {
        protected abstract String name();

        protected abstract T create(String id, InetAddress src, InetAddress dst);

        public T parse(byte[] bytes, int offset) {
            if (bytes.length < PAYLOAD_LENGTH + offset) {
                throw new IllegalArgumentException(name() + ": Insufficient bytes length " + bytes.length);
            }

            try {
                val id = BinHelper.toClientId(bytes, offset);
                val srcAddress = BinHelper.toInetAddress(bytes, MAX_CLIENT_ID_LENGTH + offset);
                val dstAddress = BinHelper.toInetAddress(bytes, MAX_CLIENT_ID_LENGTH + offset + 4);

                return create(id, srcAddress, dstAddress);
            } catch (Exception ex) {
                throw new IllegalArgumentException(name() + ": Invalid payload", ex);
            }
        }
    }

    protected static class ConnParser extends Parser<ConnectPayload> {
        @Override
        protected String name() { return "CONNECT"; }

        @Override
        protected ConnectPayload create(String id, InetAddress src, InetAddress dst) {
            return new ConnectPayload(id, src, dst);
        }
    }

    public static ConnectPayload fromBytes(byte[] bytes, int offset) {
        return parser.parse(bytes, offset);
    }

    @Override
    public byte[] toBytes() {
        val source = clientId.getBytes(StandardCharsets.UTF_8);
        val bytes = new byte[PAYLOAD_LENGTH];
        System.arraycopy(source, 0, bytes, 0, Math.min(source.length, MAX_CLIENT_ID_LENGTH));
        System.arraycopy(srcAddress.getAddress(), 0, bytes, MAX_CLIENT_ID_LENGTH, 4);
        System.arraycopy(dstAddress.getAddress(), 0, bytes, MAX_CLIENT_ID_LENGTH + 4, 4);

        return bytes;
    }

    @Override
    public ByteBuf toByteBuf() {
        buf.writeCharSequence(clientId, StandardCharsets.UTF_8);
        buf.writeByte(0);
        buf.writerIndex(MAX_CLIENT_ID_LENGTH);
        buf.writeBytes(srcAddress.getAddress());
        buf.writeBytes(dstAddress.getAddress());

        return buf;
    }

    @Override
    public void release() {
        buf.release();
    }
}
